package com.rehan.cityhome;
import java.util.*;
/**
 * Turns one GPS fix a second into smooth driving: carries the car on between fixes, keeps it on the road it is most likely on,
 * and knows that road's name. Also remembers the way you came. No Android classes.
 */
final class Guide {
  double x,y;float dir,cam,kmh;String road="";boolean placed,known;/* placed: by a live fix; known: at least where the car was last seen */
  private double gx,gy,hx,hy;private float gd,v;private long roadAt=-99999,now,fixAt;private Vt.Road last;private boolean snapped;
  /** The way you came: world places, oldest first. */
  double[] way=new double[2048];int ways;boolean wayNew;static final int WAYS=1000;
  private Collection<Vt> map=new ArrayList<Vt>();
  void map(Collection<Vt> t){map=t;}
  private static float turn(float a,float b){return ((b-a)%360+540)%360-180;}
  static double metre(double y){return 1/Vt.world(Vt.lat(y));}

  /** A place is known, but not yet from a live fix: show it without driving there. */
  void rest(double lat,double lon,float bearing){if(placed)return;x=gx=Vt.wx(lon);y=gy=Vt.wy(lat);dir=cam=gd=bearing;known=true;}
  /** ahead: how old the fix is, in seconds. */
  void fix(double lat,double lon,float bearing,boolean turned,float speed,float acc,float ahead){
    double px=Vt.wx(lon),py=Vt.wy(lat),m=metre(py);kmh=speed;fixAt=now;float to=turned?bearing:gd;snapped=false;
    if(speed>=4&&turned){Best b=near(px,py,to,Math.min(26,12+acc*.6f),false);if(b!=null){px=b.x;py=b.y;to=b.dir;last=b.r;snapped=true;}else last=null;}
    if(speed>=4||road.length()==0){Best n=near(px,py,to,24,true);if(n!=null){road=n.r.name.length()>0?n.r.name:n.r.ref;roadAt=now;}else if(now-roadAt>6000)road="";}
    double a=Math.toRadians(to),d=speed/3.6*Math.max(0,Math.min(1.2f,ahead))*m;px+=Math.sin(a)*d;py-=Math.cos(a)*d;
    if(!placed||Math.hypot(px-x,py-y)>180*m){x=px;y=py;if(!placed||speed>=4)dir=cam=to;placed=known=true;}
    gx=px;gy=py;gd=to;}
  /** Puts the car somewhere at a standstill, until the next fix. */
  void move(double px,double py,float d){x=gx=px;y=gy=py;dir=cam=gd=d;kmh=0;v=0;placed=false;road="";last=null;}
  void step(float dt){
    now+=Math.round(dt*1000);if(now-fixAt>6000)kmh=0;     // no signal, as in a tunnel: don't guess for longer than this
    v+=(kmh/3.6f-v)*(1-(float)Math.exp(-dt/.6));if(v<.15f&&kmh<1)v=0;double m=metre(y);
    if(v>0){double a=Math.toRadians(gd);gx+=Math.sin(a)*v*m*dt;gy-=Math.cos(a)*v*m*dt;a=Math.toRadians(dir);x+=Math.sin(a)*v*m*dt;y-=Math.cos(a)*v*m*dt;}
    double k=1-Math.exp(-dt/.7);x+=(gx-x)*k;y+=(gy-y)*k;
    dir+=turn(dir,gd)*(1-(float)Math.exp(-dt/.38f));cam+=turn(cam,dir)*(1-(float)Math.exp(-dt/.95f));dir=(dir%360+360)%360;cam=(cam%360+360)%360;
    if(placed&&v>1&&Math.hypot(x-hx,y-hy)>6*m){hx=x;hy=y;if(ways>=WAYS){System.arraycopy(way,200,way,0,(ways-100)*2);ways-=100;}way[ways*2]=x;way[ways*2+1]=y;ways++;wayNew=true;}}
  boolean still(){return v==0&&Math.abs(turn(dir,gd))<.2f&&Math.abs(turn(cam,dir))<.2f;}
  void forget(){ways=0;wayNew=true;}

  static final class Best{Vt.Road r;Vt t;double x,y;float dir;double cost;int seg;float at;boolean back;}
  /** The road at a place, if one runs the right way within so many metres. names: look among named roads instead of drawn ones. */
  Best near(double px,double py,float heading,float within,boolean names){
    int n=1<<Vt.Z;Best o=null;double unit=Vt.world(Vt.lat(py))/n/Vt.EXT,r=within/unit;
    for(Vt t:map){double u=(px*n-t.x)*Vt.EXT,w=(py*n-t.y)*Vt.EXT;if(u<-r-64||w<-r-64||u>Vt.EXT+r+64||w>Vt.EXT+r+64)continue;
      for(Vt.Road q:names?t.named:t.lines){short[] p=q.p;for(int i=2;i<p.length;i+=2){double x0=p[i-2],y0=p[i-1],dx=p[i]-x0,dy=p[i+1]-y0;if((x0<u-r&&p[i]<u-r)||(x0>u+r&&p[i]>u+r)||(y0<w-r&&p[i+1]<w-r)||(y0>w+r&&p[i+1]>w+r))continue;double l=dx*dx+dy*dy;if(l==0)continue;double f=Math.max(0,Math.min(1,((u-x0)*dx+(w-y0)*dy)/l)),d=Math.hypot(x0+dx*f-u,y0+dy*f-w)*unit;if(d>within)continue;
          float a=(float)Math.toDegrees(Math.atan2(dx,-dy)),e=turn(heading,a);boolean back=false;if(Math.abs(e)>90&&!(q.oneway&&!names)){a+=180;e=turn(heading,a);back=true;}if(Math.abs(e)>38)continue;
          double c=d+Math.abs(e)*.22-q.kind*.35-(q==last?4:0);if(o==null||c<o.cost){if(o==null)o=new Best();o.cost=c;o.r=q;o.t=t;o.x=(t.x+(x0+dx*f)/Vt.EXT)/n;o.y=(t.y+(y0+dy*f)/Vt.EXT)/n;o.dir=(a%360+360)%360;o.seg=i;o.at=(float)f;o.back=back;}}}}
    return o;}

  /** A pretend drive along real roads, for trying the driving view while parked. Give it a place and it follows the streets from there. */
  static final class Tour{
    double x,y;float dir;private final Guide g;private Best on;boolean lost;
    Tour(Guide g,double x,double y,float dir){this.g=g;this.x=x;this.y=y;this.dir=dir;for(int r=30;r<=240&&on==null;r*=2)for(int i=0;i<8;i++){Best b=g.near(x,y,dir+i*45,r,false);if(b!=null&&!b.r.under&&b.r.kind>=Vt.MINOR&&(on==null||b.cost+i<on.cost))on=b;}if(on==null)lost=true;else{this.x=on.x;this.y=on.y;this.dir=on.dir;}}
    void go(double metres){int n=1<<Vt.Z,guard=0;while(metres>0&&!lost&&guard++<400){short[] p=on.r.p;int i=on.seg;double ex=(on.t.x+p[on.back?i-2:i]/(double)Vt.EXT)/n,ey=(on.t.y+p[on.back?i-1:i+1]/(double)Vt.EXT)/n,w=Vt.world(Vt.lat(y)),l=Math.hypot(ex-x,ey-y)*w;
        if(l>.01)dir=((float)Math.toDegrees(Math.atan2(ex-x,-(ey-y)))+360)%360;if(l>metres){double f=metres/l;x+=(ex-x)*f;y+=(ey-y)*f;return;}metres-=l;x=ex;y=ey;
        boolean edge=p[on.back?i-2:i]<0||p[on.back?i-2:i]>Vt.EXT||p[on.back?i-1:i+1]<0||p[on.back?i-1:i+1]>Vt.EXT;
        if(on.back?i>2:i<p.length-2){on.seg+=on.back?-2:2;if(!edge)continue;}
        next(edge);}}
    /** At the end of a line: carry on along the road that bends least, main roads first. */
    private void next(boolean edge){int n=1<<Vt.Z;Best o=null;for(Vt t:g.map){if(edge&&t==on.t)continue;double u=(x*n-t.x)*Vt.EXT,v=(y*n-t.y)*Vt.EXT;if(u<-70||v<-70||u>Vt.EXT+70||v>Vt.EXT+70)continue;for(Vt.Road q:t.lines){if(q.under||q.kind<Vt.MINOR||(q==on.r&&!edge))continue;short[] p=q.p;for(int i=2;i<p.length;i+=2){double x0=p[i-2],y0=p[i-1],dx=p[i]-x0,dy=p[i+1]-y0,l=dx*dx+dy*dy;if(l==0)continue;double f=Math.max(0,Math.min(1,((u-x0)*dx+(v-y0)*dy)/l));if(Math.hypot(x0+dx*f-u,y0+dy*f-v)>4)continue;
            for(int b=0;b<2;b++){if(b==1&&q.oneway)continue;if((b==0&&f>.98)||(b==1&&f<.02))continue;float a=(float)Math.toDegrees(Math.atan2(dx,-dy))+b*180,e=Math.abs(turn(dir,a));if(e>125)continue;double c=e-(q.kind-Vt.MINOR)*9;if(o==null||c<o.cost){if(o==null)o=new Best();o.cost=c;o.r=q;o.t=t;o.seg=i;o.back=b==1;}}}}}
      if(o==null){if(edge&&(on.back?on.seg>=2:on.seg<=on.r.p.length-2))return;lost=true;}else on=o;}
  }
}
