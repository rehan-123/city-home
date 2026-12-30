package com.rehan.cityhome;
/** Flies the camera: circling slowly over the parked car, or following it down the road. No Android classes, so previews move exactly like the stereo. */
final class Pilot {
  final World w;final Guide g=new Guide();int mode=1,zoom=0,sky=0,acc=0xff86b2f2;boolean day,brake,cutOut,card;float cutAt;
  private float d=0,plan=0,turn=0,spin=1,parked=0,pitch=48,dist=900,ax=-.10f,ay=-.12f,dy=0,br=0,cut=0,far=1;private boolean first=true;private Guide.Tour tour;private int skyNow=0xff223650;
  /** How the parked car's film sits on the home screen: made a little smaller and moved left, to leave room for the album cover. */
  static final float SC=.90f,TX=-62,TY=4;
  Pilot(World w){this.w=w;g.map(w.tiles.values());}
  private static float ease(float dt,float t){return 1-(float)Math.exp(-dt/t);}
  private static float to(float a,float b,float s){return a<b?Math.min(b,a+s):Math.max(b,a-s);}
  private static float sm(float k){return k*k*(3-2*k);}
  private static float ang(float a,float b,float k){return a+(((b-a)%360+540)%360-180)*k;}
  private static int mix(int a,int b,float k){int o=0xff;for(int s=16;s>=0;s-=8)o=o<<8|Math.round(((a>>s)&255)*(1-k)+((b>>s)&255)*k);return o;}
  /** The pretend drive follows real streets; it hands over to GPS again when it ends. */
  void tour(boolean on,float kmh){if(!on){if(tour!=null){tour=null;g.move(hx,hy,hd);g.forget();}return;}if(tour==null){hx=g.x;hy=g.y;hd=g.dir;}if(tour==null||tour.lost){if(!g.known)return;double x=tour==null?g.x:tour.x,y=tour==null?g.y:tour.y;float a=tour==null?g.dir:tour.dir+180;tour=new Guide.Tour(g,x,y,a);if(tour.lost)return;}pace=kmh;}
  private float pace,since,wasCut,hd;private double hx,hy;
  /** Returns false when nothing is moving any more. */
  boolean step(float dt){
    if(tour!=null){tour.go(pace/3.6*dt);since+=dt;if(since>=.5f){since=0;g.fix(Vt.lat(tour.y),tour.x*360-180,tour.dir,true,pace,4,0);}}
    g.step(dt);boolean drive=mode==2;parked=drive?0:parked+dt;
    d=first?(drive?1:0):to(d,drive?1:0,dt/1.9f);plan=first?(mode==3?1:0):to(plan,mode==3?1:0,dt/.8f);first=false;float k=sm(d),q=sm(plan);
    // Circles while parked, then settles after a minute and a half so the stereo can rest.
    spin=to(spin,parked<90?1:0,dt/4);turn=(turn+spin*1.5f*dt*(1-k))%360;
    far+=((zoom==1?2.1f:zoom==2?.62f:1)-far)*ease(dt,.5f);float dd=(185+Math.min(115,g.kmh)*2.5f)*far,dp=zoom==1?52:62;
    float e=ease(dt,1.1f);dist+=(dd-dist)*(drive?e:0);if(!drive&&d==0)dist=dd;pitch+=(dp-pitch)*e;
    World.Cam c=w.cam;c.wx=g.x;c.wy=g.y;c.dist=(620*(1-k)+dist*k)*(1-q)+900*q;c.pitch=(56*(1-k)+pitch*k)*(1-q)+46*q;c.bearing=ang(ang(g.dir+140+turn,g.cam,k),g.cam,q);w.small=1-.30f*q;
    // The spot on the screen the camera looks at: under the parked film, then under the driven car, or the middle of the Maps screen.
    float px=(558*(1-k)+606*k)*(1-q)+800*q,py=(410*(1-k)+470*k)*(1-q)+330*q;c.ax=px/640-1;c.ay=1-py/360;
    w.carX=g.x;w.carY=g.y;w.carDir=g.dir;br+=((brake?1:0)-br)*ease(dt,.12f);cut=to(cut,cutOut?1:0,dt/.55f);
    World.Look l=w.look;l.car=Math.max(sm(Math.max(0,Math.min(1,(d-.35f)/.5f))),q);l.beam=Math.min(1,g.kmh/12);l.brake=br;l.cut=cut*(1-k)*(1-q);l.acc=acc;l.day+=((day?1:0)-l.day)*ease(dt,2);skyNow=mix(skyNow,sky==0?0xff223650:mix(0xff223650,sky,.62f),ease(dt,.8f));l.sky=skyNow;
    l.left=.80f*(1-q)+.93f*q;l.right=.84f*(1-q);l.bottom=.80f;l.top=.35f;l.bright=1+.20f*k;l.labels=1;l.grid+=((w.drawn==0?.6f:0)-l.grid)*ease(dt,.6f);
    w.cutAt=cutAt;w.cutX=box[0]*SC+640*(1-SC)+TX;w.cutY=box[1]*SC+360*(1-SC)+TY;w.cutW=box[2]*SC;w.cutH=box[3]*SC;
    w.avoid=q>.5f?new float[]{0,0,640,720,200,580,880,140,1090,545,190,175}:k>.5f?new float[]{0,0,366,560,836,0,444,600,196,580,888,140,0,545,192,175,1088,545,192,175,430,512,352,64,card?370:0,0,card?480:0,card?132:0}:new float[]{0,0,350,530,286,170,560,360,836,0,444,600,196,580,888,140,0,530,192,190,1088,545,192,175};
    boolean slid=cutOut&&!drive&&Math.abs(cutAt-wasCut)>.05f;if(slid)wasCut=cutAt;
    if(g.wayNew){g.wayNew=false;w.trail(g.way,g.ways);}
    return tour!=null||g.kmh>0||!g.still()||d!=(drive?1:0)||plan!=(mode==3?1:0)||spin>0&&mode!=3||cut!=(cutOut?1:0)||slid||br>.01f&&br<.99f||w.busy;}
  /** Where the cut-out of the parked car lies on the full-size film: x, y, w, h. */
  static final float[] box={264,140,768,480};
}
