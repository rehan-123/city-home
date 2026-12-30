package com.rehan.cityhome;
import static android.opengl.GLES20.*;
import java.nio.*;
import java.util.*;
/**
 * Paints the live map: ground, roads, buildings, names, the way you came and your car. Runs on its own thread with the graphics chip.
 * Uses nothing from Android but OpenGL, so the very same code can be run and looked at off the car.
 */
final class World {
  /** Turns words and small signs into pictures. style: 0 street, 1 district, 2 petrol, 3 metro, 4 hospital. */
  interface Ink{Pix text(String s,int style);}
  static final class Pix{final int w,h;final ByteBuffer px;Pix(int w,int h,ByteBuffer p){this.w=w;this.h=h;px=p;}}
  /** Where the camera is. wx, wy: place on the world map, 0 to 1. ax, ay: where that place sits on the screen, -1 to 1. */
  static final class Cam{double wx=.7,wy=.4;float bearing,pitch=62,dist=300,ax,ay=-.2f;}
  static final class Look{float day=0,windows=1,grid=0,left=0,right=0,bottom=0,top=0,cut=0,car=0,beam=1,brake=0,labels=1,bright=1;int acc=0xff86b2f2,sky=0xff223650;}

  final Cam cam=new Cam();final Look look=new Look();
  double carX,carY;float carDir;               // the car: place and heading
  private final Ink ink;private Prog pGround,pRoad,pBlock,pEdge,pSky,pTrail,pGlow,pSprite,pShade,pCut;private int quad,trailBuf;private int[] car,brk,mask;static final int COLS=8,ROWS=4;static final float TURN=62;float carSize=280,carFoot=.62f,small=1;
  /** The hole left for the parked car's film: its place on the screen, and which of the 36 outlines fits the film's picture now. */
  float cutX,cutY,cutW,cutH,cutAt;static final int CUTC=8,CUTR=5,CUTN=36;
  /** Places on the screen (1280 x 720) where names must not go: x, y, w, h. */
  volatile float[] avoid=new float[0];
  final Map<Long,Vt> tiles=new HashMap<Long,Vt>();int drawn,calls,tris;/** Leaves out the light on the roads and the building outlines, for a stereo that can't keep up. */ boolean plain;/** Something is still fading in, so another picture is needed. */ boolean busy;
  private int W=1280,H=720;private final float[] M=new float[16],T=new float[16];private double world;private float sb,cb,sp,cp,F,asp,far,near;
  static final float FOV=38;
  World(Ink i){ink=i;}
  static long key(int x,int y){return ((long)x<<32)|(y&0xffffffffL);}

  // ---- set-up ----
  private static final class Prog{final int id;private final Map<String,Integer> u=new HashMap<String,Integer>();
    Prog(String v,String f,String... at){int a=sh(GL_VERTEX_SHADER,"precision highp float;\n"+v),b=sh(GL_FRAGMENT_SHADER,"#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"+f);id=glCreateProgram();glAttachShader(id,a);glAttachShader(id,b);for(int i=0;i<at.length;i++)glBindAttribLocation(id,i,at[i]);glLinkProgram(id);int[] ok=new int[1];glGetProgramiv(id,GL_LINK_STATUS,ok,0);if(ok[0]==0)throw new IllegalStateException("link: "+glGetProgramInfoLog(id));glDeleteShader(a);glDeleteShader(b);}
    /** smoothstep is only defined for rising edges, and some are falling here, so the shaders bring their own. */
    private static int sh(int t,String s){int i=glCreateShader(t),z=s.lastIndexOf("precision ");z=s.indexOf("\n",z);int q=s.indexOf("#endif");if(q>=0)z=q+6;s=s.substring(0,z)+"\nfloat ss(float a,float b,float x){float t=clamp((x-a)/(b-a),0.,1.);return t*t*(3.-2.*t);}\n"+s.substring(z).replace("smoothstep(","ss(");glShaderSource(i,s);glCompileShader(i);int[] ok=new int[1];glGetShaderiv(i,GL_COMPILE_STATUS,ok,0);if(ok[0]==0)throw new IllegalStateException("shader: "+glGetShaderInfoLog(i));return i;}
    int u(String n){Integer i=u.get(n);if(i==null){i=glGetUniformLocation(id,n);u.put(n,i);}return i;}
    void f(String n,float a){glUniform1f(u(n),a);}void f(String n,float a,float b){glUniform2f(u(n),a,b);}void f(String n,float a,float b,float c){glUniform3f(u(n),a,b,c);}void f(String n,float a,float b,float c,float d){glUniform4f(u(n),a,b,c,d);}
    void c(String n,int c,float k){glUniform4f(u(n),((c>>16)&255)/255f*k,((c>>8)&255)/255f*k,(c&255)/255f*k,(c>>>24)/255f);}
    void m(float[] m){glUniformMatrix4fv(u("u_m"),1,false,m,0);}}

  private static final String FOG="uniform vec2 u_fog;uniform vec4 u_haze;vec3 fog(vec3 c,float w){return mix(c,u_haze.rgb,smoothstep(u_fog.x,u_fog.y,w));}\n";
  void init(){
    // Everything here is per graphics session: when the session is lost, init runs again and hands the squares over once more.
    for(Vt t:tiles.values()){t.up=0;t.ready=false;t.shown=1;for(Vt.Mesh m:all(t))m.vb=m.ib=m.eb=0;}pics.clear();show.clear();car=brk=mask=null;
    pGround=new Prog("attribute vec2 a_p;attribute vec2 a_k;uniform mat4 u_m;uniform vec4 u_c[6];varying vec3 v_c;varying float v_w;void main(){v_c=u_c[int(a_k.x+.5)].rgb;gl_Position=u_m*vec4(a_p,0.,1.);v_w=gl_Position.w;}",
      FOG+"varying vec3 v_c;varying float v_w;uniform float u_a;void main(){gl_FragColor=vec4(fog(v_c,v_w),1.)*u_a;}","a_p","a_k");
    // Roads: each corner is pushed out to the road's width, never thinner than a set number of pixels, with a one-pixel soft edge.
    pRoad=new Prog("attribute vec2 a_p;attribute vec4 a_e;uniform mat4 u_m;uniform vec4 u_c[10];uniform vec4 u_w[10];uniform vec4 u_k;varying vec4 v_c;varying float v_s,v_f,v_w;void main(){int c=int(a_e.w+.5);float w0=max(1.,(u_m*vec4(a_p,0.,1.)).w);float px=w0*u_k.y;float hw=u_w[c].x*u_k.w+u_k.z;float mn=px*u_w[c].y;float a=1.;if(hw<mn){a=mix(1.,hw/mn,u_w[c].z);hw=mn;}hw+=px*.6;v_c=vec4(u_c[c].rgb,u_c[c].a*a);v_f=hw/px;v_s=a_e.z/100.;gl_Position=u_m*vec4(a_p+a_e.xy/63.*hw*u_k.x,0.,1.);v_w=w0;}",
      FOG+"varying vec4 v_c;varying float v_s,v_f,v_w;uniform float u_glow,u_a;void main(){float s=abs(v_s);if(u_glow>0.){float g=(1.-s)*(1.-s)*u_glow*(1.-smoothstep(u_fog.x,u_fog.y,v_w));gl_FragColor=vec4(v_c.rgb*g*v_c.a,0.);}else{float a=clamp((1.-s)*v_f,0.,1.)*v_c.a*u_a;gl_FragColor=vec4(fog(v_c.rgb,v_w)*a,a);}}","a_p","a_e");
    // Buildings: they sink into the ground close to the car so the road ahead is never hidden, and a few windows are lit.
    String rise="uniform mat4 u_m;uniform vec3 u_car;uniform vec3 u_rise;float rise(vec2 p){float d=distance(p,u_car.xy)*u_car.z;return smoothstep(u_rise.x,u_rise.y,d);}\n";
    pBlock=new Prog("attribute vec2 a_p;attribute vec2 a_h;attribute vec4 a_n;"+rise+"varying vec3 v_n;varying vec2 v_q;varying float v_w,v_t,v_r;void main(){float k=rise(a_p);v_r=k;float h=a_h.x*.1*u_rise.z;v_q=vec2(a_h.y*.1,h);v_n=vec3(a_n.xy/120.,a_n.w);v_t=a_n.z;gl_Position=u_m*vec4(a_p,h*k,1.);v_w=gl_Position.w;}",
      FOG+"varying vec3 v_n;varying vec2 v_q;varying float v_w,v_t,v_r;uniform vec4 u_wall,u_roof;uniform vec2 u_sun;uniform float u_lit,u_a;float h2(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x);}void main(){vec3 c;if(v_n.z>.5)c=u_roof.rgb;else{float l=.55+.45*dot(v_n.xy,u_sun);c=u_wall.rgb*(.35+.9*l)*(.45+.55*smoothstep(0.,14.,v_q.y));"+
      "vec2 g=vec2(v_q.x/3.1,v_q.y/3.3);vec2 i=floor(g),f=fract(g);float r=h2(i+vec2(v_t*3.7,v_t*1.3));float on=step(.80,r)*step(.6,v_q.y);float w=smoothstep(.16,.24,f.x)*smoothstep(.84,.76,f.x)*smoothstep(.26,.34,f.y)*smoothstep(.82,.74,f.y);float n=1.-smoothstep(260.,620.,v_w);vec3 lamp=mix(vec3(1.,.74,.42),vec3(.72,.84,1.),step(.93,r));c+=lamp*(on*w*n+step(.8,r)*0.)*(.35+.65*fract(r*17.))*u_lit*v_r;}gl_FragColor=vec4(fog(c,v_w),1.)*u_a;}","a_p","a_h","a_n");
    pEdge=new Prog("attribute vec2 a_p;attribute vec2 a_h;"+rise+"varying float v_w,v_r;void main(){float k=rise(a_p);v_r=k;gl_Position=u_m*vec4(a_p,a_h.x*.1*u_rise.z*k+.15,1.);v_w=gl_Position.w;}","uniform vec4 u_c;uniform vec2 u_fog;varying float v_w,v_r;void main(){float a=u_c.a*(1.-smoothstep(u_fog.x*.4,u_fog.y*.8,v_w))*v_r;gl_FragColor=vec4(u_c.rgb*a,0.);}","a_p","a_h");
    pSky=new Prog("attribute vec2 a_p;varying vec2 v_p;void main(){v_p=a_p;gl_Position=vec4(a_p,0.,1.);}",
      FOG+"varying vec2 v_p;uniform vec4 u_cam,u_view,u_base,u_topc;uniform vec4 u_grid;uniform float u_a;float ln(float v,float w){float f=abs(fract(v+.5)-.5);return 1.-smoothstep(0.,w,f);}void main(){float y=v_p.y-u_cam.w,hz=u_cam.x*u_cam.z/u_cam.y;float d=y-hz;vec3 c;if(d>=0.)c=mix(u_haze.rgb,u_topc.rgb,smoothstep(0.,.55,d));else{float fw=y*u_view.x/(u_cam.x*u_cam.z-y*u_cam.y);float w=u_view.x+fw*u_cam.y;c=u_base.rgb;"+
      "if(u_grid.x>0.){float x=(v_p.x-u_view.y)*w*u_view.z/u_cam.x;vec2 q=vec2(x*u_grid.w+fw*u_grid.z,fw*u_grid.w-x*u_grid.z)/80.;float t=w/9000.;c+=u_haze.rgb*u_grid.x*(ln(q.x+u_topc.w,t)+ln(q.y+u_base.w,t))*.8;}c=fog(c,w);}gl_FragColor=vec4(c,1.)*u_a;}","a_p");
    pTrail=new Prog("attribute vec2 a_p;attribute vec4 a_e;uniform mat4 u_m;uniform vec3 u_k;varying float v_s,v_l,v_w;void main(){float w=max(1.,(u_m*vec4(a_p,0.,1.)).w);float hw=max(u_k.x,w*u_k.y*2.2)*u_k.z;v_s=a_e.z;v_l=a_e.w;v_w=w;gl_Position=u_m*vec4(a_p+a_e.xy*hw,0.,1.);}",
      "uniform vec4 u_c;uniform vec2 u_fog;varying float v_s,v_l,v_w;uniform float u_soft;void main(){float s=abs(v_s);float a=u_soft>0.?(1.-s)*(1.-s)*.5:smoothstep(1.,.62,s);a*=v_l*(1.-smoothstep(u_fog.x,u_fog.y,v_w))*u_c.a;gl_FragColor=vec4(u_c.rgb*a,u_soft>0.?0.:a);}","a_p","a_e");
    pGlow=new Prog("attribute vec2 a_p;uniform mat4 u_m;uniform vec3 u_k;varying vec2 v_p;void main(){v_p=a_p;gl_Position=u_m*vec4(a_p*u_k.x,0.,1.);}",
      "varying vec2 v_p;uniform vec4 u_c;uniform float u_beam,u_dark;void main(){float r=length(v_p);if(u_dark>0.){float a=u_dark*(1.-smoothstep(.10,.85,length(v_p*vec2(1.5,.95))));gl_FragColor=vec4(0.,0.,0.,a);return;}float a=atan(abs(v_p.x),v_p.y);float cone=smoothstep(.40,.06,a)*smoothstep(1.,.05,r)*smoothstep(.03,.13,r);float halo=(1.-smoothstep(0.,.34,r))*.35;float k=(cone*u_beam*.55+halo)*u_c.a;gl_FragColor=vec4(u_c.rgb*k,0.);}","a_p");
    pSprite=new Prog("attribute vec2 a_p;uniform vec4 u_r,u_uv;varying vec2 v_t;void main(){vec2 q=a_p*.5+.5;v_t=vec2(mix(u_uv.x,u_uv.z,q.x),mix(u_uv.w,u_uv.y,q.y));gl_Position=vec4(mix(u_r.xy,u_r.zw,q),0.,1.);}","varying vec2 v_t;uniform sampler2D u_t;uniform vec4 u_c;void main(){gl_FragColor=texture2D(u_t,v_t)*u_c;}","a_p");
    pShade=new Prog("attribute vec2 a_p;varying vec2 v_p;void main(){v_p=a_p;gl_Position=vec4(a_p,0.,1.);}","varying vec2 v_p;uniform vec4 u_s;void main(){float a=u_s.x*smoothstep(-.18,-.92,v_p.x);a=max(a,u_s.y*smoothstep(.16,.92,v_p.x));a=1.-(1.-a)*(1.-u_s.z*smoothstep(-.32,-.98,v_p.y));a=1.-(1.-a)*(1.-u_s.w*smoothstep(.55,1.,v_p.y));gl_FragColor=vec4(0.,0.,0.,a);}","a_p");
    pCut=new Prog("attribute vec2 a_p;uniform vec4 u_r;varying vec2 v_t;void main(){vec2 q=a_p*.5+.5;v_t=clamp(vec2(q.x,1.-q.y),.004,.996);gl_Position=vec4(mix(u_r.xy,u_r.zw,q),0.,1.);}","varying vec2 v_t;uniform sampler2D u_t;uniform vec4 u_a,u_b;void main(){float a=mix(texture2D(u_t,(v_t+u_a.xy)*u_b.xy).a,texture2D(u_t,(v_t+u_a.zw)*u_b.xy).a,u_b.z)*u_b.w;gl_FragColor=vec4(0.,0.,0.,a);}","a_p");
    int[] b=new int[2];glGenBuffers(2,b,0);quad=b[0];trailBuf=b[1];FloatBuffer q=ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();q.put(new float[]{-1,-1,1,-1,-1,1,1,1}).position(0);glBindBuffer(GL_ARRAY_BUFFER,quad);glBufferData(GL_ARRAY_BUFFER,32,q,GL_STATIC_DRAW);trailN=0;trailDirty=true;
    glDisable(GL_CULL_FACE);glDepthFunc(GL_LEQUAL);}
  void size(int w,int h){W=w;H=h;}
  /** Pictures of the car from behind, turned from left to right in 32 steps, and the light of its brake lamps. */
  void setCar(Pix p,Pix b){car=tex(p,true);brk=tex(b,true);}
  void setMask(Pix p){mask=tex(p,false);}
  private static int[] tex(Pix p,boolean mip){int[] t=new int[3];glGenTextures(1,t,0);t[1]=p.w;t[2]=p.h;glBindTexture(GL_TEXTURE_2D,t[0]);glPixelStorei(GL_UNPACK_ALIGNMENT,1);p.px.position(0);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,p.w,p.h,0,GL_RGBA,GL_UNSIGNED_BYTE,p.px);boolean pot=(p.w&(p.w-1))==0&&(p.h&(p.h-1))==0;if(mip&&pot)glGenerateMipmap(GL_TEXTURE_2D);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,mip&&pot?GL_LINEAR_MIPMAP_LINEAR:GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);return t;}

  // ---- map squares ----
  void put(Vt t){Vt o=tiles.put(key(t.x,t.y),t);if(o!=null)drop(o);t.used=frame;}
  private void drop(Vt t){t.dead=true;for(Vt.Mesh m:all(t))if(m.vb!=0){glDeleteBuffers(m.eb==0?2:3,new int[]{m.vb,m.ib,m.eb},0);m.vb=m.ib=m.eb=0;}}
  private static List<Vt.Mesh> all(Vt t){List<Vt.Mesh> l=new ArrayList<Vt.Mesh>(t.ground);l.addAll(t.roads);l.addAll(t.blocks);return l;}
  private static int upload(int target,Vt.Buf b){int[] i=new int[1];glGenBuffers(1,i,0);ByteBuffer d=ByteBuffer.allocateDirect(b.n).order(ByteOrder.nativeOrder());d.put(b.a,0,b.n).position(0);glBindBuffer(target,i[0]);glBufferData(target,b.n,d,GL_STATIC_DRAW);return i[0];}
  /** Hands shapes to the graphics chip a little at a time, so a new square never causes a hitch. Returns true when the square is all there. */
  private boolean feed(Vt t,int budget){if(t.ready)return true;List<Vt.Mesh> l=all(t);while(t.up<l.size()&&budget>0){Vt.Mesh m=l.get(t.up++);budget-=m.v.n;m.vb=upload(GL_ARRAY_BUFFER,m.v);m.ib=upload(GL_ELEMENT_ARRAY_BUFFER,m.i);if(m.e!=null&&m.edges>0)m.eb=upload(GL_ELEMENT_ARRAY_BUFFER,m.e);}t.ready=t.up>=l.size();return t.ready;}
  int keep=9;
  private void trim(){while(tiles.size()>keep){Vt o=null;for(Vt t:tiles.values())if(o==null||t.used<o.used)o=t;if(o==null||o.used>=frame-2)return;tiles.remove(key(o.x,o.y));drop(o);}}
  /** The squares the camera can see, nearest first. */
  List<int[]> wanted(){camera();final List<int[]> l=new ArrayList<int[]>();int n=1<<Vt.Z;final double tx=cam.wx*n,ty=cam.wy*n;final double m=world/n;int r=(int)Math.min(3,Math.ceil(far/m));for(int j=-r;j<=r;j++)for(int i=-r;i<=r;i++){int x=(int)Math.floor(tx)+i,y=(int)Math.floor(ty)+j;double cx=(x+.5-tx)*m,cy=(y+.5-ty)*m;if((i==0&&j==0)||sees(cx,-cy,m*.71))l.add(new int[]{x,y});}
    Collections.sort(l,new Comparator<int[]>(){double d(int[] a){return Math.hypot(a[0]+.5-tx-sb*.25,a[1]+.5-ty+cb*.25);}public int compare(int[] a,int[] b){return Double.compare(d(a),d(b));}});while(l.size()>keep)l.remove(l.size()-1);return l;}

  // ---- camera ----
  private void camera(){double la=Vt.lat(cam.wy);world=Vt.world(la);double b=Math.toRadians(cam.bearing),p=Math.toRadians(cam.pitch);sb=(float)Math.sin(b);cb=(float)Math.cos(b);sp=(float)Math.sin(p);cp=(float)Math.cos(p);F=(float)(1/Math.tan(Math.toRadians(FOV/2)));asp=W/(float)H;far=Math.max(Math.min(plain?1500:2900,cam.dist*5.5f+450),cam.dist*2.7f);near=Math.min(cam.dist*2.1f+120,far*.62f);}
  /** Matrix from map units (origin ox, oy metres east and south of the camera's target, scale k metres a unit) to the screen. */
  private void matrix(double ox,double oy,double k,float[] o){
    // east = ox + k u, north = -(oy + k v); turned by the bearing, then tipped by the pitch
    double fa=F/asp,zn=Math.max(4,cam.dist*.05),fz=far*1.3,A=(fz+zn)/(zn-fz),B=2*fz*zn/(zn-fz);
    double xu=cb*k,xv=sb*k,x0=cb*ox+sb*oy;double yu=sb*k,yv=-cb*k,y0=sb*ox-cb*oy;             // x' and y' (forward)
    double[] X={xu,xv,0,x0},Y={yu*cp,yv*cp,sp,y0*cp},Q={-yu*sp,-yv*sp,cp,-y0*sp-cam.dist};     // eye space
    for(int c=0;c<4;c++){double w=-Q[c];o[c*4]=(float)(X[c]*fa+cam.ax*w);o[c*4+1]=(float)(Y[c]*F+cam.ay*w);o[c*4+2]=(float)(Q[c]*A+(c==3?B:0));o[c*4+3]=(float)w;}}
  /** Can a circle on the ground be seen? e, n: metres east and north of the camera's target. */
  private boolean sees(double e,double n,double r){double x=e*cb-n*sb,y=e*sb+n*cb,w=cam.dist+y*sp,fa=F/asp;if(w+r<1||w-r>far)return false;double q=r*(fa+1.4);return x*fa+(1+cam.ax)*w>-q&&-x*fa+(1-cam.ax)*w>-q&&y*cp*F+(1+cam.ay)*w>-r*(F+1.4);}
  /** Screen place (1280 x 720) of a point z metres up; o[2] is how far away it is. */
  private void project(double wx,double wy,float z,float[] o){double e=(wx-cam.wx)*world,n=-(wy-cam.wy)*world,x=e*cb-n*sb,y=e*sb+n*cb,w=cam.dist+y*sp-z*cp;if(w<1){o[2]=-1;return;}o[0]=(float)((x*F/asp/w+cam.ax)*640+640);o[1]=(float)(360-((y*cp+z*sp)*F/w+cam.ay)*360);o[2]=(float)w;}

  // ---- one picture ----
  private long frame=0;private static final float[] LAND=new float[24],ROAD=new float[40],WIDE=new float[40];
  private static void col(float[] a,int i,int c,float k){a[i*4]=((c>>16)&255)/255f*k;a[i*4+1]=((c>>8)&255)/255f*k;a[i*4+2]=(c&255)/255f*k;a[i*4+3]=(c>>>24)/255f;}
  static final int[] CL={0xff0b0e13,0xff0c1312,0xff0d1413,0xff0e1615,0xff0c1926,0xff10141a},CR={0xff10202f,0x59222a33,0xff1d242d,0xff232a34,0xff343e4b,0xff465364,0xff607186,0xff7f93ad,0xff98adc9,0xffaac0dd};
  static final float[] HW={3,1,1.6f,2.6f,4.2f,5.6f,7,8.5f,9.5f,10.5f},MN={.3f,.2f,.4f,.3f,.45f,.6f,.75f,.9f,1,1.1f},FD={1,1,.6f,1,.75f,.5f,.3f,.15f,0,0};
  private int haze,base;
  private void begin(Prog p){glUseProgram(p.id);p.f("u_fog",near,far);p.c("u_haze",haze,1);}
  private void quad(){glBindBuffer(GL_ARRAY_BUFFER,quad);glEnableVertexAttribArray(0);glVertexAttribPointer(0,2,GL_FLOAT,false,8,0);glDrawArrays(GL_TRIANGLE_STRIP,0,4);calls++;}
  private static int mix(int a,int b,float k){int o=0xff;for(int s=16;s>=0;s-=8)o=o<<8|Math.round(((a>>s)&255)*(1-k)+((b>>s)&255)*k);return o;}

  void draw(float dt){
    frame++;calls=tris=0;busy=false;camera();Look L=look;float br=L.bright*(1+L.day*.55f);haze=mix(0xff0a0e15,L.sky,.55f);base=mix(CL[0],0xff1a212b,L.day*.35f);
    for(int i=0;i<6;i++)col(LAND,i,CL[i],br*(i==4?1.15f:1));for(int i=0;i<10;i++){col(ROAD,i,CR[i],br);WIDE[i*4]=HW[i];WIDE[i*4+1]=MN[i];WIDE[i*4+2]=FD[i];}
    glViewport(0,0,W,H);glDepthMask(true);glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);glDisable(GL_DEPTH_TEST);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
    // sky and bare ground
    begin(pSky);pSky.f("u_cam",F,sp,cp,cam.ay);pSky.f("u_view",cam.dist,cam.ax,asp,0);double g=80;pSky.f("u_base",((base>>16)&255)/255f*br,((base>>8)&255)/255f*br,(base&255)/255f*br,(float)frac(-cam.wy*world/g));int tp=mix(0xff030406,L.sky,.10f);pSky.f("u_topc",((tp>>16)&255)/255f,((tp>>8)&255)/255f,(tp&255)/255f,(float)frac(cam.wx*world/g));pSky.f("u_grid",L.grid,0,sb,cb);pSky.f("u_a",1);quad();
    // which squares are in view
    List<Vt> l=new ArrayList<Vt>();int n=1<<Vt.Z;double m=world/n;int room=700000;for(Vt t:tiles.values()){double cx=(t.x+.5)/n-cam.wx,cy=(t.y+.5)/n-cam.wy;if(!sees(cx*world,-cy*world,m*.72))continue;t.used=frame;if(!t.ready){busy=true;if(room<=0)continue;feed(t,room);room=0;if(!t.ready)continue;}t.shown=Math.min(1,t.shown+dt/.6f);if(t.shown<1)busy=true;l.add(t);}
    trim();drawn=l.size();float mpu=(float)(m/Vt.EXT);
    glEnableVertexAttribArray(0);glEnableVertexAttribArray(1);
    begin(pGround);glUniform4fv(pGround.u("u_c"),6,LAND,0);for(Vt t:l){at(t,pGround);pGround.f("u_a",t.shown);for(Vt.Mesh q:t.ground)if(vis(t,q)){bind(q);glVertexAttribPointer(0,2,GL_SHORT,false,8,0);glVertexAttribPointer(1,2,GL_UNSIGNED_BYTE,false,8,4);tri(q);}}
    // roads: dark edge, then the surface, then the light of the main roads
    begin(pRoad);glUniform4fv(pRoad.u("u_w"),10,WIDE,0);float pxm=1/(F*H/2);float wide=1+Math.min(.9f,Math.max(0,cam.dist-250)/900);
    float[] dark=new float[40];for(int i=0;i<10;i++){dark[i*4]=.018f;dark[i*4+1]=.022f;dark[i*4+2]=.030f;dark[i*4+3]=i>=Vt.TERTIARY?.85f:0;}
    for(int pass=0;pass<2;pass++){glUniform4fv(pRoad.u("u_c"),10,pass==0?dark:ROAD,0);pRoad.f("u_k",1/mpu,pxm,pass==0?2.2f:0,wide);pRoad.f("u_glow",0);for(Vt t:l){at(t,pRoad);pRoad.f("u_a",t.shown);roads(t);}}
    if(!plain){glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_COLOR);float[] gl=new float[40];for(int i=0;i<10;i++){col(gl,i,mix(L.acc,0xffffffff,.15f),1);gl[i*4+3]=i>=Vt.PRIMARY?1:i==Vt.SECONDARY?.45f:0;}glUniform4fv(pRoad.u("u_c"),10,gl,0);pRoad.f("u_k",1/mpu,pxm,18,wide);pRoad.f("u_glow",.13f*(1-L.day*.6f));for(Vt t:l){at(t,pRoad);roads(t);}}
    glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);trail(L);
    // buildings
    glEnable(GL_DEPTH_TEST);glEnableVertexAttribArray(2);begin(pBlock);int wall=mix(0xff202936,0xff55606e,L.day*.35f),roof=mix(0xff18202a,0xff3d4855,L.day*.4f);pBlock.c("u_wall",wall,br);pBlock.c("u_roof",roof,br);float a=(float)Math.toRadians(250);pBlock.f("u_sun",(float)Math.sin(a),(float)Math.cos(a));pBlock.f("u_lit",L.windows*(1-L.day));
    float r0=cam.dist*.10f+18,r1=cam.dist*.42f+70;pBlock.f("u_rise",r0,r1,1);
    for(Vt t:l){if(t.blocks.size()==0)continue;at(t,pBlock);who(t,pBlock,mpu);pBlock.f("u_a",1);for(Vt.Mesh q:t.blocks)if(vis(t,q)){bind(q);glVertexAttribPointer(0,2,GL_SHORT,false,12,0);glVertexAttribPointer(1,2,GL_SHORT,false,12,4);glVertexAttribPointer(2,4,GL_BYTE,false,12,8);tri(q);}}
    glDisableVertexAttribArray(2);glDepthMask(false);glBlendFunc(GL_ONE,GL_ONE);glUseProgram(pEdge.id);pEdge.f("u_fog",near,far);pEdge.c("u_c",mix(0xff5d7596,L.acc,.35f),br);glUniform4f(pEdge.u("u_c"),.30f,.40f,.55f,.42f);pEdge.f("u_rise",r0,r1,1);
    if(!plain)for(Vt t:l){if(t.blocks.size()==0)continue;at(t,pEdge);who(t,pEdge,mpu);for(Vt.Mesh q:t.blocks)if(q.eb!=0&&vis(t,q)){glBindBuffer(GL_ARRAY_BUFFER,q.vb);glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,q.eb);glVertexAttribPointer(0,2,GL_SHORT,false,12,0);glVertexAttribPointer(1,2,GL_SHORT,false,12,4);glDrawElements(GL_LINES,q.edges,GL_UNSIGNED_SHORT,0);calls++;}}
    glDepthMask(true);glDisable(GL_DEPTH_TEST);glDisableVertexAttribArray(1);
    if(L.car>.01f)car(L);
    glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
    glUseProgram(pShade.id);pShade.f("u_s",L.left,L.right,L.bottom,L.top);quad();
    names(l,dt,L);
    if(mask!=null&&L.cut>.003f){glBlendFunc(GL_ZERO,GL_ONE_MINUS_SRC_ALPHA);int i=((int)Math.floor(cutAt)%CUTN+CUTN)%CUTN,j=(i+1)%CUTN;glUseProgram(pCut.id);glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,mask[0]);glUniform1i(pCut.u("u_t"),0);pCut.f("u_r",cutX/640-1,1-(cutY+cutH)/360,(cutX+cutW)/640-1,1-cutY/360);pCut.f("u_a",i%CUTC,i/CUTC,j%CUTC,j/CUTC);pCut.f("u_b",1f/CUTC,1f/CUTR,(float)frac(cutAt),L.cut);quad();glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);}
  }
  private static double frac(double v){return v-Math.floor(v);}
  private void at(Vt t,Prog p){int n=1<<Vt.Z;matrix((t.x/(double)n-cam.wx)*world,(t.y/(double)n-cam.wy)*world,world/n/Vt.EXT,T);p.m(T);}
  private void who(Vt t,Prog p,float mpu){int n=1<<Vt.Z;p.f("u_car",(float)((cam.wx*n-t.x)*Vt.EXT),(float)((cam.wy*n-t.y)*Vt.EXT),mpu);}
  private boolean vis(Vt t,Vt.Mesh q){int n=1<<Vt.Z;double u=world/n/Vt.EXT,cx=((q.x0+q.x1)/2/Vt.EXT+t.x)/n-cam.wx,cy=((q.y0+q.y1)/2/Vt.EXT+t.y)/n-cam.wy;return sees(cx*world,-cy*world,Math.hypot(q.x1-q.x0,q.y1-q.y0)/2*u+q.top);}
  private void bind(Vt.Mesh q){glBindBuffer(GL_ARRAY_BUFFER,q.vb);glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,q.ib);}
  private void tri(Vt.Mesh q){glDrawElements(GL_TRIANGLES,q.count,GL_UNSIGNED_SHORT,0);calls++;tris+=q.count/3;}
  private void roads(Vt t){for(Vt.Mesh q:t.roads)if(q.count>0&&vis(t,q)){bind(q);glVertexAttribPointer(0,2,GL_SHORT,false,8,0);glVertexAttribPointer(1,4,GL_BYTE,false,8,4);tri(q);}}

  // ---- the way you came ----
  private int trailN;private boolean trailDirty=true;private double[] tr=new double[0];private int trn;private double tox,toy;
  /** World places, oldest first. */
  void trail(double[] p,int n){tr=p;trn=n;trailDirty=true;}
  private void trail(Look L){
    if(trn<2||L.car<=.01f)return;
    if(trailDirty){trailDirty=false;tox=tr[trn*2-2];toy=tr[trn*2-1];FloatBuffer b=ByteBuffer.allocateDirect((trn+0)*2*6*4).order(ByteOrder.nativeOrder()).asFloatBuffer();float lx=0,ly=0;trailN=0;for(int i=0;i<trn;i++){int p=Math.max(0,i-1),q=Math.min(trn-1,i+1);double dx=(tr[q*2]-tr[p*2])*world,dy=(tr[q*2+1]-tr[p*2+1])*world,l=Math.hypot(dx,dy);if(l>0){lx=(float)(dx/l);ly=(float)(dy/l);}float a=Math.min(1,(i+1)/Math.min(60f,trn));for(int s=-1;s<=1;s+=2){b.put((float)((tr[i*2]-tox)*world)).put((float)((tr[i*2+1]-toy)*world)).put(-ly*s).put(lx*s).put(s).put(a);trailN++;}}
      b.position(0);glBindBuffer(GL_ARRAY_BUFFER,trailBuf);glBufferData(GL_ARRAY_BUFFER,trailN*24,b,GL_DYNAMIC_DRAW);}
    glUseProgram(pTrail.id);matrix((tox-cam.wx)*world,(toy-cam.wy)*world,1,T);pTrail.m(T);pTrail.f("u_fog",near,far);glBindBuffer(GL_ARRAY_BUFFER,trailBuf);glVertexAttribPointer(0,2,GL_FLOAT,false,24,0);glVertexAttribPointer(1,4,GL_FLOAT,false,24,8);
    pTrail.c("u_c",L.acc,1);glUniform4f(pTrail.u("u_c"),((L.acc>>16)&255)/255f,((L.acc>>8)&255)/255f,(L.acc&255)/255f,L.car);
    glBlendFunc(GL_ONE,GL_ONE);pTrail.f("u_soft",1);pTrail.f("u_k",2.6f,1/(F*H/2),4.2f);glDrawArrays(GL_TRIANGLE_STRIP,0,trailN);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);pTrail.f("u_soft",0);pTrail.f("u_k",2.6f,1/(F*H/2),1);glDrawArrays(GL_TRIANGLE_STRIP,0,trailN);calls+=2;}

  // ---- the car ----
  private final float[] pt=new float[3];
  private void car(Look L){
    project(carX,carY,0,pt);if(pt[2]<0)return;double b=Math.toRadians(carDir);float cs=(float)Math.cos(b),sn=(float)Math.sin(b);
    // ground light and shadow, lying flat under the car and turned with it
    matrix((carX-cam.wx)*world,(carY-cam.wy)*world,1,M);float[] R=new float[16];for(int i=0;i<4;i++){R[i]=M[i]*cs+M[4+i]*sn;R[4+i]=M[i]*sn-M[4+i]*cs;R[8+i]=M[8+i];R[12+i]=M[12+i];}
    float mp=pt[2]/(F*360);   // metres a pixel is worth at the car
    glUseProgram(pGlow.id);pGlow.m(R);glUniform4f(pGlow.u("u_c"),((L.acc>>16)&255)/255f,((L.acc>>8)&255)/255f,(L.acc&255)/255f,L.car);pGlow.f("u_beam",L.beam);
    glBlendFunc(GL_ONE,GL_ONE);pGlow.f("u_dark",0);pGlow.f("u_k",mp*300*small,0,0);quad();glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);pGlow.f("u_dark",.75f*L.car);pGlow.f("u_k",mp*carSize*small*.42f,0,0);quad();
    if(car==null)return;float rel=((carDir-cam.bearing)%360+540)%360-180;int c=Math.round((Math.max(-TURN,Math.min(TURN,rel))/TURN+1)/2*(COLS*ROWS-1));float x=pt[0]-carSize*small/2,y=pt[1]-carSize*small*carFoot,u=(c%COLS)/(float)COLS,v=(c/COLS)/(float)ROWS;
    sprite(car,x,y,carSize*small,carSize*small,u,v,u+1f/COLS,v+1f/ROWS,L.car);if(L.brake>.01f){glBlendFunc(GL_ONE,GL_ONE);sprite(brk,x,y,carSize*small,carSize*small,u,v,u+1f/COLS,v+1f/ROWS,L.car*L.brake);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);}}
  private void sprite(int[] t,float x,float y,float w,float h,float u0,float v0,float u1,float v1,float k){glUseProgram(pSprite.id);glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,t[0]);pSprite.f("u_r",x/640-1,1-(y+h)/360,(x+w)/640-1,1-y/360);pSprite.f("u_uv",u0,v0,u1,v1);glUniform4f(pSprite.u("u_c"),k,k,k,k);glUniform1i(pSprite.u("u_t"),0);quad();}

  // ---- names ----
  private static final class Tag{Vt.Name n;double wx,wy;float k;boolean on,hit;float score,x,y,w,h;int[] tex;String id;}
  private final Map<String,int[]> pics=new LinkedHashMap<String,int[]>(64,.75f,true);private final List<Tag> show=new ArrayList<Tag>();private float since=1;
  private void names(List<Vt> l,float dt,Look L){
    if(L.labels<=.01f)return;since+=dt;if(since>.35f){since=0;pick(l);}
    int made=0;float[] av=avoid;for(Iterator<Tag> it=show.iterator();it.hasNext();){Tag t=it.next();t.k+=t.on?dt/.35f:-dt/(t.hit?.12f:.35f);if(t.k<=0&&!t.on){it.remove();continue;}if(t.on?t.k<1:t.k>0)busy=true;t.k=Math.max(0,Math.min(1,t.k));project(t.wx,t.wy,t.n.kind==1?30:t.n.kind==0?4:9,pt);if(pt[2]<0){t.on=false;continue;}
      // The camera may carry a name towards a panel: it goes before it gets there.
      float hw=t.w/2+4,hh=t.h/2+4;boolean out=pt[0]-hw<0||pt[0]+hw>1280||pt[1]-hh<0||pt[1]+hh>720;for(int i=0;i+3<av.length&&!out;i+=4)out=pt[0]+hw>av[i]&&pt[0]-hw<av[i]+av[i+2]&&pt[1]+hh>av[i+1]&&pt[1]-hh<av[i+1]+av[i+3];if(out){t.on=false;t.hit=true;}else t.hit=false;
      if(t.tex==null){int[] q=pics.get(t.id);if(q==null){if(made++>1){t.k=0;continue;}Pix p=ink.text(t.n.s,t.n.kind);if(p==null)continue;q=tex(p,false);pics.put(t.id,q);if(pics.size()>72){Iterator<Map.Entry<String,int[]>> z=pics.entrySet().iterator();int[] old=z.next().getValue();boolean busy=false;for(Tag s:show)if(s.tex==old)busy=true;if(!busy){z.remove();glDeleteTextures(1,old,0);}}}t.tex=q;}
      float s=size(t.n.kind,pt[2]),w=t.tex[1]*s,h=t.tex[2]*s,far=1-sm(cam.dist*2.4f+150,this.far*.9f,pt[2]);sprite(t.tex,Math.round(pt[0]-w/2),Math.round(pt[1]-(t.n.kind==0||t.n.kind==1?h/2:h)),w,h,0,0,1,1,t.k*L.labels*far*(t.n.kind==1?.75f:1));}}
  private float size(int kind,float w){return kind==1?.5f:.5f*Math.max(.72f,Math.min(1,cam.dist*1.7f/w));}
  private static float sm(float a,float b,float x){float k=Math.max(0,Math.min(1,(x-a)/(b-a)));return k*k*(3-2*k);}
  /** Chooses which names to show: the biggest and nearest that fit without touching each other, the car or the panels. */
  private void pick(List<Vt> l){
    int n=1<<Vt.Z;List<Tag> c=new ArrayList<Tag>();float lim=cam.dist*2.6f+250;Set<String> seen=new HashSet<String>();float[] av=avoid;
    for(Vt t:l)for(Vt.Name m:t.names){double wx=(t.x+m.x/(double)Vt.EXT)/n,wy=(t.y+m.y/(double)Vt.EXT)/n;project(wx,wy,m.kind==1?30:4,pt);if(pt[2]<0||pt[2]>(m.kind==1?lim*1.5f:lim))continue;Tag g=null;for(Tag s:show)if(s.n==m)g=s;if(g==null){g=new Tag();g.n=m;g.wx=wx;g.wy=wy;g.id=m.kind+m.s;}
      if(g.n.kind==0&&m.rank>=5&&pt[2]>cam.dist*1.5f+60)continue;float s=size(m.kind,pt[2]);g.w=(m.kind==2?30:m.s.length()*(m.kind==1?15:11.5f)+(m.kind>2?34:0))*s*2;g.h=(m.kind==1?26:24)*s*2;g.x=pt[0];g.y=pt[1];
      g.score=(g.on?-.8f:0)+m.rank*.55f+pt[2]/cam.dist*1.1f+(m.kind==1?-1.6f:m.kind==2?-.9f:m.kind==3?-1.2f:0)+(float)Math.abs(g.x-(cam.ax*640+640))/900;c.add(g);}
    Collections.sort(c,new Comparator<Tag>(){public int compare(Tag a,Tag b){return Float.compare(a.score,b.score);}});
    for(Tag s:show)s.on=false;List<float[]> box=new ArrayList<float[]>();for(int i=0;i+3<av.length;i+=4)box.add(new float[]{av[i],av[i+1],av[i]+av[i+2],av[i+1]+av[i+3]});project(carX,carY,0,pt);if(look.car>.3f&&pt[2]>0)box.add(new float[]{pt[0]-carSize*small*.24f,pt[1]-carSize*small*.40f,pt[0]+carSize*small*.24f,pt[1]+carSize*small*.18f});
    int k=0;for(Tag g:c){if(k>=12)break;String id=g.n.kind==2?"":g.id;if(id.length()>0&&seen.contains(id))continue;float[] b={g.x-g.w/2-10,g.y-g.h/2-10,g.x+g.w/2+10,g.y+g.h/2+10};if(b[0]<8||b[2]>1272||b[1]<8||b[3]>712)continue;boolean ok=true;for(float[] q:box)if(b[0]<q[2]&&b[2]>q[0]&&b[1]<q[3]&&b[3]>q[1]){ok=false;break;}if(!ok)continue;box.add(b);if(id.length()>0)seen.add(id);g.on=true;if(!show.contains(g)){g.k=0;show.add(g);}k++;}}
}
