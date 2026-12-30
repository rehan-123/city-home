package com.rehan.cityhome;
import static com.rehan.cityhome.Theme.a;
import java.util.*;
/** The car and the speed. The film of the car plays underneath; this draws the same car as still pictures until it does, and whenever it can't. */
public final class Stage {
  public static final float H=564;
  /** A picture and its place on the 1280 x 720 screen. Black in it adds nothing. */
  public static final class Pic{final Object img;final float x,y,w,h;public Pic(Object i,float[] b){img=i;x=b[0];y=b[1];w=b[2];h=b[3];}}
  public Pic key,lamp,rKey,rGo,rLamp,rBrake;public Pic[] sweep=new Pic[0],pass=new Pic[0];
  public float speed=0,shown=0,phase=0,lights=0,brake=0,drive=0,sweepT=-1,bye=-1,up=1;
  public boolean driving=false,fix=false,demo=false;
  /** easy: nothing loops. The speed jumps to each new GPS reading and the picture is only drawn when something changed. braking: set with each reading. */
  public boolean easy=false,braking=false;
  /** plain: the light-line look, which has no car and no speed dial. Only the start-up film and the goodbye words are drawn here. */
  public boolean plain=false;
  /** mid: the look in between. The car is one still picture standing in front of the light line, and while driving the line fills up with the speed. lit: a picture of the whole line. */
  public boolean mid=false;public Object lit;/** What the car stands in front of, a still picture of the whole screen; null is black. */ public Object wall;Pic mFront,mRear;private float gauge=1;
  static final float LY=60,LH=520,FULL=140;private float last=0,t=0;
  /** The film: is it running, which clip is on, how much of it shows, and the picture a cut dissolves from. */
  public boolean reel=false,film=false,byeFilm=false,wide=false,front=false;public int seg=-1,snapTo=-1;public float live=0,snapK=0;private float snapAge=0;public Object snap;private boolean snapW;private long mark=-1;public boolean dirty=true;

  /** Reads "name x y w h" lines. */
  public static Map<String,float[]> boxes(String s){Map<String,float[]> m=new HashMap<String,float[]>();for(String l:s.trim().split("\\s*\n\\s*")){String[] q=l.split(" ");m.put(q[0],new float[]{Float.parseFloat(q[1]),Float.parseFloat(q[2]),Float.parseFloat(q[3]),Float.parseFloat(q[4])});}return m;}
  public void set(Map<String,Pic> m){key=m.get("f_key");lamp=m.get("f_lamps");mFront=m.get("m_front");mRear=m.get("m_rear");rKey=m.get("r_key");rGo=m.get("r_go");rLamp=m.get("r_lamps");rBrake=m.get("r_brake");sweep=row(m,"f_sw");pass=row(m,"r_sw");}
  private static Pic[] row(Map<String,Pic> m,String n){List<Pic> l=new ArrayList<Pic>();for(int i=0;;i++){Pic p=m.get(n+(i<10?"0":"")+i);if(p==null)break;l.add(p);}return l.toArray(new Pic[0]);}
  /** Once the film has proved itself, the light sweeps for the stills are only taking up memory. */
  public void trim(){sweep=new Pic[0];pass=new Pic[0];rGo=null;}

  /** Moves everything on by dt seconds; false means nothing needs redrawing any more. */
  public boolean step(float dt){
    dt=Math.min(dt,.1f);t+=dt;float target=demo?demo():fix?speed:driving?shown:0;
    boolean calmly=easy&&!demo;if(calmly)shown=target;else{shown+=(target-shown)*(1-(float)Math.exp(-dt/.4f));if(Math.abs(target-shown)<.05f)shown=target;}
    float acc=(shown-last)/dt/3.6f;last=shown;if(calmly)brake=braking&&shown>1?1:0;else brake+=((acc<-1.2f&&shown>1?1:0)-brake)*Math.min(1,dt*7);if(brake<.01f)brake=0;
    float d=(driving||demo)&&!plain?1:0;drive+=Math.signum(d-drive)*Math.min(Math.abs(d-drive),dt/.7f);
    lights+=Math.min(1-lights,dt/1.1f);up+=Math.min(1-up,dt/.7f);phase+=shown/3.6f*dt;if(phase>1200)phase-=1200;
    if(sweep.length<2)sweepT=-1;if(sweepT>=0){sweepT+=dt/2.6f;if(sweepT>1)sweepT=-1;}
    if(bye>=0&&bye<9)bye+=dt;
    // The film fades up once the lamps are on, and gives way to the stills when the car stands still in the driving view.
    if(byeFilm&&!reel&&bye>1.2f)byeFilm=false;if(byeFilm&&bye>=0)up=Math.max(0,1-bye/.3f);float want=byeFilm?1:reel&&bye<0&&lights>=1?(seg==Cut.DRIVE?sm(.5f,6,shown):1):0;
    if(!reel)live=0;else if(film)live=1;else live+=Math.signum(want-live)*Math.min(Math.abs(want-live),dt/.45f);
    if(snapK>0)snapAge+=dt;if(snapK>0&&(seg==snapTo||!reel||snapAge>1.5f))snapK=Math.max(0,snapK-dt/.35f);if(snapK<=0)snap=null;
    float tg=!mid?1:bye>=0?1-sm(0,.75f,bye):1+((fix||demo?Math.min(1,shown/FULL):0)-1)*sm(0,1,drive);if(Math.abs(tg-gauge)<.0015f||!mid||bye>=0)gauge=tg;else gauge+=(tg-gauge)*(1-(float)Math.exp(-dt/.11f));
    boolean calm=live==1&&!film&&snapK<=0&&bye<0&&drive==d&&up>=1;long m=calm?1000000L+(drive>0?Math.round(shown*2)*1000L+Math.round(brake*100)+(fix?200:0)+(demo?400:0):0):-1;dirty=m<0||m!=mark;mark=m;
    return demo||gauge!=tg||(!calmly&&(shown>0||target>0||brake>0))||drive!=d||lights<1||up<1||sweepT>=0||(bye>=0&&bye<3.6f)||(reel&&live!=want)||snapK>0;}
  /** How fast the film of the road should run: with the car, but never frantic. */
  public float rate(){return shown<1.5f?0:Math.max(.5f,Math.min(1.35f,shown/55));}
  /** Dissolves from picture s into clip to. */
  public void dissolve(Object s,int to){snapW=wide;snap=s;snapTo=to;snapK=s==null?0:1;snapAge=0;}
  public void demoStart(){demo=true;t=0;}
  float demo(){float s=t%24;return s<1?0:s<8?(s-1)/7*72:s<13?72:s<16?72-(s-13)/3*30:s<19?42+(s-16)/3*16:s<23?58*(1-(s-19)/4):0;}
  public void arrive(){byeFilm=false;lights=0;up=0;sweepT=0;bye=-1;}
  static float sm(float a,float b,float x){float k=Math.max(0,Math.min(1,(x-a)/(b-a)));return k*k*(3-2*k);}

  public void render(G g,Theme th){
    if(film){if(!reel)g.rect(0,0,1280,900,0,0xff000000);return;}
    if(byeFilm&&!reel){g.rect(0,0,1280,900,0,0xff000000);return;}
    if(mid){middle(g,th);return;}
    if(plain&&bye<0&&wall!=null)g.image(wall,0,0,1280,720,0,1);
    if(plain){if(bye>=0){g.rect(0,0,1280,900,0,0xff000000);g.text("Drive safe. See you again.",640,350,38,0,a(th.ink,sm(.35f,.7f,bye)*(1-sm(1.9f,2.4f,bye))),1);}return;}
    if(snap!=null&&snapK>0&&live>0){if(snapW)g.image(snap,0,0,1280,720,0,snapK);else g.image(snap,px(0),py(0),1280*Pilot.SC,720*Pilot.SC,0,snapK);}
    float s=1-live;if(s>0)g.rect(0,0,1280,900,0,a(0xff000000,s));
    float body=bye<0||byeFilm?1:1-sm(.25f,.95f,bye),lit=bye<0||byeFilm?1:1-sm(1.0f,1.75f,bye);
    float q=front?0:sm(0,1,drive),p=1-q;                       // front: the map shows the drive, so only the parked car is needed here
    if(s>.003f){if(p>.003f)parked(g,p*body*s,p*lit*s);if(q>.003f)road(g,q*body*s,q*lit*s);}
    if(brake>0&&q>0)add(g,rBrake,q*lit*brake*(seg==Cut.DRIVE?1:s));
    if(bye>=0&&!byeFilm){float m=sm(.35f,.7f,bye)*(1-sm(1.35f,1.8f,bye));if(m>0)g.text("Drive safe. See you again.",640,128,34,0,a(th.ink,m),1);}
  }
  // ---- the look in between ----
  static final String LINE="M0 528H700Q738 528 748 494L838 134Q848 100 884 100H1280";
  /** Draws the whole line, once, into its own picture. */
  static void line(G g,int c){float[] w={46,28,14.5f,5.5f},o={.05f,.09f,.2f,.9f};for(int i=0;i<4;i++)g.path(LINE,0,0,1,1,a(c,o[i]),w[i]);g.path(LINE,0,0,1,1,0xd9ffffff,1.8f);}
  /** How high the line runs at a place across the screen. */
  static float lineY(float x){if(x<=700)return 528;if(x>=884)return 100;if(x>=748&&x<=838)return 494-(x-748)*4;boolean low=x<748;float a=low?700:838,b=low?738:848,c=low?748:884,p=low?528:134,q=low?528:100,r=low?494:100,s=0,e=1;for(int i=0;i<14;i++){float t=(s+e)/2;if((1-t)*(1-t)*a+2*t*(1-t)*b+t*t*c<x)s=t;else e=t;}return (1-s)*(1-s)*p+2*s*(1-s)*q+s*s*r;}
  private static void put(G g,Pic p,float s,float dx,float dy,float k,boolean light){if(p==null||k<=.003f)return;if(light)g.add(p.img,p.x*s+dx,p.y*s+dy,p.w*s,p.h*s,0xffffffff,k);else g.image(p.img,p.x*s+dx,p.y*s+dy,p.w*s,p.h*s,0,k);}
  private void middle(G g,Theme th){
    // One picture always covers the other while they change over, so the line never shines through the car.
    float q=sm(0,.6f,drive),p=1-sm(.5f,1,drive),u=sm(0,1,up),in=sm(0,.5f,up),body=bye<0?1:1-sm(.45f,1.1f,bye),lamps=bye<0?1:1-sm(1.0f,1.75f,bye),e=gauge*u;
    if(wall!=null)g.image(wall,0,0,1280,720,0,sm(0,.6f,up)*(bye<0?1:1-sm(.45f,1.2f,bye)));
    if(e<.999f)g.strip(lit,0,LY,1280,LH,0,1,.20f*u*(bye<0?1:1-sm(.2f,.9f,bye)));g.strip(lit,0,LY,1280,LH,0,e,1);
    if(e>.002f&&e<.995f){float x=e*1280,y=lineY(x),d=Math.min(1,e*30);g.rect(x-24,y-24,48,48,24,a(th.acc,.16f*d));g.rect(x-14,y-14,28,28,14,a(th.acc,.38f*d));g.rect(x-7,y-7,14,14,7,a(0xffffffff,d));}
    put(g,mFront,.84f,62,61,p*body*in,false);put(g,lamp,.84f,62,61,p*lamps*in*sm(.25f,1,lights),true);
    put(g,mRear,.82f,84,87,q*body*in,false);put(g,rLamp,.82f,84,87,q*lamps*in,true);put(g,rBrake,.82f,84,87,q*brake,true);
    if(bye>=0)g.text("Drive safe. See you again.",590,300,38,0,a(th.ink,sm(.9f,1.3f,bye)*(1-sm(1.9f,2.4f,bye))),1);
  }
  /** The whole car, film or stills, sits a little smaller and further left than it was filmed, to leave room for the album cover. */
  static float px(float x){return x*Pilot.SC+640*(1-Pilot.SC)+Pilot.TX;}static float py(float y){return y*Pilot.SC+360*(1-Pilot.SC)+Pilot.TY;}
  private static void add(G g,Pic p,float k){if(p!=null&&k>.003f)g.add(p.img,px(p.x),py(p.y),p.w*Pilot.SC,p.h*Pilot.SC,0xffffffff,k);}
  private static void slide(G g,Pic[] l,int i,float m,float k,boolean loop){int n=l.length;if(n<2)return;add(g,l[i%n],k*(1-m));if(loop||i+1<n)add(g,l[(i+1)%n],k*m);}
  void parked(G g,float k,float lit){
    add(g,key,k*(.35f+.65f*lights));add(g,lamp,lit*sm(.25f,1,lights));
    if(sweepT>=0){float f=sweepT*(sweep.length-1);int i=(int)f;slide(g,sweep,i,f-i,sm(0,.12f,sweepT)*(1-sm(.85f,1,sweepT))*k*.8f,false);}
  }
  void road(G g,float k,float lit){
    float r=rGo==null||easy?0:Math.min(1,shown/9);add(g,rKey,k*(1-r));add(g,rGo,k*r);
    if(shown>0&&!easy){float f=phase%30/30*pass.length;int i=(int)f;slide(g,pass,i,f-i,k*Math.min(1,shown/12),true);}
    add(g,rLamp,lit);
  }
  static final float CX=196,CY=268,R=142,A0=145,A1=395,TOP=160;
  static float[] arc(float r,float a,float b){int n=Math.max(2,(int)Math.ceil(Math.abs(b-a)/4)+1);float[] p=new float[n*2];for(int i=0;i<n;i++){double q=Math.toRadians(a+(b-a)*i/(n-1));p[i*2]=CX+(float)Math.cos(q)*r;p[i*2+1]=CY+(float)Math.sin(q)*r;}return p;}
  private static float angle(float v){return A0+(A1-A0)*Math.max(0,Math.min(1,v/TOP));}
  /** The part of the speed dial that never moves. */
  void face(G g,Theme th,float k){
    float[] p=arc(R,A0,A1);g.poly(p,p.length/2,a(th.ink,.15f*k),7);
    for(int v=0;v<=160;v+=10){double q=Math.toRadians(angle(v));boolean big=v%40==0;float c=(float)Math.cos(q),s=(float)Math.sin(q),o=R-13,i=o-(big?14:7);g.poly(new float[]{CX+c*i,CY+s*i,CX+c*o,CY+s*o},2,a(th.ink,(big?.75f:.32f)*k),big?2.5f:1.5f);if(big)g.text(""+v,CX+c*(R-42),CY+s*(R-42)+6,17,0,a(th.dim,k),1);}
    g.text("km/h",CX,CY+66,24,0,a(th.dim,k),1);}
  /** The part that moves: drawn on its own so the rest of the screen can stay as it is. */
  public void dial(G g,Theme th){
    if(film||bye>=0||plain)return;
    if(mid){float k=sm(.5f,1,drive)*up;if(k<=.003f)return;String n=fix||demo?""+Math.round(shown):"--";float z=n.length()>2?142:176;g.text(n,46,302,z,0,a(th.ink,k),0);g.text(demo?"km/h  demo":fix?"km/h":"Finding GPS",56,350,30,0,a(wall!=null?0xffbccad0:th.dim,k),0);return;}
    float k=sm(.5f,1,drive)*up;if(k<=.003f)return;g.rect(CX-R-24,CY-R-24,R*2+48,R*2+48,R+24,a(0xff05070a,.50f*k));String n=fix||demo?""+Math.round(shown):"--";g.text(n,CX,CY+34,n.length()>2?104:124,0,a(th.ink,k),1);
    float v=angle(shown);if(shown>.5f){int c=shown>100?th.warn:th.acc;float[] p=arc(R,A0,v);g.poly(p,p.length/2,a(c,.22f*k),17);g.poly(p,p.length/2,a(c,k),7);p=arc(R,Math.max(A0,v-16),v);g.poly(p,p.length/2,a(0xffffffff,.55f*k),7);}
    float[] t=arc(R,v,v+.01f);g.rect(t[0]-8,t[1]-8,16,16,8,a(0xffffffff,k));
    if(demo){g.rect(CX-46,CY+88,92,34,17,a(th.warn,k));g.text("Demo",CX,CY+112,22,1,a(0xff000000,k),1);}
    else if(!fix)g.text("Finding GPS",CX,CY+110,22,0,a(th.dim,k),1);
  }
}
