package com.rehan.cityhome;
import android.graphics.*;
import android.opengl.*;
import android.os.SystemClock;
import android.view.TextureView;
import java.nio.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
/** The live map on the screen: owns the graphics thread, the camera and the map squares. If the stereo can't draw it, the home screen carries on without. */
final class Scene extends TextureView implements TextureView.SurfaceTextureListener, Tiles.Got {
  /** Can't be seen, but Android keeps taking the pictures, so the thread that paints them is never left waiting. */
  static final float HIDDEN=.004f;static final int OFF=0,PARK=1,DRIVE=2,PLAN=3;/** warm: get the streets ready, but leave the graphics chip to the film. */
  volatile boolean warm;
  private final Home a;private Eye eye,gone;private World world;private Pilot pilot;private Tiles tiles;private final ConcurrentLinkedQueue<Vt> in=new ConcurrentLinkedQueue<Vt>();
  int fails;String note="not started";
  /** Written by the home screen, read by the graphics thread. */
  volatile int mode=OFF,zoom=0,sky=0,acc=0xff86b2f2;volatile boolean tour,cutOut,day,brake,run,card;volatile float tourKmh;private volatile double[] fix;private volatile double[] rest;private volatile boolean forget;
  volatile String road="";volatile boolean seen;private volatile float ms=0;private volatile int level=0,drawn,calls;
  Scene(Home h){super(h);a=h;setOpaque(false);setSurfaceTextureListener(this);}
  boolean ok(){return fails<2&&a.plot();}
  /** True once a picture of the map is really on the glass. */
  boolean up(){return ok()&&seen;}
  void start(){if(!ok()||a.cover.on)return;if(tiles==null){tiles=new Tiles(new java.io.File(a.getFilesDir(),"map"),this);tiles.start();}run=true;if(eye==null&&isAvailable())open(getSurfaceTexture());else if(eye!=null)eye.poke();}
  void stop(){run=false;}
  /** Gives everything back: graphics memory, threads. */
  void end(){run=false;Eye e=eye;eye=null;if(e!=null)e.end();if(e!=null)gone=e;if(tiles!=null){tiles.end();tiles=null;}world=null;pilot=null;in.clear();seen=false;}
  private void open(SurfaceTexture s){eye=new Eye(s,gone);gone=null;eye.start();}
  public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){if(ok()&&run)open(s);}
  public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
  public void onSurfaceTextureUpdated(SurfaceTexture s){}
  public boolean onSurfaceTextureDestroyed(SurfaceTexture s){Eye e=eye;eye=null;seen=false;if(e!=null){e.end();gone=e;}return true;}
  public void tile(Vt t){in.add(t);Eye e=eye;if(e!=null)e.poke();}
  void fix(double lat,double lon,float bearing,boolean turned,float kmh,float acc,long at){fix=new double[]{lat,lon,bearing,turned?1:0,kmh,acc,at};Eye e=eye;if(e!=null)e.poke();}
  void rest(double lat,double lon,float bearing){rest=new double[]{lat,lon,bearing};}
  void forget(){forget=true;}
  void poke(){Eye e=eye;if(e!=null)e.poke();}
  String report(){Tiles t=tiles;return note+(seen?", "+Math.round(ms)+" ms a picture at "+SIZE[level][0]+" x "+SIZE[level][1]+", "+drawn+" squares, "+calls+" calls":"")+(t==null?"":". Map data: "+t.note+", "+t.fetched+" fetched ("+t.bytes/1024+" KB), "+t.read+" from the stereo");}
  long size(){Tiles t=tiles;return t==null?0:t.size();}
  static final int[][] SIZE={{1280,720},{1024,576},{854,480},{854,480}};

  /** Names and signs, drawn with Android's own text so that every script works. */
  private static final class Pen implements World.Ink{
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final Typeface f;Pen(Home h){Typeface t=Typeface.DEFAULT;try{t=Typeface.createFromAsset(h.getAssets(),"medium.ttf");}catch(Exception e){}f=t;}
    public World.Pix text(String s,int k){if(k==1)s=s.toUpperCase(Locale.ENGLISH);if(k==2)s="";if(s.length()>34)s=s.substring(0,33).trim()+"\u2026";p.setTypeface(f);p.setTextSize(k==1?50:42);p.setLetterSpacing(k==1?.12f:0);p.setTextAlign(Paint.Align.LEFT);int ic=k>=2?52:0,w=(int)Math.ceil(p.measureText(s))+20+ic+(k>2?8:0),h=64;Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
      if(k>=2){p.setStyle(Paint.Style.FILL);p.setColor(k==2?0xffe8a33d:k==3?0xff4c8dff:0xffe0565f);c.drawRoundRect(new RectF(8,6,60,58),9,9,p);p.setColor(0xffffffff);if(k==2){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);Path q=new Path();q.addRect(23,20,38,45,Path.Direction.CW);q.moveTo(23,30);q.lineTo(38,30);q.moveTo(42,25);q.lineTo(46,29);q.lineTo(46,42);c.drawPath(q,p);}else{p.setTextSize(34);p.setTextAlign(Paint.Align.CENTER);c.drawText(k==3?"M":"H",34,44,p);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(42);}}
      if(s.length()>0){float x=10+ic+(k>2?6:0);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9);p.setStrokeJoin(Paint.Join.ROUND);p.setColor(k==1?0x5a05080c:0xd705080c);c.drawText(s,x,45,p);p.setStyle(Paint.Style.FILL);p.setColor(k==1?0xffa9bad0:0xffdde5ee);c.drawText(s,x,45,p);}
      World.Pix o=pix(b);b.recycle();return o;}}
  static World.Pix pix(Bitmap b){ByteBuffer d=ByteBuffer.allocateDirect(b.getWidth()*b.getHeight()*4);b.copyPixelsToBuffer(d);d.position(0);return new World.Pix(b.getWidth(),b.getHeight(),d);}

  private final class Eye extends Thread {
    final SurfaceTexture st;private volatile boolean quit;private EGLDisplay d;private EGLContext x;private EGLSurface s;private EGLConfig cf;
    private Eye before;Eye(SurfaceTexture t,Eye b){super("eye");st=t;before=b;}
    void end(){quit=true;poke();try{join(900);}catch(InterruptedException e){}}
    synchronized void poke(){notify();}
    private void gl()throws Exception{d=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);int[] v=new int[2];if(!EGL14.eglInitialize(d,v,0,v,1))throw new Exception("no display");EGLConfig[] c=new EGLConfig[1];int[] n=new int[1];
      for(int ms=4;ms>=0&&n[0]==0;ms-=2){int[] at={EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_WINDOW_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_ALPHA_SIZE,8,EGL14.EGL_DEPTH_SIZE,16,EGL14.EGL_SAMPLE_BUFFERS,ms>0?1:0,EGL14.EGL_SAMPLES,ms,EGL14.EGL_NONE};EGL14.eglChooseConfig(d,at,0,c,0,1,n,0);}
      if(n[0]==0)throw new Exception("no picture format");cf=c[0];x=EGL14.eglCreateContext(d,cf,EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);if(x==null||x==EGL14.EGL_NO_CONTEXT)throw new Exception("no graphics context");glass();}
    private void glass()throws Exception{if(s!=null){EGL14.eglMakeCurrent(d,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);EGL14.eglDestroySurface(d,s);}st.setDefaultBufferSize(SIZE[level][0],SIZE[level][1]);s=EGL14.eglCreateWindowSurface(d,cf,st,new int[]{EGL14.EGL_NONE},0);if(s==null||s==EGL14.EGL_NO_SURFACE||!EGL14.eglMakeCurrent(d,s,s,x))throw new Exception("no surface, "+EGL14.eglGetError());}
    @Override public void run(){String bad=null;try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);if(before!=null)before.join(4000);before=null;if(quit)return;gl();loop();}catch(InterruptedException e){}catch(Throwable t){if(!quit)bad=t.getClass().getSimpleName()+": "+t.getMessage();}
      finally{try{if(d!=null){EGL14.eglMakeCurrent(d,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);if(s!=null)EGL14.eglDestroySurface(d,s);if(x!=null)EGL14.eglDestroyContext(d,x);EGL14.eglReleaseThread();}}catch(Throwable t){}}
      if(bad!=null){final String q=bad;a.hd.post(new Runnable(){public void run(){fails++;note="stopped, "+q;seen=false;if(eye==Eye.this)eye=null;a.sync();a.stage.kick();if(ok()&&Scene.this.run&&isAvailable())open(getSurfaceTexture());}});}}

    private void loop()throws Exception{
      World w=world;Pilot p=pilot;boolean anew=w==null;if(anew){w=new World(new Pen(a));p=new Pilot(w);}w.init();w.plain=level>=3;w.size(SIZE[level][0],SIZE[level][1]);Bitmap b=a.file("map_car.png"),c=a.file("map_brake.jpg");if(b!=null&&c!=null){if(c.getConfig()!=Bitmap.Config.ARGB_8888)c=c.copy(Bitmap.Config.ARGB_8888,false);w.setCar(pix(b),pix(c));b.recycle();c.recycle();}b=a.file("map_cut.png");if(b!=null){w.setMask(pix(b));b.recycle();}
      note=GLES20.glGetString(GLES20.GL_RENDERER);if(quit)return;world=w;pilot=p;EGL14.eglSwapInterval(d,0);Tiles t=tiles;if(t!=null&&anew)t.again();long last=0,ask=0,due=SystemClock.uptimeMillis();int idle=0,n=0;long good=0;float slow=0;
      while(!quit){
        long now=SystemClock.uptimeMillis();if(!run||mode==OFF){last=0;synchronized(this){wait(400);}due=SystemClock.uptimeMillis();continue;}
        float dt=last==0?.033f:Math.min(.1f,(now-last)/1000f);last=now;boolean fresh=false;
        for(int i=0;i<2;i++){Vt v=in.poll();if(v!=null){w.put(v);fresh=true;}}
        double[] r=rest;if(r!=null){rest=null;p.g.rest(r[0],r[1],(float)r[2]);fresh=true;}double[] f=fix;if(f!=null){fix=null;fresh=true;if(!tour)p.g.fix(f[0],f[1],(float)f[2],f[3]>0,(float)f[4],(float)f[5],(float)((SystemClock.elapsedRealtime()-f[6])/1000));}if(forget){forget=false;p.g.forget();}
        p.mode=mode;p.zoom=zoom;p.sky=sky;p.acc=acc;p.day=day;p.brake=brake;p.cutOut=cutOut;p.cutAt=a.reel.outline;p.card=card;p.tour(tour,tourKmh);boolean more=p.step(dt);
        if(now-ask>700&&p.g.known){ask=now;if(t!=null)t.want(w.wanted(),w.tiles.keySet());}road=p.g.road;
        if(more||fresh||idle<12||warm){idle=more||fresh?0:idle+1;long g0=SystemClock.uptimeMillis();w.draw(dt);if(quit)return;if(!EGL14.eglSwapBuffers(d,s)&&!quit)throw new Exception("the picture was refused, "+EGL14.eglGetError());float took=SystemClock.uptimeMillis()-g0;ms+=(took-ms)*.05f;drawn=w.drawn;calls=w.calls;if(!seen&&p.g.known){seen=true;a.hd.post(new Runnable(){public void run(){a.sync();a.stage.kick();}});}
          // Too slow for smooth driving: draw a little smaller. The picture is stretched to fit, so nothing moves.
          n++;if(++good==900)a.hd.post(new Runnable(){public void run(){fails=0;}});slow+=(took-slow)*.03f;if(n>90&&slow>38&&level<SIZE.length-1){level++;n=0;slow=20;glass();EGL14.eglSwapInterval(d,0);w.size(SIZE[level][0],SIZE[level][1]);w.plain=level>=3;}
          if(warm){synchronized(this){wait(450);}due=SystemClock.uptimeMillis();continue;}due+=mode==PARK?40:33;long z=due-SystemClock.uptimeMillis();if(z>0)Thread.sleep(z);else if(z<-120)due=SystemClock.uptimeMillis();}
        else{synchronized(this){wait(250);}last=0;due=SystemClock.uptimeMillis();}
      }}
  }
}
