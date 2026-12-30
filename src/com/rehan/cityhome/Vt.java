package com.rehan.cityhome;
import java.io.*;
import java.util.*;
/**
 * One square of the map (about 2 km across), read from a vector tile and turned into shapes the graphics chip can draw:
 * ground, roads, buildings. Also keeps the road lines and names, for finding the street the car is on. No Android classes.
 */
final class Vt {
  static final int Z=14,EXT=4096;
  /** Kinds of ground, in the order of the colour list. */
  static final int LAND=0,WOOD=1,GRASS=2,PARK=3,WATER=4,PAVED=5;
  /** Kinds of line, in the order of the colour and width lists. */
  static final int STREAM=0,PATH=1,RAIL=2,SERVICE=3,MINOR=4,TERTIARY=5,SECONDARY=6,PRIMARY=7,TRUNK=8,MOTORWAY=9,KINDS=10;
  static final class Buf{byte[] a;int n;Buf(int c){a=new byte[c];}void b(int v){if(n==a.length)a=Arrays.copyOf(a,n*2);a[n++]=(byte)v;}void s(int v){b(v);b(v>>8);}}
  /** A block of corners and the order to join them in. */
  static final class Mesh{final Buf v=new Buf(4096),i=new Buf(4096),e;int count,edges,verts;float x0=1e9f,y0=1e9f,x1=-1e9f,y1=-1e9f,top;final int stride;
    int vb,ib,eb;Mesh(int stride,boolean edge){this.stride=stride;e=edge?new Buf(2048):null;}
    void see(float x,float y){if(x<x0)x0=x;if(x>x1)x1=x;if(y<y0)y0=y;if(y>y1)y1=y;}void tri(int a,int b,int c){i.s(a);i.s(b);i.s(c);count+=3;}void edge(int a,int b){e.s(a);e.s(b);edges+=2;}}
  static final class Name{String s;int kind;float x,y;float ang;int rank;}
  static final class Road{int kind;boolean oneway,under;String name="",ref="";short[] p;}
  final int x,y;final List<Mesh> ground=new ArrayList<Mesh>(),roads=new ArrayList<Mesh>(),blocks=new ArrayList<Mesh>();final List<Name> names=new ArrayList<Name>();final List<Road> lines=new ArrayList<Road>(),named=new ArrayList<Road>();
  /** Set by the renderer. */
  boolean ready,dead;int up;float shown=0;long used;
  Vt(int x,int y){this.x=x;this.y=y;}

  // ---- protobuf ----
  private byte[] d;private int at;
  private int vi(){int r=0,s=0;while(true){byte b=d[at++];if(s<32)r|=(b&127)<<s;if(b>=0)return r;s+=7;}}
  private void skip(int w){if(w==0)while(d[at++]<0);else if(w==1)at+=8;else if(w==2){int l=vi();at+=l;}else if(w==5)at+=4;else throw new IllegalStateException("bad tile");}
  private String str(){int l=vi();String s;try{s=new String(d,at,l,"UTF-8");}catch(UnsupportedEncodingException e){s="";}at+=l;return s;}
  private Object val(int end){Object o=null;while(at<end){int t=vi(),f=t>>3;if(f==1)o=str();else if(f==2){o=(double)Float.intBitsToFloat(i32());}else if(f==3){long l=i32()&0xffffffffL;l|=(long)i32()<<32;o=Double.longBitsToDouble(l);}else if(f==4||f==5)o=(double)vi();else if(f==6){int v=vi();o=(double)((v>>>1)^-(v&1));}else if(f==7)o=vi()!=0;else skip(t&7);}at=end;return o;}
  private int i32(){int v=(d[at]&255)|(d[at+1]&255)<<8|(d[at+2]&255)<<16|(d[at+3]&255)<<24;at+=4;return v;}

  private List<String> keys=new ArrayList<String>();private List<Object> vals=new ArrayList<Object>();private int[] tag=new int[64];private int tags;
  private Object get(String k){for(int i=0;i+1<tags;i+=2)if(keys.get(tag[i]).equals(k))return vals.get(tag[i+1]);return null;}
  private String text(String k){Object o=get(k);return o instanceof String?(String)o:"";}
  private double num(String k,double z){Object o=get(k);return o instanceof Double?(Double)o:z;}
  private String name(){String s=text("name:en");if(s.length()==0)s=text("name_en");if(s.length()==0)s=text("name:latin");if(s.length()==0)s=text("name");return s;}

  static Vt read(int x,int y,byte[] raw){
    if(raw.length>2&&(raw[0]&255)==0x1f&&(raw[1]&255)==0x8b)try{InputStream in=new java.util.zip.GZIPInputStream(new ByteArrayInputStream(raw));ByteArrayOutputStream o=new ByteArrayOutputStream(raw.length*3);byte[] b=new byte[16384];int n;while((n=in.read(b))>0)o.write(b,0,n);raw=o.toByteArray();}catch(IOException e){throw new IllegalStateException("bad tile");}
    Vt t=new Vt(x,y);t.d=raw;t.parse();t.finish();t.d=null;t.keys=null;t.vals=null;return t;}

  /** The layers are read in painting order, whatever order the file has them in. */
  private static final String[] ORDER={"landcover","landuse","park","water","aeroway","waterway","transportation","building","transportation_name","place","poi"};
  private void parse(){
    int[] from=new int[ORDER.length],to=new int[ORDER.length];
    while(at<d.length){int t=vi();if(t>>3!=3){skip(t&7);continue;}int l=vi(),s=at,e=at+l;String n="";while(at<e){int q=vi();if(q>>3==1){n=str();break;}skip(q&7);}for(int i=0;i<ORDER.length;i++)if(ORDER[i].equals(n)){from[i]=s;to[i]=e;}at=e;}
    for(int i=0;i<ORDER.length;i++)if(to[i]>0)layer(i,from[i],to[i]);}
  private float k=1;
  private void layer(int id,int s,int e){
    keys.clear();vals.clear();int ext=EXT;List<int[]> f=new ArrayList<int[]>();at=s;
    while(at<e){int t=vi();switch(t>>3){case 2:{int l=vi();f.add(new int[]{at,at+l});at+=l;break;}case 3:keys.add(str());break;case 4:{int l=vi();vals.add(val(at+l));break;}case 5:ext=vi();break;default:skip(t&7);}}
    k=EXT/(float)ext;
    for(int[] q:f){at=q[0];tags=0;int type=0,g0=0,g1=0;while(at<q[1]){int t=vi();switch(t>>3){case 2:{int l=vi(),z=at+l;while(at<z){if(tags==tag.length)tag=Arrays.copyOf(tag,tags*2);tag[tags++]=vi();}break;}case 3:type=vi();break;case 4:{int l=vi();g0=at;g1=at+l;at=g1;break;}default:skip(t&7);}}
      if(g1>g0)feature(id,type,g0,g1);}}

  // ---- geometry: a flat list of points, and where each ring or line stops ----
  private float[] p=new float[4096];private int np;private int[] end=new int[64];private int ne;
  private void geo(int g0,int g1){at=g0;np=0;ne=0;int cx=0,cy=0;
    while(at<g1){int c=vi(),op=c&7,n=c>>>3;if(op==7)continue;if(op==1&&np>0&&(ne==0||end[ne-1]!=np))stop();
      for(int i=0;i<n;i++){int a=vi(),b=vi();cx+=(a>>>1)^-(a&1);cy+=(b>>>1)^-(b&1);if(op==1&&i>0)stop();if(np*2+2>p.length)p=Arrays.copyOf(p,p.length*2);p[np*2]=cx*k;p[np*2+1]=cy*k;np++;}}
    if(np>0&&(ne==0||end[ne-1]!=np))stop();}
  private void stop(){if(ne==end.length)end=Arrays.copyOf(end,ne*2);end[ne++]=np;}
  private double ringArea(int s,int e){double a=0;for(int i=s,j=e-1;i<e;j=i++)a+=(p[j*2]*(double)p[i*2+1]-p[i*2]*(double)p[j*2+1]);return a/2;}

  private void feature(int id,int type,int g0,int g1){
    switch(id){
      case 0:{String c=text("class");int q=c.equals("wood")?WOOD:c.equals("grass")||c.equals("farmland")||c.equals("wetland")?GRASS:-1;if(q>=0&&type==3){geo(g0,g1);area(q);}break;}
      case 1:{String c=text("class");int q=c.equals("cemetery")||c.equals("pitch")||c.equals("stadium")||c.equals("playground")?GRASS:c.equals("industrial")||c.equals("commercial")||c.equals("retail")||c.equals("railway")?PAVED:-1;if(q>=0&&type==3){geo(g0,g1);area(q);}break;}
      case 2:if(type==3){geo(g0,g1);area(PARK);}break;
      case 3:if(type==3&&!"tunnel".equals(text("brunnel"))){geo(g0,g1);area(WATER);}break;
      case 4:if(type==3){geo(g0,g1);area(PAVED);}break;
      case 5:if(type==2&&!"tunnel".equals(text("brunnel"))){geo(g0,g1);line(STREAM,0,false);}break;
      case 6:road(type,g0,g1);break;
      case 7:if(type==3&&!Boolean.TRUE.equals(get("hide_3d"))){double h=num("render_height",5);geo(g0,g1);block(h<=0?5:h,num("render_min_height",0));}break;
      case 8:if(type==2){Road r=new Road();r.name=name();r.ref=text("ref");r.kind=kind(text("class"),"");if(r.name.length()+r.ref.length()==0||r.kind<SERVICE)break;geo(g0,g1);int s=0;for(int i=0;i<ne;i++){Road q=new Road();q.name=r.name;q.ref=r.ref;q.kind=r.kind;q.p=pts(s,end[i]);named.add(q);s=end[i];}}break;
      case 9:if(type==1){String c=text("class");if(c.equals("suburb")||c.equals("quarter")||c.equals("neighbourhood")||c.equals("village")||c.equals("town")){geo(g0,g1);label(name(),1,p[0],p[1],0,c.equals("suburb")||c.equals("town")?0:c.equals("neighbourhood")?2:1);}}break;
      case 10:if(type==1){String c=text("class"),u=text("subclass");int q=c.equals("fuel")?2:c.equals("railway")&&(u.equals("station")||u.equals("subway"))?3:c.equals("hospital")&&u.equals("hospital")?4:0;if(q>0){geo(g0,g1);label(name(),q,p[0],p[1],0,q==2?0:q==3?1:3);}}break;}}
  private short[] pts(int s,int e){short[] o=new short[(e-s)*2];for(int i=0;i<o.length;i++)o[i]=(short)Math.round(p[s*2+i]);return o;}
  private void label(String s,int kind,float x,float y,float ang,int rank){if(x<0||y<0||x>=EXT||y>=EXT||(s.length()==0&&kind!=2))return;Name n=new Name();n.s=s;n.kind=kind;n.x=x;n.y=y;n.ang=ang;n.rank=rank;names.add(n);}

  // ---- ground ----
  private final Ear ear=new Ear();private Mesh gm;
  private static Mesh room(Mesh m,List<Mesh> l,int need,int stride,boolean edge){if(m==null||m.verts+need>65000){m=new Mesh(stride,edge);l.add(m);}return m;}
  private float[] poly=new float[2048];private int[] pe=new int[64];
  private interface Shape{void cut(int points,int rings);}
  /** Splits a multipolygon into outlines with their holes. */
  private void each(Shape q){int s=0,n=0,r=0;for(int i=0;i<ne;i++){int e=end[i];if(e-s>=3){double a=ringArea(s,e);if(a>0&&r>0){q.cut(n,r);n=0;r=0;}if(a>0||r>0){if(poly.length<(n+e-s)*2)poly=Arrays.copyOf(poly,(n+e-s)*3);System.arraycopy(p,s*2,poly,n*2,(e-s)*2);n+=e-s;if(r==pe.length)pe=Arrays.copyOf(pe,r*2);pe[r++]=n;}}s=e;}if(r>0)q.cut(n,r);}
  private void area(final int kind){each(new Shape(){public void cut(int n,int r){if(n>60000)return;ear.cut(poly,pe,r);if(ear.n==0)return;gm=room(gm,ground,n,8,false);int b=gm.verts;for(int i=0;i<n;i++){gm.v.s(Math.round(poly[i*2]));gm.v.s(Math.round(poly[i*2+1]));gm.v.b(kind);gm.v.b(0);gm.v.s(0);gm.see(poly[i*2],poly[i*2+1]);}gm.verts+=n;for(int i=0;i<ear.n;i+=3)gm.tri(b+ear.out[i],b+ear.out[i+1],b+ear.out[i+2]);}});}

  // ---- roads ----
  static int kind(String c,String u){if(c.startsWith("motorway"))return MOTORWAY;if(c.startsWith("trunk"))return TRUNK;if(c.startsWith("primary"))return PRIMARY;if(c.startsWith("secondary"))return SECONDARY;if(c.startsWith("tertiary"))return TERTIARY;if(c.startsWith("minor")||c.equals("street")||c.equals("street_limited")||c.equals("busway"))return MINOR;if(c.equals("service")||c.equals("raceway"))return SERVICE;if(c.equals("rail")||c.equals("transit"))return RAIL;if(c.equals("path")||c.equals("track")||c.equals("pedestrian"))return PATH;return -1;}
  private void road(int type,int g0,int g1){
    if(type!=2)return;String c=text("class"),b=text("brunnel");int kd=kind(c,"");if(kd<0)return;boolean tun=b.equals("tunnel");if(tun&&(kd==RAIL||kd==PATH))return;if(kd==RAIL&&text("service").length()>0)return;if(kd==SERVICE&&text("service").equals("parking_aisle"))return;boolean ramp=num("ramp",0)>0;
    geo(g0,g1);int s=0;if(kd>=SERVICE)for(int i=0;i<ne;i++){Road r=new Road();r.kind=kd;r.under=tun;r.oneway=num("oneway",0)!=0;r.p=pts(s,end[i]);lines.add(r);s=end[i];}
    if(tun)return;line(ramp?Math.max(MINOR,kd-2):kd,(int)num("layer",0),b.equals("bridge"));}
  private final List<Buf>[] idx=fresh();@SuppressWarnings("unchecked") private static List<Buf>[] fresh(){List<Buf>[] l=new List[KINDS*2];for(int i=0;i<l.length;i++)l[i]=new ArrayList<Buf>();return l;}
  private Mesh rm;
  /** Every point becomes two corners that the graphics chip pushes apart to the road's width. */
  private void line(int kd,int layer,boolean bridge){
    int s=0,slot=kd+(bridge?KINDS:0);for(int r=0;r<ne;r++){int e=end[r],n=e-s;if(n>=2&&n<30000){if(rm==null||rm.verts+n*2>65000){rm=new Mesh(8,false);roads.add(rm);}int mi=roads.size()-1;List<Buf> l=idx[slot];while(l.size()<=mi)l.add(null);Buf ib=l.get(mi);if(ib==null)l.set(mi,ib=new Buf(256));
        int base=rm.verts,made=0;float lx=0,ly=0;boolean have=false;
        for(int i=0;i<n;i++){float x=p[(s+i)*2],y=p[(s+i)*2+1];if(i>0&&i<n-1&&x==p[(s+i)*2-2]&&y==p[(s+i)*2-1])continue;
          float nx=0,ny=0;boolean out=false;for(int j=i+1;j<n;j++){float dx=p[(s+j)*2]-x,dy=p[(s+j)*2+1]-y,q=(float)Math.sqrt(dx*dx+dy*dy);if(q>0){nx=dx/q;ny=dy/q;out=true;break;}}
          float tx,ty,cap=0;if(!have&&!out)break;if(!have){tx=nx;ty=ny;cap=-1;}else if(!out){tx=lx;ty=ly;cap=1;}else{tx=lx+nx;ty=ly+ny;float q=(float)Math.sqrt(tx*tx+ty*ty);if(q<.2f){tx=nx;ty=ny;}else{tx/=q;ty/=q;}}
          float mt=1;if(have&&out){float c=tx*nx+ty*ny;mt=c<.55f?1.8f:1/c;}
          for(int q=-1;q<=1;q+=2){rm.v.s(Math.round(x));rm.v.s(Math.round(y));rm.v.b(Math.round((-ty*q*mt+tx*cap)*63));rm.v.b(Math.round((tx*q*mt+ty*cap)*63));rm.v.b(q*100);rm.v.b(kd);}
          rm.see(x,y);if(made>0){int o=base+made*2;ib.s(o-2);ib.s(o-1);ib.s(o);ib.s(o-1);ib.s(o+1);ib.s(o);}made++;if(out){lx=nx;ly=ny;have=true;}else break;}
        rm.verts+=made*2;}s=e;}}

  // ---- buildings ----
  private final Mesh[] cell=new Mesh[16];
  private static final int CLIP=EXT+60;
  private void block(final double h,final double lo){each(new Shape(){public void cut(int n,int r){
    float ar=0;for(int i=0,j=pe[0]-1;i<pe[0];j=i++)ar+=poly[j*2]*poly[i*2+1]-poly[i*2]*poly[j*2+1];if(Math.abs(ar)/2<60||n>4000)return;   // smaller than about 4 x 4 m
    int q=(int)Math.max(0,Math.min(3,poly[0]/1024))+4*(int)Math.max(0,Math.min(3,poly[1]/1024));cell[q]=room(cell[q],blocks,n*5,12,true);Mesh m=cell[q];
    int H=(int)Math.min(4000,Math.round(h*10)),L=(int)Math.min(H-1,Math.max(0,Math.round(lo*10))),seed=(int)(poly[0]*7+poly[1]*13)&127;m.top=Math.max(m.top,H/10f);
    int base=m.verts;for(int i=0;i<n;i++){int x=Math.round(poly[i*2]),y=Math.round(poly[i*2+1]);m.v.s(x);m.v.s(y);m.v.s(H);m.v.s(0);m.v.b(0);m.v.b(0);m.v.b(seed);m.v.b(1);m.see(x,y);}m.verts+=n;
    ear.cut(poly,pe,r);for(int i=0;i<ear.n;i+=3)m.tri(base+ear.out[i],base+ear.out[i+1],base+ear.out[i+2]);
    int s=0;float run=0;for(int g=0;g<r;g++){int e=pe[g];for(int i=s;i<e;i++){int j=i+1==e?s:i+1;float x0=poly[i*2],y0=poly[i*2+1],x1=poly[j*2],y1=poly[j*2+1];if((x0<=-60&&x1<=-60)||(y0<=-60&&y1<=-60)||(x0>=CLIP&&x1>=CLIP)||(y0>=CLIP&&y1>=CLIP))continue;
        float dx=x1-x0,dy=y1-y0,l=(float)Math.sqrt(dx*dx+dy*dy);if(l<.5f)continue;m.edge(base+i,base+j);int nx=Math.round(dy/l*120),ny=Math.round(-dx/l*120),o=m.verts;
        for(int c=0;c<4;c++){boolean b=c==1||c==2;m.v.s(Math.round(b?x1:x0));m.v.s(Math.round(b?y1:y0));m.v.s(c<2?L:H);m.v.s(Math.round((run+(b?l:0))*5)&0x3fff);m.v.b(nx);m.v.b(ny);m.v.b(seed);m.v.b(0);}m.verts+=4;m.tri(o,o+1,o+2);m.tri(o,o+2,o+3);run+=l;}s=e;}
  }});}

  private void finish(){
    // Small roads first, so big ones are painted over them; bridges last of all.
    for(int i=0;i<roads.size();i++){Mesh m=roads.get(i);for(int s=0;s<idx.length;s++)if(i<idx[s].size()&&idx[s].get(i)!=null){Buf b=idx[s].get(i);for(int j=0;j<b.n;j++)m.i.b(b.a[j]);m.count+=b.n/2;}}
    // Street names: one label for every few hundred metres of each named road.
    for(Road r:named){short[] q=r.p;float len=0;for(int i=2;i<q.length;i+=2)len+=Math.hypot(q[i]-q[i-2],q[i+1]-q[i-1]);if(len<90)continue;int c=Math.max(1,Math.round(len/900));for(int j=0;j<c;j++){float w=len*(j+.5f)/c;for(int i=2;i<q.length;i+=2){float l=(float)Math.hypot(q[i]-q[i-2],q[i+1]-q[i-1]);if(w<=l){float f=l==0?0:w/l;label(r.name.length()>0?r.name:r.ref,0,q[i-2]+(q[i]-q[i-2])*f,q[i-1]+(q[i+1]-q[i-1])*f,(float)Math.atan2(q[i+1]-q[i-1],q[i]-q[i-2]),MOTORWAY-r.kind);break;}w-=l;}}}
    p=null;poly=null;end=pe=null;for(int i=0;i<idx.length;i++)idx[i]=null;}
  int bytes(){int n=0;for(List<Mesh> l:Arrays.asList(ground,roads,blocks))for(Mesh m:l)n+=m.v.n+m.i.n+(m.e==null?0:m.e.n);return n;}

  // ---- where things are ----
  static double wx(double lon){return (lon+180)/360;}
  static double wy(double lat){double s=Math.sin(Math.toRadians(lat));return .5-Math.log((1+s)/(1-s))/(4*Math.PI);}
  static double lat(double wy){return Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*wy))));}
  /** Metres across the whole world map, measured at this latitude. */
  static double world(double lat){return 40075016.686*Math.cos(Math.toRadians(lat));}
}
