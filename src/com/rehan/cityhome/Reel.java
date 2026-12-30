package com.rehan.cityhome;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.SurfaceTexture;
import android.media.*;
import android.os.*;
import android.view.*;
import java.nio.ByteBuffer;
import java.util.*;
/**
 * Plays the film of the car behind the home screen with the stereo's hardware video decoder. All clips share one decoder and are fed to it one
 * after another, so loops and changes have no gap. If anything goes wrong it steps aside and the still pictures carry on.
 */
final class Reel extends TextureView implements TextureView.SurfaceTextureListener {
  static final int FPS=30;static final long US=1000000L/FPS;
  private static java.nio.ByteBuffer film;private static int[] pos,size;private static MediaFormat fmt;private static int[][] clip;
  private final Home a;private Worker w,last;private boolean want;int fails;String note="not started";
  /** Written by the home screen, read by the player. */
  volatile boolean moving,hold;volatile float rate=1;private volatile int jump=-1;private int first=Cut.PARK;
  volatile long shown,late;/** Which outline of the parked car fits the picture on the glass: they were traced every tenth picture. */ volatile float outline;
  Reel(Home h){super(h);a=h;setSurfaceTextureListener(this);}

  boolean usable(){return fails<2;}boolean running(){return w!=null&&!w.quit;}
  void on(){if(a.cover.on)return;want=true;if(w==null&&isAvailable()&&usable())begin(getSurfaceTexture());}
  /** Hands the decoder back to the stereo, for example when another app comes up or a camera is opened. */
  void off(){want=false;if(w!=null)w.end();}
  private void begin(SurfaceTexture s){jump=-1;w=last=new Worker(s,last,first);first=Cut.PARK;w.start();}
  /** Cuts to a clip now, or starts with it when the player next starts. */
  void play(int s){if(running())jump=s;else first=s;}
  public void onSurfaceTextureAvailable(SurfaceTexture s,int x,int y){if(want&&usable())begin(s);}
  public void onSurfaceTextureSizeChanged(SurfaceTexture s,int x,int y){}
  public void onSurfaceTextureUpdated(SurfaceTexture s){}
  public boolean onSurfaceTextureDestroyed(SurfaceTexture s){Worker q=w;if(q!=null){q.end();try{q.join(800);}catch(InterruptedException e){}}return true;}
  String report(){long n=shown;return fails>0||n==0?note:n+" pictures, "+late+" late ("+Math.round(100f*late/n)+"%), "+note;}

  /** The film sits in the app uncompressed. It is mapped, not loaded, so its size costs no memory; the player keeps only a list of where each picture starts. */
  private static synchronized void load(Context c)throws Exception{if(film!=null)return;
    Scanner q=new Scanner(c.getAssets().open("reel.txt"),"UTF-8").useDelimiter("\\A");int[][] t=Cut.table(q.next());q.close();int need=0;for(int[] k:t)need=Math.max(need,k[0]+k[1]);
    AssetFileDescriptor f=c.getAssets().openFd("reel.bin");java.io.FileInputStream in=f.createInputStream();ByteBuffer b;try{b=in.getChannel().map(java.nio.channels.FileChannel.MapMode.READ_ONLY,f.getStartOffset(),f.getLength());}finally{in.close();}
    // header: "REEL", width, height, pictures, sizes of the two setup blocks, the blocks, then the size of every picture
    if(b.getInt()!=0x5245454c)throw new IllegalStateException("not a film");int w=b.getInt(),h=b.getInt(),n=b.getInt();byte[] a=new byte[b.getInt()],d=new byte[b.getInt()];b.get(a);b.get(d);if(n<need||n>100000)throw new IllegalStateException("film has "+n+" pictures, needs "+need);
    int[] z=new int[n],p=new int[n];int big=0;for(int i=0;i<n;i++){z[i]=b.getInt();big=Math.max(big,z[i]);}int at=b.position();for(int i=0;i<n;i++){p[i]=at;at+=z[i];}if(at!=b.limit())throw new IllegalStateException("film is cut short");
    MediaFormat m=MediaFormat.createVideoFormat("video/avc",w,h);m.setByteBuffer("csd-0",ByteBuffer.wrap(a));m.setByteBuffer("csd-1",ByteBuffer.wrap(d));m.setInteger(MediaFormat.KEY_FRAME_RATE,FPS);m.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,Math.max(big+1024,1<<18));fmt=m;clip=t;pos=p;size=z;film=b;}

  private final class Worker extends Thread {
    final SurfaceTexture st;private Worker before;final int start;volatile boolean quit;
    Worker(SurfaceTexture s,Worker b,int i){super("reel");st=s;before=b;start=i;}
    void end(){quit=true;interrupt();tell(-1);}
    /** Lets the home screen know which clip is on the glass now; -1 means none. */
    void tell(final int s){a.hd.post(new Runnable(){public void run(){if(w==Worker.this&&(s<0||!quit)){if(s<0)w=null;a.clip(s);if(s<0&&want&&isAvailable()&&usable())begin(getSurfaceTexture());}}});}
    @Override public void run(){MediaCodec c=null;Surface sf=null;String bad=null;
      try{if(before!=null)before.join(2000);before=null;if(quit)return;android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);load(a);sf=new Surface(st);c=MediaCodec.createDecoderByType("video/avc");c.configure(fmt,sf,null,0);c.start();note=c.getName();loop(c);}
      catch(InterruptedException e){}catch(Throwable t){if(!quit)bad=t.getClass().getSimpleName()+": "+t.getMessage();}
      finally{try{if(c!=null)c.stop();}catch(Throwable t){}try{if(c!=null)c.release();}catch(Throwable t){}if(sf!=null)sf.release();}
      if(bad!=null){final String q=bad;a.hd.post(new Runnable(){public void run(){fails++;note="stopped, "+q;}});quit=true;tell(-1);}}

    private void loop(MediaCodec c)throws InterruptedException{
      MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();int[] tag=new int[256];int s=start,i=0,on=-1,deep=4;long fed=0,out=0,skip=0,last=now(),free=last;double due=0;
      while(!quit){
        int j=jump;if(j>=0){jump=-1;s=j;i=0;skip=fed;}                       // a cut: whatever is still queued is thrown away unseen
        boolean gave=false;
        if(fed-out<deep){int b=c.dequeueInputBuffer(0);if(b>=0){if(i>=clip[s][1]){s=Cut.next(s,moving);i=0;}int e=clip[s][0]+i;ByteBuffer q=c.getInputBuffer(b),d=film.duplicate();d.limit(pos[e]+size[e]);d.position(pos[e]);q.clear();q.put(d);c.queueInputBuffer(b,0,size[e],fed*US,i==0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);tag[(int)(fed&255)]=s<<16|i;fed++;i++;gave=true;}}
        int o=c.dequeueOutputBuffer(bi,gave?0:6000);
        if(o>=0){last=free=now();long m=Math.round(bi.presentationTimeUs/(double)US);out=Math.max(out,m+1);
          if(m<skip){c.releaseOutputBuffer(o,false);continue;}
          int t=tag[(int)(m&255)],k=t>>16;boolean stop=false;
          // Waits with the picture in hand while the car stands still in the driving view, or while another screen is up.
          while(!quit&&(hold||(k==Cut.DRIVE&&rate<=0&&on==k))){if(jump>=0){stop=true;break;}Thread.sleep(25);due=0;}
          if(quit)return;if(stop){c.releaseOutputBuffer(o,false);last=now();continue;}
          long n=now();if(due<=0||n-due>200)due=n;if(n<due)Thread.sleep(Math.round(due-n));else if(n-due>20)late++;
          c.releaseOutputBuffer(o,true);shown++;outline=k==Cut.PARK?(t&0xffff)/10f:0;due+=1000d/FPS/(k==Cut.DRIVE?Math.max(.4f,rate):1);
          if(k!=on||shown==60){on=k;tell(k);}last=now();}
        else if(!gave){long n=now();if(n-last>120&&n-free>120&&deep<24){deep+=4;free=n;}   // some decoders want more in hand before they answer
          if(n-last>3000)throw new IllegalStateException("no picture for three seconds");}
      }}
    private long now(){return SystemClock.uptimeMillis();}
  }
}
