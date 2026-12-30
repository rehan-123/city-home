package com.rehan.cityhome;
import static com.rehan.cityhome.Theme.a;
import java.util.*;
/** Every screen: layout, look and touch areas. No Android classes, so all of it can be rendered and tested off the car. */
public final class Ui {
  public static final class App{public final String label,pkg,cls;public Object icon,art,led;public int cat=5;public boolean fav;public App(String l,String p,String c,Object i){label=l;pkg=p;cls=c;icon=i;}}
  /** One line in the Control Centre. type: 0 info, 1 switch, 2 stepper, 3 action, 4 theme picker. */
  public static final class Row{public final String id,title;public String sub,value="";public int type;public boolean on,ok=true;public Row(String id,int type,String title,String sub){this.id=id;this.type=type;this.title=title;this.sub=sub;}
    public Row val(String v){value=v;return this;}public Row on(boolean b){on=b;return this;}public Row ok(boolean b){ok=b;return this;}}
  private static final class Hit{float x,y,w,h;String id;}
  public static final String[] DOCK={"maps","music","radio","link","phone","sound","apps"},DOCKN={"Maps","Music","Radio","Android Auto","Phone","Sound","Apps"};
  public static final String[] CATS={"All","Favourites","Navigation","Media","Phone","Vehicle","Utilities","System"};
  public static final String[] CC={"Display","Sound","System","Connectivity","Notifications","Automation","Advanced","Android Auto","Set-up"};
  /** The order down the left side: set-up comes first. */ public static final int[] CCO={8,0,1,2,3,4,5,7,6};
  public static final String[] BAND={"31","62","125","250","500","1k","2k","4k","8k","16k"},PROF={"Flat","Vocal","Bass","Night","Mine 1","Mine 2"};
  public static final int PER=18;

  public final Stage stage=new Stage();public int theme=0;
  public float h=720,enter=1;public String screen="home",down="",msg="",pick="",query="";public boolean night,search;
  public String time="",date="",temp="",sky="",dist="0.0",dur2="0:00",avg="0",head="",alt="";public int wx=-1;
  public String title="",artist="",album="",source="";public boolean media,access=true,playing;public long pos,dur;public Object art,blur;
  /** The cover fading out to the left and below; tint: its colour. lastTitle, lastArtist, lastMelt: what played before. */
  public Object melt,lastMelt;public int tint;public String lastTitle="",lastArtist="";
  /** map: the live map is on the glass behind this. road: the street the car is on. turn: distance and step, street, arrival, from Google Maps. */
  public boolean map;public String road="";public String[] turn;public Object turnPic;
  public List<App> apps=new ArrayList<App>();public int cat=0,page=0;public App sheet;
  public String home="",work="",place="";
  /** The City icon set: rendered metal, plus the light of its lit part on its own so it can take the theme's colour. */
  public final Map<String,Object> pic=new HashMap<String,Object>();public boolean stock,dark;private float led=1,tg=0;
  public float[] eq=new float[10];public float pre=0,bal=0;public boolean eqOn;public int prof=0;public String eqNote="";
  public int sec=0;public List<Row> rows=new ArrayList<Row>();
  private final List<Hit> hits=new ArrayList<Hit>();

  static final String MAPS="M12 21C12 21 19 14.5 19 9.5A7 7 0 0 0 5 9.5C5 14.5 12 21 12 21zM12 12a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z",MUSIC="M9 18V6l10-2v12M9 18a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0zM19 16a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z",
   PHONE="M6 3h3l2 5-2.5 1.5a12 12 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z",GRID="M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z",LINK="M7 3h10v18H7zM11 18h2M10 7l5 3.5-5 3.5z",
   DSP="M5 9v6M8.5 6v12M12 3.500v17M15.5 7v10M19 10v4",MOON="M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z",RADIO="M4 9h16v11H4zM7 9l9-5M8 16a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3zM13 13h4M13 16h4",
   PREV="M5 5h2v14H5zM20 5v14L9 12z",NEXT="M17 5h2v14h-2zM4 5v14l11-7z",PLAY="M8 5v14l11-7z",PAUSE="M7 5h4v14H7zM13 5h4v14h-4z",BACK="M15 5l-7 7 7 7",GO="M9 5l7 7-7 7",
   TUNE="M3 8h9.800M17.200 8H21M3 16h3.800M11.200 16H21M15 10.200a2.200 2.200 0 1 0 0-4.400 2.200 2.200 0 0 0 0 4.400zM9 18.200a2.200 2.200 0 1 0 0-4.400 2.200 2.200 0 0 0 0 4.400z",
   SEEK="M10.500 17a6.500 6.500 0 1 0 0-13 6.500 6.500 0 0 0 0 13zM15.300 15.300L20.500 20.500",STAR="M12 3.500l2.600 5.500 6 .8-4.400 4.200 1.100 6-5.300-2.900L6.700 20l1.100-6L3.400 9.800l6-.8z",HOUSE="M4 11l8-7 8 7v9h-5v-6H9v6H4z",
   CASE="M4 8h16v11H4zM9 8V5h6v3M4 13h16",FUEL="M5 20V5a1 1 0 0 1 1-1h7a1 1 0 0 1 1 1v15M4 20h11M7 8h5M14 11h2v6a1.500 1.500 0 0 0 3 0V9l-2.500-2.500",PARK="M5 4h14v16H5zM10 16V8h3a2.500 2.500 0 0 1 0 5h-3",FOOD="M7 3v7a2 2 0 0 0 2 2v9M5 3v5M9 3v5M16 21v-8C14 13 13.500 11 13.500 8C13.500 5 15 3 16 3z",
   CLOUD="M7 18h10a4 4 0 0 0 .6-7.950A6 6 0 0 0 6.200 10.200 4 4 0 0 0 7 18z",SUN="M12 16.500a4.500 4.500 0 1 0 0-9 4.500 4.500 0 0 0 0 9zM12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M5.300 18.700l1.400-1.400M17.300 6.700l1.400-1.400",DROPS="M9 20.500l-.8 2M13 20.500l-.8 2M17 20.500l-.8 2",FOG="M5 20.500h14M8 23h8",BOLT="M13 18l-2 3h3l-2 3",DEL="M9 6h11v12H9l-6-6zM12 10l4 4M16 10l-4 4";

  // ---------------------------------------------------------------- the first look: a light line like the strip on the car's door, a big clock, four colours. Nothing in it moves.
  public boolean line=false,mid=false;public int accent=0;public Object lastArt;
  /** 0 the light line, 1 in between, 2 the car. */
  public void look(int n){line=n==0;mid=n==1;stage.plain=line;stage.mid=mid;}public int look(){return line?0:mid?1:2;}
  public static final String[] LOOK={"Light line","Middle","Car"},LOOKS={"Clock, music and the line. The lightest","Your car, and the line fills with your speed","Needs the most from the stereo"},COLOUR={"Ice blue","Blue","Red","White"},WALL={"Black","Showroom","City lights","Blue hour","Song colour"};
  static final int PANEL=0xff0e191f,INK=0xffeef6f8,DIM=0xff93a5ab,TRACK=0xff1b2a31;public static final int[] ACCENT={0xff35e0f5,0xff4a7dff,0xffff4438,0xffe9f1f3};
  private static final Theme[] LT=new Theme[4];static{for(int i=0;i<4;i++)LT[i]=new Theme("Light line",0xff000000,PANEL,0xff1a2c35,INK,DIM,ACCENT[i],ACCENT[i]);}
  static final String FADER="M6 4v7M6 15v5M12 4v3M12 11v9M18 4v9M18 17v3M4 13h4M10 9h4M16 15h4";
  public Theme t(){return line||mid?LT[accent]:Theme.ALL[theme];}
  private void light(G g,boolean full){String d=full?"M0 44H29.5Q32.5 44 33.3 41L40.3 14.500Q41 11.5 44 11.5H100":"M0 52H29.5Q32.5 52 33.3 49L40.3 12Q41 9 44 9H100";int c=ACCENT[accent];float sy=h/60;float[] w={58,36,19,7},o={.05f,.09f,.2f,.9f};
    for(int i=0;i<4;i++)g.path(d,0,0,12.8f,sy,a(c,o[i]),w[i]);g.path(d,0,0,12.8f,sy,a(0xffffffff,.85f),2);}
  private int dm(){return stage.wall!=null?0xffbccad0:DIM;}
  private void clock(G g,float base,float size,float gap){float tw=g.width(time,size,0);g.text(time,50,base,tw>388?size*388/tw:size,0,INK,0);float w=g.width(date,34,0);g.text(date,54,base+gap,w>366?34*366/w:34,0,dm(),0);}
  private void lineHome(G g){
    light(g,true);clock(g,272,164,58);
    for(int i=0;i<4;i++){float x=36+i*76;if(i==accent)g.rect(x+20,415,36,36,18,a(ACCENT[i],.3f));g.rect(x+26,421,24,24,12,ACCENT[i]);hit("c"+i,x,395,76,76);}
    icon(g,TUNE,1096,34,36,dm());hit("cc",1064,4,88,96);icon(g,MOON,1184,34,36,night?ACCENT[accent]:dm());hit("night",1152,4,128,96);
    now(g,563,174,228);tile(g,"link",LINK,"CarPlay /","Android Auto",563,420,392);tile(g,"sound",FADER,"Sound",null,975,420,254);}
  private void lineSmall(G g){g.rect(0,0,1280,h,0,0xff000000);light(g,false);clock(g,218,140,50);icon(g,MOON,1196,14,32,night?ACCENT[accent]:dm());hit("night",1160,0,120,72);icon(g,TUNE,1116,14,32,dm());hit("cc",1080,0,80,72);
    now(g,563,96,200);tile(g,"link",LINK,"CarPlay",null,563,330,215);tile(g,"sound",FADER,"Sound",null,790,330,215);tile(g,"factoryapps",GRID,"Apps",null,1017,330,215);}
  private void tile(G g,String id,String ic,String t1,String t2,float x,float y,float w){g.rect(x,y,w,118,20,id.equals(down)?0xff1a2c35:PANEL);icon(g,ic,x+28,y+33,52,ACCENT[accent]);if(t2==null)g.text(t1,x+104,y+70,32,0,INK,0);else{g.text(t1,x+104,y+54,32,0,INK,0);g.text(t2,x+104,y+90,32,0,INK,0);}hit(id,x,y,w,118);}
  private void now(G g,float x,float y,float s){
    int c=ACCENT[accent];float tx=x+s+38,tw=1229-tx;g.rect(x,y,s,s,20,0xff0a141a);
    if(art!=null)g.image(art,x,y,s,s,20,1);
    else{for(int i=0;i<9;i++){float q=i*17<=50?1:(50-i*2)/(i*15f),ex=i*2+i*15*q,ey=38+62*q;g.path("M"+(50-i*2)+" 38L"+(50-ex)+" "+ey+"M"+(50+i*2)+" 38L"+(50+ex)+" "+ey,x,y,s/100,s/100,a(c,.9f-i*.08f),2);}
      g.path("M0 38H100",x,y,s/100,s/100,c,3);g.path("M33 38A17 17 0 0 1 67 38z",x,y,s/100,s/100,c,0);}
    hit("music",x,y,s,s);String t=media?title:access?"Nothing playing":"Show what's playing",b=media?artist:access?"Tap to open your music app":"Tap here to allow it once";
    float z=g.width(t,38,1)>tw?32:38;g.text(fit(g,t,tw,z,1),tx,y+s*.17f+(z<38?4:6),z,1,INK,0);g.text(fit(g,b,tw,28,0),tx,y+s*.17f+47,28,0,dm(),0);hit(access?"music":"access",tx,y,tw,s*.42f);
    float py=y+s*.55f;g.rect(tx,py,tw,6,3,TRACK);if(media&&dur>0){float f=Math.min(1,pos/(float)dur);if(f>0)g.rect(tx,py,Math.max(6,tw*f),6,3,c);if(s>=220){g.text(mmss(pos),tx,py+32,20,0,dm(),0);g.text(mmss(dur),tx+tw,py+32,20,0,dm(),2);}}
    float r=92,cy=y+s-r+8,mx=tx+tw/2;fill(g,PREV,tx+18,cy+24,44,a(INK,k("prev")));hit("prev",tx-10,cy-6,112,104);
    g.rect(mx-r/2,cy,r,r,r/2,a(INK,k("play")));fill(g,playing?PAUSE:PLAY,mx-22,cy+24,44,0xff04070a);hit("play",mx-60,cy-6,120,104);fill(g,NEXT,tx+tw-62,cy+24,44,a(INK,k("next")));hit("next",tx+tw-102,cy-6,112,104);}
  /** The look in between: the car in the middle, the light line behind it, big album art. Only drawn again when something changes. */
  private void midHome(G g,Theme t){
    float q=Stage.sm(.5f,1,stage.drive),p=1-Stage.sm(0,.5f,stage.drive),u=Stage.sm(0,1,stage.up);int soft=stage.wall!=null?0xffbccad0:t.dim;   // brighter small text when there is a picture behind it
    if(p>.01f){float k=p*u,z=g.width(time,124,0);g.text(time,48,160,z>300?124*300/z:124,0,a(t.ink,k),0);z=g.width(date,28,0);g.text(date,54,208,z>300?28*300/z:28,0,a(soft,k),0);
      if(temp.length()>0){weather(g,54,230,36,a(t.ink,k*.9f));g.text(temp,102,259,29,1,a(t.ink,k),0);g.text(fit(g,sky,190,26,0),116+g.width(temp,29,1),259,26,0,a(soft,k),0);}}
    if(q>.01f){float k=q*u;g.text(time,50,60,44,1,a(t.ink,k),0);String s=temp;if(head.length()>0)s=s.length()>0?s+"   "+head:head;g.text(s,70+g.width(time,44,1),59,27,0,a(soft,k),0);}
    g.text(dist+" km   "+dur2+"   "+avg+" km/h avg",56,484,23,0,a(soft,u),0);hit("trip",40,446,270,70);hit("car",338,210,450,290);
    boolean old=!media&&lastTitle.length()>0;Object m=media?art:lastArt;float cx=1068,s=212,x=cx-s/2,y=134;
    if(m!=null)g.image(m,x,y,s,s,18,u*(media?1:.55f));else blank(g,x,y,s,u);
    String a1=media?title:!access?"Show what's playing":old?lastTitle:"Nothing playing",b=media?artist:!access?"Tap to allow it once":old?lastArtist:"Tap to open your music app";
    float z=g.width(a1,31,1)>336?26:31;g.text(fit(g,a1,336,z,1),cx,388,z,1,a(t.ink,u),1);g.text(fit(g,b,336,24,0),cx,420,24,0,a(soft,u),1);
    g.rect(x,438,s,4,2,a(t.ink,.18f*u));if(media&&dur>0){float f=Math.min(1,pos/(float)dur)*s;if(f>1)g.rect(x,438,f,4,2,a(t.acc,u));}
    hit(access?"music":"access",890,122,356,318);controls(g,t,cx,500,102,38,u);
    led=night?1:.35f;icon(g,MOON,1112,24,40,a(t.ink,u));led=1;hit("night",1080,0,92,84);icon(g,TUNE,1196,24,40,a(t.ink,u));hit("cc",1172,0,108,84);
  }
  /** Stands in for album art: a sunset road. */
  private void blank(G g,float x,float y,float s,float u){int c=ACCENT[accent];g.rect(x,y,s,s,18,a(0xff0a141a,u));for(int i=0;i<9;i++){float q=i*17<=50?1:(50-i*2)/(i*15f),ex=i*2+i*15*q,ey=38+62*q;g.path("M"+(50-i*2)+" 38L"+(50-ex)+" "+ey+"M"+(50+i*2)+" 38L"+(50+ex)+" "+ey,x,y,s/100,s/100,a(c,(.7f-i*.06f)*u),1.6f);}g.path("M0 38H100",x,y,s/100,s/100,a(c,u),2.4f);g.path("M33 38A17 17 0 0 1 67 38z",x,y,s/100,s/100,a(c,u),0);}
  private void lineDock(G g){String[] id={"maps","music","radio","phone","apps"},ic={MAPS,MUSIC,RADIO,PHONE,GRID},n={"Maps","Music","Radio","Phone","Apps"};boolean lib=screen.equals("apps");if(lib){ic[4]=HOUSE;n[4]="Home";}
    float w=170,y=h-134;for(int i=0;i<5;i++){float x=215+i*w;if(id[i].equals(down))g.rect(x+8,y+6,w-16,120,20,PANEL);icon(g,ic[i],x+w/2-26,y+16,52,ACCENT[accent]);g.text(n[i],x+w/2,y+106,28,0,INK,1);hit(id[i],x,y,w,134);}}
  private void hit(String id,float x,float y,float w,float hh){Hit q=new Hit();q.id=id;q.x=x;q.y=y;q.w=w;q.h=hh;hits.add(q);}
  public String at(float x,float y){for(int i=hits.size()-1;i>=0;i--){Hit q=hits.get(i);if(x>=q.x&&x<q.x+q.w&&y>=q.y&&y<q.y+q.h)return q.id;}return "";}
  private static final Map<String,String> SET=new HashMap<String,String>();
  static{String[] q={MAPS,"maps",MUSIC,"music",RADIO,"radio",PHONE,"phone",DSP,"sound",GRID,"apps",LINK,"link",MOON,"moon",TUNE,"tune",BACK,"back",SEEK,"search",HOUSE,"home",CASE,"work",FUEL,"fuel",PARK,"park",FOOD,"food",SUN,"wx_sun",CLOUD,"wx_cloud",DROPS,"wx_rain",BOLT,"wx_storm",FOG,"wx_fog",PREV,"prev",NEXT,"next"};for(int i=0;i<q.length;i+=2)SET.put(q[i],q[i+1]);}
  /** Draws a set icon centred on the old line icon's box; falls back to the line icon until the pictures have loaded. */
  private boolean metal(G g,String n,float cx,float cy,float s,float k,float lit){if(line)return false;Object m=pic.get("f_"+n+"_k"),l=pic.get("f_"+n+"_l");if(m==null)return false;g.add(m,cx-s/2,cy-s/2,s,s,0xffffffff,k);if(l!=null)g.add(l,cx-s/2,cy-s/2,s,s,n.equals("wx_sun")?0xffffbe5c:t().rim,k*lit);return true;}
  private void icon(G g,String d,float x,float y,float s,int c){String n=SET.get(d);if(n!=null&&metal(g,n,x+s/2,y+s/2,s*1.28f,(c>>>24)/255f,led))return;g.path(d,x,y,s/24,s/24,c,1.500f*s/24);}
  private void fill(G g,String d,float x,float y,float s,int c){g.path(d,x,y,s/24,s/24,c,0);}
  private float k(String id){return id.equals(down)?.5f:1;}
  static String fit(G g,String s,float max,float size,int w){if(s==null)return "";if(g.width(s,size,w)<=max)return s;int n=s.length();while(n>1&&g.width(s.substring(0,n).trim()+"\u2026",size,w)>max)n--;return s.substring(0,n).trim()+"\u2026";}
  static String mmss(long ms){long s=Math.max(0,ms/1000);return s/60+":"+(s%60<10?"0":"")+s%60;}
  public void go(String s){if(!s.equals(screen)){screen=s;enter=0;}page=0;search=false;query="";sheet=null;pick="";}
  public boolean isHome(){return screen.equals("home");}

  public void render(G g){
    hits.clear();Theme t=t();float bye=stage.bye;
    if(bye>=0&&stage.byeFilm){if(isHome()&&h>=600&&stage.up>0)home(g,t);hits.clear();hit("wake",0,0,1280,h);return;}
    if(bye>=0){float k=Stage.sm(0,.35f,bye);if(isHome()&&h>=600&&k<1){float was=stage.up;stage.up=was*(1-k);home(g,t);stage.up=was;dock(g,t);if(line)g.rect(0,0,1280,h,0,a(0xff000000,k));else g.rect(0,Stage.H,1280,h-Stage.H,0,a(t.bg,k));}else if(!isHome()||h<600)g.rect(0,0,1280,h,0,a(0xff000000,k));else g.rect(0,Stage.H,1280,h-Stage.H,0,0xff000000);hits.clear();hit("wake",0,0,1280,h);return;}
    if(h<600){small(g,t);return;}
    if(isHome())home(g,t);
    else{if(!(map&&screen.equals("maps"))){g.rect(0,0,1280,h,0,t.bg);if(stage.wall!=null&&(line||mid))g.image(stage.wall,0,0,1280,720,0,.30f);}
      if(screen.equals("music"))media(g,t);else if(screen.equals("maps"))maps(g,t);else if(screen.equals("phone"))phone(g,t);else if(screen.equals("sound"))sound(g,t);else if(screen.equals("apps"))library(g,t);else control(g,t);
      if(enter<1){float e=1-(1-enter)*(1-enter);g.rect(0,0,1280,h-140,0,a(t.bg,1-e));}}
    dock(g,t);if(line&&isHome()&&stage.up<1)g.rect(0,0,1280,h,0,a(0xff000000,1-Stage.sm(0,1,stage.up)));
    if(sheet!=null)sheet(g,t);
    if(msg.length()>0){float w=g.width(msg,26,1)+72;g.rect(640-w/2,22,w,58,29,t.ink);g.text(msg,640,60,26,1,0xff0b0c0e,1);}
    if(night)g.rect(0,0,1280,h,0,0x8c000000);
  }

  // ---------------------------------------------------------------- home
  static final float MID=606;
  private void home(G g,Theme t){
    if(line){lineHome(g);return;}if(mid){midHome(g,t);return;}
    float q=Stage.sm(.5f,1,stage.drive),p=1-Stage.sm(0,.5f,stage.drive),u=Stage.sm(0,1,stage.up),lift=(1-u)*18;
    player(g,t,u);
    if(p>.01f){float k=p*u;
      g.text(time,50,158-lift,136,0,a(t.ink,k),0);g.text(fit(g,date,318,26,0),56,204-lift,26,0,a(t.dim,k),0);
      if(temp.length()>0){weather(g,56,226-lift,38,a(t.ink,k*.9f));g.text(temp,106,256-lift,30,1,a(t.ink,k),0);g.text(sky,120+g.width(temp,30,1),256-lift,27,0,a(t.dim,k),0);}
      if(place.length()>0)g.text(fit(g,place,236,22,0),56,304,22,0,a(t.dim,k),0);hit("plan",40,218,310,100);
      String[] v={dist,dur2,avg},l={"km this trip","driving","km/h average"};
      for(int i=0;i<3;i++){float y=396+i*54;g.text(v[i],56,y,32,1,a(t.ink,k),0);g.text(l[i],56+Math.max(92,g.width(v[i],32,1)+14),y,22,0,a(t.dim,k),0);}
      hit("trip",40,356,220,170);}
    if(q>.01f){float k=q*u;stage.face(g,t,k);g.text(time,50,58,44,1,a(t.ink,k),0);String s=temp;if(head.length()>0)s=s.length()>0?s+"   "+head:head;g.text(s,70+g.width(time,44,1),57,27,0,a(t.dim,k),0);
      if(place.length()>0)g.text(fit(g,place,290,25,1),56,478,25,1,a(t.ink,k*.92f),0);g.text(dist+" km   "+dur2+"   "+avg+" km/h avg",56,514,23,0,a(t.dim,k),0);hit("trip",40,446,320,90);
      if(road.length()>0&&map){String r=fit(g,road,310,26,1);float w=g.width(r,26,1)+52;g.rect(MID-w/2,524,w,46,23,a(0xff0a0d12,.86f*k));g.rect(MID-w/2+1,524,w-2,1.500f,0,a(t.ink,.10f*k));g.text(r,MID,556,26,1,a(t.ink,k),1);}
      if(turn!=null)step(g,t,k);}
    if(map)g.text("\u00a9 OpenMapTiles \u00a9 OpenStreetMap",1070,h-137,14,0,a(t.dim,.62f*u),2);
    hit("car",366,190,470,330);
    led=night?1:.35f;icon(g,MOON,1112,24,40,a(t.ink,u));led=1;hit("night",1080,0,92,84);icon(g,TUNE,1196,24,40,a(t.ink,u));hit("cc",1172,0,108,84);
  }
  /** The next turn, as Google Maps words it. */
  private void step(G g,Theme t,float k){
    float w=464,x=MID-w/2,y=18,h2=100;g.rect(x,y,w,h2,20,a(0xff0b0f15,.90f*k));g.rect(x+20,y,w-40,1.500f,0,a(t.ink,.14f*k));float tx=x+28;if(turnPic!=null){g.image(turnPic,x+20,y+20,60,60,0,k);tx=x+98;}
    float m=x+w-24-tx;boolean two=turn[1].length()>0||turn[2].length()>0;g.text(fit(g,turn[0],m,34,1),tx,y+(two?46:62),34,1,a(t.ink,k),0);if(two){String s=turn[1].length()>0&&turn[2].length()>0?turn[1]+"  \u00b7  "+turn[2]:turn[1]+turn[2];g.text(fit(g,s,m,23,0),tx,y+78,23,0,a(t.dim,k),0);}hit("mapsapp",x,y,w,h2);}
  static final float PX=880,PW=352;
  /** What's playing. The cover fills the corner and melts into the map. */
  private void player(G g,Theme t,float u){
    boolean old=!media&&lastTitle.length()>0;Object m=media?melt:lastMelt;
    if(m!=null)g.image(m,816,0,464,464,0,u*(media?1:.5f));
    else{float[] b={.34f,.60f,.92f,.66f,.46f,.78f,.40f};for(int i=0;i<7;i++){float q=150*b[i];g.rect(PX+92+i*27,210-q/2,7,q,3.500f,a(i==2?t.acc:t.dim,u*.55f));}}
    hit("now",850,90,430,385);
    String a1=media?title:!access?"Show what's playing":old?lastTitle:"Nothing playing",b=media?artist:!access?"Tap to allow it once":old?lastArtist:"Tap to pick a source",c=media?source:old&&access?"Last played":"";
    if(c.length()>0)g.text(fit(g,c,PW,21,1),PX,372,21,1,a(media&&tint!=0?bright(tint):t.dim,u),0);
    float z=g.width(a1,37,1)>PW?30:37;g.text(fit(g,a1,PW,z,1),PX,z<37?411:413,z,1,a(t.ink,u),0);g.text(fit(g,b,PW,26,0),PX,446,26,0,a(t.ink,u*.72f),0);if(!access)hit("access",850,90,430,385);
    g.rect(PX,466,PW,4,2,a(t.ink,.20f*u));if(media&&dur>0){float f=Math.min(1,pos/(float)dur)*PW;if(f>1)g.rect(PX,466,f,4,2,a(t.ink,.95f*u));}
    controls(g,t,PX+PW/2,527,108,42,u);
  }
  /** The cover's colour, light enough to read as text. */
  static int bright(int c){float r=(c>>16&255),g=(c>>8&255),b=(c&255),m=Math.max(1,Math.max(r,Math.max(g,b))),k=225/m;r=r*k*.62f+235*.38f;g=g*k*.62f+235*.38f;b=b*k*.62f+235*.38f;return 0xff000000|Math.min(255,Math.round(r))<<16|Math.min(255,Math.round(g))<<8|Math.min(255,Math.round(b));}
  private void controls(G g,Theme t,float cx,float cy,float gap,float s,float u){
    boolean set=metal(g,"prev",cx-gap,cy,s*1.12f,u*k("prev"),.9f);if(!set)fill(g,PREV,cx-gap-s/2,cy-s/2,s,a(t.ink,u*k("prev")));hit("prev",cx-gap*1.500f,cy-50,gap,100);
    float r=s*.86f;String pp=playing?PAUSE:PLAY;if(set&&metal(g,"disc",cx,cy,s*2.45f,u*k("play"),playing?1:.3f))fill(g,pp,cx-s*.42f,cy-s*.42f+1.4f,s*.84f,a(0xffffffff,u*.5f));else g.rect(cx-r,cy-r,r*2,r*2,r,a(t.ink,u*k("play")));fill(g,pp,cx-s*.42f,cy-s*.42f,s*.84f,a(0xff0b0c0e,u));hit("play",cx-gap*.5f,cy-50,gap,100);
    if(!metal(g,"next",cx+gap,cy,s*1.12f,u*k("next"),.9f))fill(g,NEXT,cx+gap-s/2,cy-s/2,s,a(t.ink,u*k("next")));hit("next",cx+gap*.5f,cy-50,gap,100);}
  private void cover(G g,Theme t,float x,float y,float s,float u){
    if(art!=null){g.image(art,x,y,s,s,6,u);return;}
    g.rect(x,y,s,s,6,a(t.surf,u));float[] b={.30f,.55f,.85f,.60f,.42f,.70f,.36f};for(int i=0;i<7;i++){float q=s*.42f*b[i],bx=x+s*.27f+i*s*.070f;g.rect(bx,y+s*.5f-q/2,s*.018f,q,s*.009f,a(i==2?t.acc:t.dim,u));}}
  private void weather(G g,float x,float y,float s,int c){boolean wet=wx>=51&&wx<=82&&!(wx>=71&&wx<=77);
    String wn=wx<=0?(dark?"moon":"wx_sun"):wx>=95?"wx_storm":wet?"wx_rain":wx==45||wx==48||(wx>=71&&wx<=77)||wx==85||wx==86?"wx_fog":"wx_cloud";if(metal(g,wn,x+s/2,y+s/2+2,s*1.32f,(c>>>24)/255f,1))return;
    if(wx==0||wx<0)icon(g,SUN,x,y,s,c);else{icon(g,CLOUD,x,y-s*.08f,s,c);if(wx>=95)icon(g,BOLT,x,y-s*.08f,s,t().acc);else if(wet)icon(g,DROPS,x,y-s*.08f,s,t().acc);else if(wx==45||wx==48)icon(g,FOG,x,y-s*.08f,s,c);}}
  /** Shown when the factory dock is on screen: a shorter home. */
  private void small(G g,Theme t){if(line||mid){lineSmall(g);if(night)g.rect(0,0,1280,h,0,0x8c000000);return;}g.rect(0,0,1280,h,0,t.bg);g.text(time,50,170,136,0,t.ink,0);g.text(date,56,216,27,0,t.dim,0);if(temp.length()>0)g.text(temp+"  "+sky,56,262,28,0,t.dim,0);
    float x=560;cover(g,t,x,70,150,1);g.text(fit(g,media?title:"Nothing playing",480,36,1),x+176,122,36,1,t.ink,0);g.text(fit(g,media?artist:"Choose something to play",480,26,0),x+176,162,26,0,t.dim,0);hit("musicapp",x,70,660,150);controls(g,t,x+330,290,120,44,1);
    icon(g,LINK,570,h-96,40,t.ink);g.text("Android Auto",626,h-66,28,1,t.ink,0);hit("link",550,h-120,260,100);icon(g,GRID,870,h-96,40,t.ink);g.text("All apps",926,h-66,28,1,t.ink,0);hit("factoryapps",850,h-120,280,100);}

  // ---------------------------------------------------------------- dock and frame
  private void dock(G g,Theme t){
    if(line){lineDock(g);return;}
    // The physical knobs hide x<190 and x>1090 near the bottom, so the dock lives between them.
    float w=123,x0=640-w*3.5f,y=h-134;g.rect(x0-7,h-131,w*7+14,124,31,a(t.ink,.10f));g.rect(x0-6,h-130,w*7+12,122,30,map||(mid&&stage.wall!=null)?0xe00d1116:0xff0d1116);
    String[] ic={MAPS,MUSIC,RADIO,LINK,PHONE,DSP,GRID};
    for(int i=0;i<7;i++){float x=x0+i*w;boolean on=screen.equals(DOCK[i]);int c=on?t.ink:a(t.ink,.78f*k(DOCK[i]));
      led=on?1:.6f;icon(g,ic[i],x+w/2-26,y+16,52,on?t.ink:a(t.ink,.92f*k(DOCK[i])));led=1;g.text(DOCKN[i],x+w/2,y+100,22,on?1:0,c,1);if(on)g.rect(x+w/2-18,h-129,36,3,1.500f,t.acc);hit(DOCK[i],x,y-2,w,136);}
  }
  private void top(G g,Theme t,String s){icon(g,BACK,44,28,44,a(t.ink,k("back")));hit("back",0,0,120,100);g.text(s,116,64,38,1,t.ink,0);}
  private void button(G g,Theme t,String id,String ic,String s,String sub,float x,float y,float w,float hh){
    g.rect(x,y,w,hh,8,id.equals(down)?t.surf2:t.surf);hit(id,x,y,w,hh);
    if(w<200){if(ic!=null){icon(g,ic,x+w/2-21,y+26,42,t.ink);g.text(s,x+w/2,y+hh-28,25,1,t.ink,1);}else g.text(s,x+w/2,y+hh/2+9,24,1,t.ink,1);return;}
    float ix=x+22;if(ic!=null){icon(g,ic,ix,y+hh/2-20,40,t.ink);ix+=60;}
    if(sub==null)g.text(fit(g,s,w-(ix-x)-16,28,1),ix,y+hh/2+10,28,1,t.ink,0);else{g.text(fit(g,s,w-(ix-x)-16,28,1),ix,y+hh/2-4,28,1,t.ink,0);g.text(fit(g,sub,w-(ix-x)-16,22,0),ix,y+hh/2+26,22,0,t.dim,0);}}

  // ---------------------------------------------------------------- music
  private void media(G g,Theme t){
    if(blur!=null){g.image(blur,0,-280,1280,1280,0,.34f);g.quad(new float[]{0,0,1280,0,1280,h,0,h},4,a(t.bg,.35f),t.bg,0,h-150);}
    top(g,t,media&&source.length()>0?source:"Music");
    cover(g,t,72,116,416,1);float x=544,w=660;
    float z=media&&g.width(title,54,1)>w?40:54;g.text(fit(g,media?title:"Nothing playing",w,z,1),x,z<54?202:206,z,1,t.ink,0);g.text(fit(g,media?artist:"Pick a source below",w,32,0),x,256,32,0,t.ink,0);if(media)g.text(fit(g,album,w,26,0),x,294,26,0,t.dim,0);
    g.rect(x,330,w,4,2,a(t.ink,.18f));if(media&&dur>0){float f=Math.min(1,pos/(float)dur)*w;if(f>1)g.rect(x,330,f,4,2,t.acc);g.text(mmss(pos),x,364,22,0,t.dim,0);g.text(mmss(dur),x+w,364,22,0,t.dim,2);hit("seek",x,306,w,48);}
    controls(g,t,x+w/2,414,170,56,1);
    button(g,t,"musicapp",null,"Open player",null,x,478,208,62);button(g,t,"radio2",null,"Radio",null,x+226,478,208,62);button(g,t,"local",null,"USB music",null,x+452,478,208,62);
  }
  // ---------------------------------------------------------------- maps
  private void maps(G g,Theme t){
    top(g,t,"Maps");button(g,t,"mapsapp",MAPS,"Open Google Maps",place.length()>0?place:null,56,112,560,112);button(g,t,"go_home",HOUSE,"Home",home.length()>0?"Start navigation":"Hold to save",56,240,272,140);button(g,t,"go_work",CASE,"Work",work.length()>0?"Start navigation":"Hold to save",344,240,272,140);
    button(g,t,"near_fuel",FUEL,"Petrol",null,56,396,176,140);button(g,t,"near_park",PARK,"Parking",null,248,396,176,140);button(g,t,"near_food",FOOD,"Food",null,440,396,176,140);
    if(map){g.text("Map: OpenFreeMap \u00a9 OpenMapTiles, data from OpenStreetMap",1096,h-146,16,0,a(t.dim,.8f),2);return;}
    float x=690;String[] l={"Heading","Altitude","This trip","Driving time","Average speed"},v={head.length()>0?head:"--",alt.length()>0?alt+" m":"--",dist+" km",dur2,avg+" km/h"};
    for(int i=0;i<5;i++){float y=150+i*84;g.text(l[i],x,y,28,0,t.dim,0);g.text(v[i],1214,y,34,1,t.ink,2);if(i<4)g.rect(x,y+32,1214-x,1.500f,0,t.line);}
  }
  private void phone(G g,Theme t){
    top(g,t,"Phone");button(g,t,"phoneapp",PHONE,"Calls and contacts","Opens the stereo's phone app",56,112,560,128);button(g,t,"link",LINK,"Android Auto and CarPlay","Opens TLink",56,256,560,128);button(g,t,"btset",TUNE,"Bluetooth settings","Android's own list",56,400,560,128);
    String[] n={"Your stereo handles calls on its own","Bluetooth chip, separate from Android.","","City Home can open the phone app, but","it can't show who is calling."};
    for(int i=0;i<n.length;i++)g.text(n[i],690,176+i*40,28,0,t.dim,0);
  }

  // ---------------------------------------------------------------- sound
  static float ex(int i){return 96+i*78;}static final float ET=150,EB=440;
  private void sound(G g,Theme t){
    boolean lock=stage.driving;top(g,t,"Sound");toggle(g,t,"eq_on",310,36,eqOn);g.text(eqOn?"On":"Off",412,64,26,0,t.dim,0);
    float mid=(ET+EB)/2;int c=eqOn?t.acc:t.dim;
    for(int d=-12;d<=12;d+=6){float y=mid-d*(EB-ET)/24;g.rect(76,y,742,d==0?1.500f:1,0,a(t.ink,d==0?.22f:.08f));g.text((d>0?"+":"")+d,60,y+7,18,0,t.dim,2);}
    float[] p=new float[2*(9*12+1)];int n=0;for(int i=0;i<9;i++)for(int j=0;j<12;j++){float k=j/12f,s=k*k*(3-2*k);p[n++]=ex(i)+78*k;p[n++]=mid-(eq[i]+(eq[i+1]-eq[i])*s)*(EB-ET)/24;}p[n++]=ex(9);p[n++]=mid-eq[9]*(EB-ET)/24;
    g.poly(p,n/2,a(c,.9f),3);
    for(int i=0;i<10;i++){float x=ex(i),y=mid-eq[i]*(EB-ET)/24;g.rect(x-1,ET,2,EB-ET,0,a(t.ink,.10f));g.rect(x-12,y-12,24,24,12,("eq"+i).equals(down)?t.acc:t.ink);g.text(BAND[i],x,476,21,0,t.dim,1);if(!lock)hit("eq"+i,x-39,ET-24,78,EB-ET+48);}
    g.text(eqNote,76,526,22,0,t.dim,0);
    float x=870;for(int i=0;i<6;i++){float bx=x+(i%2)*182,by=112+(i/2)*70;boolean on=prof==i;g.rect(bx,by,170,58,8,("pf"+i).equals(down)?t.surf2:on?t.ink:t.surf);g.text(PROF[i],bx+85,by+38,26,1,on?0xff0b0c0e:t.ink,1);hit("pf"+i,bx,by,170,58);}
    slider(g,t,"pre","Level",(pre>0?"+":"")+Math.round(pre)+" dB",x,346,352,(pre+12)/24,lock);slider(g,t,"bal","Balance",Math.abs(bal)<.5f?"Centre":(bal<0?"Left ":"Right ")+Math.abs(Math.round(bal)),x,424,352,(bal+10)/20,lock);
    button(g,t,"marques",null,"Marques DSP",null,x,488,170,56);button(g,t,"factoryeq",null,"Factory EQ",null,x+182,488,170,56);
  }
  private void slider(G g,Theme t,String id,String n,String v,float x,float y,float w,float f,boolean lock){g.text(n,x,y,24,0,t.dim,0);g.text(v,x+w,y,24,1,t.ink,2);g.rect(x,y+24,w,4,2,a(t.ink,.18f));float c=x+w/2,k=x+w*f;g.rect(Math.min(c,k),y+24,Math.abs(k-c),4,2,t.acc);g.rect(k-12,y+14,24,24,12,t.ink);if(!lock)hit(id,x-20,y-6,w+40,58);}
  private void toggle(G g,Theme t,String id,float x,float y,boolean on){g.rect(x,y,84,40,20,on?t.acc:t.surf2);g.rect(on?x+48:x+4,y+4,32,32,16,on?0xffffffff:t.dim);hit(id,x-16,y-24,170,88);}
  /** Starts or continues a drag on a slider. Returns true when the value changed. */
  public boolean drag(String id,float x,float y){
    if(id.startsWith("eq")&&id.length()==3){int i=id.charAt(2)-'0';float v=Math.round(((ET+EB)/2-y)*24/(EB-ET)*2)/2f;v=Math.max(-12,Math.min(12,v));if(v==eq[i])return false;eq[i]=v;if(prof<4)prof=-1;return true;}
    if(id.equals("pre")){float v=Math.round(Math.max(-12,Math.min(12,(x-870)/352*24-12)));if(v==pre)return false;pre=v;return true;}
    if(id.equals("bal")){float v=Math.round(Math.max(-10,Math.min(10,(x-870)/352*20-10)));if(v==bal)return false;bal=v;return true;}
    return false;}
  public static boolean drags(String id){return (id.startsWith("eq")&&id.length()==3)||id.equals("pre")||id.equals("bal");}
  public static float[] preset(int i){switch(i){case 1:return new float[]{-3,-2,-1,0,1.500f,3,3.500f,2.500f,1.500f,1};case 2:return new float[]{6,5.500f,4,1.500f,0,0,0,.5f,1,1};case 3:return new float[]{-6,-4,-1,1,2,2,1.500f,0,-1,-2};default:return new float[10];}}

  // ---------------------------------------------------------------- app library
  public List<App> visible(){List<App> o=new ArrayList<App>();String q=query.toLowerCase(Locale.ENGLISH);
    for(App p:apps){if(pick.length()>0||search){if(q.length()==0||p.label.toLowerCase(Locale.ENGLISH).contains(q))o.add(p);}else if(cat==0||(cat==1&&p.fav)||cat==p.cat+2)o.add(p);}return o;}
  public int pages(){return Math.max(1,(visible().size()+PER-1)/PER);}
  public void turn(int d){page=Math.max(0,Math.min(pages()-1,page+d));}
  private void library(G g,Theme t){
    List<App> l=visible();
    if(search){icon(g,SEEK,52,28,40,t.dim);g.text(query.length()==0?"Type an app's name":query,116,64,38,1,query.length()==0?t.dim:t.ink,0);g.text("Done",1216,62,30,1,a(t.acc,k("back")),2);hit("back",1090,0,190,100);
      for(int i=0;i<Math.min(6,l.size());i++)app(g,t,l.get(i),i,40+i*200,100,200,168);
      if(l.size()==0)g.text("No app matches",640,190,28,0,t.dim,1);
      String[] r={"QWERTYUIOP","ASDFGHJKL","ZXCVBNM<"};for(int j=0;j<3;j++){float kw=96,x0=640-r[j].length()*kw/2;for(int i=0;i<r[j].length();i++){char c=r[j].charAt(i);float x=x0+i*kw,y=292+j*86;String id="k"+c;g.rect(x+4,y,kw-8,76,8,id.equals(down)?t.surf2:t.surf);if(c=='<')icon(g,DEL,x+kw/2-19,y+19,38,t.ink);else g.text(""+c,x+kw/2,y+50,32,1,t.ink,1);hit(id,x,y-4,kw,86);}}
      return;}
    if(pick.length()>0)top(g,t,"Choose the app for "+pickName());
    else{top(g,t,"Apps");if(!stage.driving){icon(g,SEEK,1196,28,42,t.ink);hit("search",1150,0,130,92);}
      float x=250;for(int i=0;i<CATS.length;i++){boolean on=cat==i;float w=g.width(CATS[i],25,on?1:0);g.text(CATS[i],x,62,25,on?1:0,on?t.ink:t.dim,0);if(on)g.rect(x,80,w,3,1.500f,t.acc);hit("cat"+i,x-12,10,w+24,84);x+=w+27;}}
    if(l.size()==0){g.text(cat==1?"Hold any app to add it here":"Nothing in this group",640,300,30,0,t.dim,1);return;}
    if(page>=pages())page=pages()-1;
    for(int i=page*PER;i<Math.min(l.size(),(page+1)*PER);i++){int q=i-page*PER;app(g,t,l.get(i),i,40+(q%6)*200,104+(q/6)*149,200,149);}
    int n=pages();if(n>1)for(int i=0;i<n;i++)g.rect(640-n*13+i*26,562,i==page?18:7,7,3.500f,i==page?t.acc:t.surf2);
  }
  String pickName(){for(int i=0;i<DOCK.length;i++)if(DOCK[i].equals(pick))return DOCKN[i];return "Android Auto";}
  private void app(G g,Theme t,App p,int i,float x,float y,float w,float hh){String id="a"+i;float s=stock?84:90,ix=x+(w-s)/2;if(id.equals(down))g.rect(x+14,y,w-28,hh-8,10,t.surf);
    face(g,t,p,ix,y+(stock?10:6),s);if(p.fav)fill(g,STAR,ix+s-12,y+4,20,t.acc);g.text(fit(g,p.label,w-26,23,0),x+w/2,y+126,23,0,t.ink,1);hit(id,x,y,w,hh);}
  /** An app's picture: the City tile, or the app's own colours if that's switched off (or while tiles are still being made). */
  private void face(G g,Theme t,App p,float x,float y,float s){
    if(!stock&&p.art!=null){float q=s*1.11f,o=(q-s)/2;g.add(p.art,x-o,y-o,q,q,0xffffffff,1);if(p.led!=null)g.add(p.led,x-o,y-o,q,q,t.rim,1);return;}
    g.rect(x,y,s,s,s*.24f,t.surf2);if(p.icon!=null)g.image(p.icon,x+s/7,y+s/7,s*5/7,s*5/7,s/7,1);}
  private void sheet(G g,Theme t){hits.clear();hit("sheet_x",0,0,1280,h);g.rect(0,0,1280,h,0,0xb8000000);float x=400,y=180;g.rect(x,y,480,350,14,t.surf);face(g,t,sheet,x+28,y+24,72);g.text(fit(g,sheet.label,330,34,1),x+116,y+72,34,1,t.ink,0);
    String[] n={"Open",sheet.fav?"Remove from favourites":"Add to favourites","App info"};for(int i=0;i<3;i++){float yy=y+118+i*74;String id="sheet"+i;g.rect(x+24,yy,432,64,8,id.equals(down)?t.dim:t.surf2);g.text(n[i],x+240,yy+42,28,1,t.ink,1);hit(id,x+24,yy,432,70);}}

  // ---------------------------------------------------------------- control centre
  private void control(G g,Theme t){
    top(g,t,"Control Centre");
    for(int j=0;j<CCO.length;j++){int i=CCO[j];float y=102+j*50;boolean on=(sec==9?8:sec)==i;if(on)g.rect(44,y+8,3,34,1.500f,t.acc);g.text(CC[i],66,y+35,28,on?1:0,on?t.ink:t.dim,0);hit("sec"+i,30,y,270,50);}
    int n=Math.min(8,rows.size());float ph=n>7?57:n>6?64:74;tg=n>7?9:n>6?5:0;for(int i=0;i<n;i++)row(g,t,rows.get(i),i,340,106+i*ph+(ph-74)/2);
  }
  private void row(G g,Theme t,Row r,int i,float x,float y){
    float w=884,R=x+w;String id="r"+i;if(i>0)g.rect(x,y+tg*.8f,w,1.500f,0,t.line);if(id.equals(down)&&r.type!=2)g.rect(x-14,y+3,w+28,70,8,t.surf);
    int ink=r.ok?t.ink:t.dim;boolean sub=r.sub!=null&&r.sub.length()>0;boolean eight=tg>8;g.text(r.title,x,y+(sub?eight?35:34-tg*.2f:46),eight?26:28,1,ink,0);if(sub)g.text(fit(g,r.sub,r.type==0?620:560,eight?19:22,0),x,y+(eight?57.500f:61-tg*.9f),eight?19:22,0,t.dim,0);
    if(!r.ok){g.text("Needs the Mac step",R,y+45,24,0,t.warn,2);hit("locked",x,y,w,74);return;}
    if(r.type==0)g.text(r.value,R,y+46,27,1,ink,2);
    else if(r.type==1){boolean on=r.on;g.rect(R-84,y+17,84,40,20,on?t.acc:t.surf2);g.rect(on?R-36:R-80,y+21,32,32,16,on?0xffffffff:t.dim);hit(id,x,y,w,74);}
    else if(r.type==2){String m=id+"-",p=id+"+";g.rect(R-62,y+9,62,56,8,p.equals(down)?t.surf2:t.surf);g.text("+",R-31,y+48,34,1,t.ink,1);g.rect(R-290,y+9,62,56,8,m.equals(down)?t.surf2:t.surf);g.text("\u2013",R-259,y+47,34,1,t.ink,1);g.text(r.value,R-145,y+47,26,1,t.ink,1);hit(m,R-310,y,100,74);hit(p,R-90,y,110,74);}
    else if(r.type==3){g.text(r.value,R-40,y+46,25,0,t.dim,2);icon(g,GO,R-32,y+21,32,t.dim);hit(id,x,y,w,74);}
    else for(int j=0;j<4;j++){Theme q=Theme.ALL[j];float bx=R-624+j*157;boolean on=j==theme;g.rect(bx,y+9,149,56,8,on?t.surf2:t.surf);g.rect(bx+12,y+28,18,18,9,q.acc);g.text(j==2?"Touring":q.name,bx+38,y+45,22,on?1:0,on?t.ink:t.dim,0);hit("th"+j,bx,y,157,74);}
  }
}
