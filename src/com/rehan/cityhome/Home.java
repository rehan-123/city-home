package com.rehan.cityhome;
import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import java.text.SimpleDateFormat;
import java.util.*;

public class Home extends Activity {
  static final ComponentName FACTORY=new ComponentName("com.dofun.variety","com.dofun.overseasvariety.Launcher"),FACTORY2=new ComponentName("com.android.launcher","com.android.launcher2.Launcher");
  /** First installed app wins. A long press on any of these buttons lets the driver choose another. */
  static final Map<String,String[]> DEF=new HashMap<String,String[]>();
  static{DEF.put("link",new String[]{"com.zjinnova.zlink"});DEF.put("maps",new String[]{"com.google.android.apps.maps"});DEF.put("music",new String[]{"com.google.android.apps.youtube.music","com.tw.music"});DEF.put("radio",new String[]{"com.tw.radio"});DEF.put("phone",new String[]{"com.tw.bt"});
    DEF.put("local",new String[]{"com.tw.music"});DEF.put("marques",new String[]{"com.devmarques.dsp"});DEF.put("factoryeq",new String[]{"com.tw.eq"});}
  static final long AWAY=120000;static long hidden=0;
  final Ui ui=new Ui();final Handler hd=new Handler(Looper.getMainLooper());
  SharedPreferences pf;Screen v;Car stage;Dial dial;Reel reel;Scene scene;FrameLayout root;Cc cc;Ready ready;MediaSessionManager ms;MediaController mc;PlaybackState ps;
  boolean shown,listening,wxBusy,placeBusy,nightOn;long msgAt,wxTry,placeTry,moveAt,stillAt,arrived;double plat,plon;

  // ---- life cycle ----
  final Runnable tick=new Runnable(){public void run(){if(!shown)return;clock();progress();ride();sync();weather();where();if(ui.screen.equals("cc")&&ui.sec!=0&&ui.sec!=5)rows();if(ui.msg.length()>0&&SystemClock.uptimeMillis()-msgAt>2600)ui.msg="";if(!cover.on)v.invalidate();hd.postDelayed(this,1000-System.currentTimeMillis()%1000);}};
  final Runnable reload=new Runnable(){public void run(){loadApps();}};
  final BroadcastReceiver pk=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){hd.removeCallbacks(reload);if(!Ready.busy)hd.postDelayed(reload,700);}};
  final BroadcastReceiver pw=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){String a=i.getAction();
    hd.removeCallbacks(byeSoon);if(a.endsWith("ACC_ON")||a.endsWith("DO_WAKEUP"))carStart();
    // Cranking the engine drops the ignition signal for a moment, so wait before saying goodbye.
    if(a.endsWith("ACC_OFF"))hd.postDelayed(byeSoon,1200);else if(a.endsWith("DO_SLEEP")||a.endsWith("DO_SHUTDOWN"))bye();else if(a.endsWith("ACC_ON")||a.endsWith("DO_WAKEUP"))wake();else if(a.equals(Intent.ACTION_SCREEN_ON)&&ui.stage.bye>=0)wake();}};
  // ---- a phone on the cable: only looked at, for the Android Auto page ----
  final Auto auto2=new Auto();
  final BroadcastReceiver ub=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){usb();}};
  void usb(){try{android.hardware.usb.UsbManager m=(android.hardware.usb.UsbManager)getSystemService(USB_SERVICE);boolean p=false,l=false;String n="";
      for(android.hardware.usb.UsbDevice d:m.getDeviceList().values()){if(Auto.accessory(d.getVendorId(),d.getProductId())){l=true;continue;}boolean mtp=false;for(int i=0;i<d.getInterfaceCount();i++)if(d.getInterface(i).getInterfaceClass()==6)mtp=true;if(Auto.maker(d.getVendorId())||mtp){p=true;String q=d.getProductName();n=q==null?"":q.trim();if(n.length()>22)n=n.substring(0,22);}}
      String s=auto2.look(p,l,n,SystemClock.elapsedRealtime());if(s!=null)Log2.add(this,s);}catch(Throwable t){}}
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);pf=getSharedPreferences("city",0);Ride.load(this);
    // Safety net: two crashes within a minute hand the screen back to the factory launcher.
    final Thread.UncaughtExceptionHandler old=Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler(){public void uncaughtException(Thread t,Throwable e){long now=System.currentTimeMillis(),last=pf.getLong("crash",0);
      pf.edit().putLong("crash",now).putBoolean("bail",Math.abs(now-last)<60000).commit();if(old!=null)old.uncaughtException(t,e);}});
    if(pf.getBoolean("bail",false)){pf.edit().remove("bail").remove("crash").commit();if(factory()){finish();return;}}
    // From the back: the film of the car, its still pictures, the live map (with a hole for the parked car), the speed, everything else.
    root=new FrameLayout(this);root.setBackgroundColor(0xff000000);reel=new Reel(this);stage=new Car(this);scene=new Scene(this);scene.setAlpha(Scene.HIDDEN);dial=new Dial(this);v=new Screen(this);for(View q:new View[]{reel,stage,scene,dial,v})root.addView(q,new FrameLayout.LayoutParams(-1,-1));cc=new Cc(this);ready=new Ready(this);cc.lighten();load();setContentView(root);bars();
    ms=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
    IntentFilter uf=new IntentFilter("android.hardware.usb.action.USB_DEVICE_ATTACHED");uf.addAction("android.hardware.usb.action.USB_DEVICE_DETACHED");registerReceiver(ub,uf);usb();
    IntentFilter f=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addDataScheme("package");registerReceiver(pk,f);registerReceiver(pw,Log2.filter());
    watch();art();lastCover();loadApps();sound(this);if(SystemClock.elapsedRealtime()<300000||!pf.contains("setup55"))carStart();
  }
  void load(){ui.look(Math.max(0,Math.min(2,pf.getInt("look",1))));ui.accent=Math.max(0,Math.min(3,pf.getInt("accent",0)));ui.theme=Math.max(0,Math.min(3,pf.getInt("theme",0)));nightOn=pf.getBoolean("night",false);ui.stock=pf.getBoolean("stock",false);ui.home=pf.getString("home","");ui.work=pf.getString("work","");
    ui.eqOn=pf.getBoolean("eqOn",false);ui.prof=pf.getInt("prof",0);ui.pre=pf.getFloat("pre",0);ui.bal=pf.getFloat("bal",0);for(int i=0;i<10;i++)ui.eq[i]=pf.getFloat("eq"+i,0);theme();}
  @Override protected void onDestroy(){super.onDestroy();if(v!=null){unregisterReceiver(pk);unregisterReceiver(pw);unregisterReceiver(ub);unwatch();scene.end();}}
  @Override public void onTrimMemory(int l){super.onTrimMemory(l);if(v==null||shown||!(l>=TRIM_MEMORY_BACKGROUND||l==TRIM_MEMORY_RUNNING_LOW||l==TRIM_MEMORY_RUNNING_CRITICAL))return;scene.end();if(bare)return;
    // Another app needs the room, so the pictures go too. They are read again when this screen comes back.
    bare=true;loads++;ui.stage.set(new HashMap<String,Stage.Pic>());ui.stage.lit=null;ui.stage.wall=null;ui.apps=new ArrayList<Ui.App>();madeOf.clear();tiles.clear();}
  private boolean bare;
  @Override protected void onStart(){super.onStart();if(v==null)return;ready.told();boolean fresh=hidden==0||SystemClock.elapsedRealtime()-hidden>AWAY;shown=true;Ride.home=true;if(bare){bare=false;art();loadApps();}
    Ride.onFix=new Runnable(){public void run(){ride();}};Ears.onTurn=new Runnable(){public void run(){turns();}};turns();if(gps())Ride.start(this);double[] q=Ride.last(this);if(q!=null)scene.rest(q[0],q[1],(float)q[2]);mapOn.run();
    if(ui.stage.bye>=0){ui.stage.bye=-1;ui.stage.byeFilm=false;fresh=true;}if(fresh)arrive();ride();listen();hd.removeCallbacks(tick);tick.run();}
  @Override protected void onStop(){super.onStop();if(v==null)return;shown=false;hidden=SystemClock.elapsedRealtime();Ride.home=false;Ride.onFix=null;Ears.onTurn=null;ui.stage.demo=false;hd.removeCallbacks(mapOn);scene.stop();hd.removeCallbacks(tick);hd.removeCallbacks(auto);hd.removeCallbacks(byeSoon);endFilm();
    if(listening){ms.removeOnActiveSessionsChangedListener(sl);listening=false;}if(mc!=null){mc.unregisterCallback(cb);mc=null;}}
  // The video decoder is only ours while the home screen is in front: other apps may need it.
  @Override protected void onResume(){super.onResume();if(v==null)return;if(!ui.stage.film&&!reel.running())reel.play(moving()?Cut.DRIVE:Cut.PARK);if((ui.stage.film||loop())&&(ui.stage.film||!moving()||!scene.ok()))reel.on();back=SystemClock.uptimeMillis();mapOn.run();sync();}
  /** When this screen last came to the front: the map gets a moment to appear before the film is started instead of it. */ private long back;
  @Override protected void onPause(){super.onPause();if(v!=null){reel.off();hd.removeCallbacks(mapOn);scene.stop();}}
  @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f&&v!=null){bars();if(!listening&&shown)listen();}}
  @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if(v!=null&&ready.told()){ui.go("cc");ui.sec=8;rows();return;}home();}
  @Override public void onBackPressed(){if(ui.stage.film)endFilm();else if(ui.sheet!=null)ui.sheet=null;else home();if(v!=null)v.invalidate();}
  void home(){ui.go("home");if(v!=null){stage.kick();v.invalidate();}}
  void bars(){root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);}
  void say(String s){ui.msg=s;msgAt=SystemClock.uptimeMillis();v.invalidate();}
  boolean factory(){for(ComponentName c:new ComponentName[]{FACTORY,FACTORY2})try{startActivity(new Intent(Intent.ACTION_MAIN).setComponent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return true;}catch(Exception e){}return false;}

  // ---- the reverse camera ----
  // The factory shows it in a window over this screen, and Android doesn't report that to the screen below. So the moment any camera opens,
  // everything that moves here stops and the video hardware is handed back. City Home only listens; it sends nothing to the camera app.
  final Cover cover=new Cover();private boolean still;private Object cams;
  final BroadcastReceiver rv=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){cover.bar(!i.getAction().endsWith("EXIT_FRONT")&&i.getBooleanExtra("hideStatusBar",false),SystemClock.uptimeMillis());covered();}};
  final Runnable look=new Runnable(){public void run(){covered();}};
  void covered(){long n=SystemClock.uptimeMillis();boolean on=cover.look(n);hd.removeCallbacks(look);long w=cover.next(n);if(w>=0)hd.postDelayed(look,w);if(on==still||v==null)return;still=on;
    if(on){if(ui.stage.film)endFilm();ui.stage.demo=false;reel.off();hd.removeCallbacks(mapOn);scene.stop();}else if(shown){back=n;mapOn.run();if(ui.stage.bye<0&&loop()&&(!moving()||!scene.ok())){reel.play(moving()?Cut.DRIVE:Cut.PARK);reel.on();}sync();stage.kick();v.invalidate();}
    Log2.add(this,on?"camera open, City Home still":"camera closed, City Home moving");}
  void watch(){try{final android.hardware.camera2.CameraManager m=(android.hardware.camera2.CameraManager)getSystemService(CAMERA_SERVICE);android.hardware.camera2.CameraManager.AvailabilityCallback c=new android.hardware.camera2.CameraManager.AvailabilityCallback(){
        @Override public void onCameraUnavailable(String id){cover.camera(id,true,SystemClock.uptimeMillis());covered();}@Override public void onCameraAvailable(String id){cover.camera(id,false,SystemClock.uptimeMillis());covered();}};m.registerAvailabilityCallback(c,hd);cams=c;}catch(Throwable t){}
    IntentFilter f=new IntentFilter("com.android.systemui.SUPER_STATUS");f.addAction("com.tw.reverse.EXIT_FRONT");registerReceiver(rv,f);}
  void unwatch(){try{unregisterReceiver(rv);}catch(Throwable t){}try{if(cams!=null)((android.hardware.camera2.CameraManager)getSystemService(CAMERA_SERVICE)).unregisterAvailabilityCallback((android.hardware.camera2.CameraManager.AvailabilityCallback)cams);}catch(Throwable t){}}

  // ---- ignition: arrival and goodbye ----
  final Runnable auto=new Runnable(){public void run(){if(!shown)return;if(cover.on){hd.postDelayed(this,3000);return;}int o=pf.getInt("open",0);if(pf.getBoolean("resume",false)&&!ui.playing)key(KeyEvent.KEYCODE_MEDIA_PLAY);if(o==1)openSlot("maps");else if(o==2&&(pf.contains("slot_link")||getPackageManager().getLaunchIntentForPackage(Ready.LINK)!=null))openSlot("link");}};
  final Begin begin=new Begin();
  void carStart(){long n=SystemClock.elapsedRealtime();if(begin.car(n))ready.start();if(shown&&ui.stage.bye<0&&begin.take(n)){hd.removeCallbacks(auto);hd.postDelayed(auto,9000);}}
  /** The first time this version opens, the set-up page comes up by itself, if the car is parked. */
  boolean first(){if(pf.contains("setup55")||moving())return false;pf.edit().putBoolean("setup55",true).apply();begin.take(0);ui.go("cc");ui.sec=8;rows();hello();return true;}
  final Runnable byeSoon=new Runnable(){public void run(){bye();}},byeOver=new Runnable(){public void run(){if(shown&&ui.stage.bye>=0)hello();}};
  void arrive(){long now=SystemClock.elapsedRealtime();boolean again=arrived>0&&now-arrived<30000;arrived=now;ui.go("home");ui.enter=1;if(again){if(!ui.stage.film)hello();return;}boolean moving=Ride.kmh>=5&&Ride.at>0;if(first())return;if(pf.getBoolean("intro",true)&&!moving)film(false);else hello();hd.removeCallbacks(auto);if(begin.take(now))hd.postDelayed(auto,9000);}
  /** Brings the parked car up out of the dark: with the film if it's running, with the stills if not. */
  void hello(){Stage s=ui.stage;s.byeFilm=false;if(s.reel){s.bye=-1;s.up=0;s.lights=1;cutTo(moving()?Cut.LEAVE:Cut.WAKE);}else{s.arrive();reel.play(moving()?Cut.DRIVE:Cut.WAKE);}stage.kick();v.invalidate();}
  final Runnable filmLate=new Runnable(){public void run(){if(ui.stage.film&&ui.stage.seg!=Cut.INTRO)endFilm();}},filmCap=new Runnable(){public void run(){endFilm();}};
  void film(boolean asked){Stage s=ui.stage;if(s.film||cover.on)return;if(asked&&s.driving){say("Available when parked");return;}ui.go("home");ui.enter=1;if(!reel.usable()){s.arrive();stage.kick();if(asked)say("The stereo couldn't play the film");return;}
    s.up=0;s.lights=1;s.byeFilm=false;s.film=true;reel.setVisibility(View.VISIBLE);filmAt=SystemClock.uptimeMillis();v.setVisibility(View.INVISIBLE);dial.setVisibility(View.INVISIBLE);reel.hold=false;place(true,0);reel.play(Cut.INTRO);reel.on();hd.postDelayed(filmLate,3000);hd.postDelayed(filmCap,12000);stage.kick();}
  void endFilm(){Stage s=ui.stage;if(!s.film)return;s.film=false;hd.removeCallbacks(filmLate);hd.removeCallbacks(filmCap);v.setVisibility(View.VISIBLE);dial.setVisibility(View.VISIBLE);s.up=0;s.lights=1;s.bye=-1;
    if(!s.reel){s.arrive();reel.play(moving()?Cut.DRIVE:Cut.PARK);}else if(s.seg==Cut.INTRO)cutTo(moving()?Cut.LEAVE:Cut.WAKE);if(!loop())reel.off();stage.kick();v.invalidate();}

  // ---- which look ----
  /** The looping film of the car, and the live map: only in the car look, and only if switched on. */
  boolean loop(){return ui.look()==2&&pf.getBoolean("reel",true);}boolean plot(){return ui.look()==2&&pf.getBoolean("map",true);}
  /** The light line's own picture, for the look in between. Made once, and again when its colour changes. */
  void lineArt(){if(!ui.mid){ui.stage.lit=null;return;}final int c=Ui.ACCENT[ui.accent],my=loads2;new Thread(){public void run(){try{final Bitmap b=Bitmap.createBitmap(1280,(int)Stage.LH,Bitmap.Config.ARGB_8888);Droid d=new Droid(Home.this);d.c=new Canvas(b);d.c.translate(0,-Stage.LY);Stage.line(d,c);hd.post(new Runnable(){public void run(){if(my!=loads2||c!=Ui.ACCENT[ui.accent])return;ui.stage.lit=b;stage.kick();}});}catch(Throwable t){}}}.start();}
  /** The picture behind everything. Only the chosen one is in memory. For the song's colour a small one is enough, because it is all soft light. */
  static final String[] WALLS={null,"showroom","city","dusk","showroom"};private int walls;
  void wallArt(){final int w=Math.max(0,Math.min(4,pf.getInt("wall",2))),my=++walls;if(ui.look()==2||w==0){ui.stage.wall=null;stage.kick();v.invalidate();return;}final Object cov=w==4?ui.blur:null;new Thread(){public void run(){try{Bitmap b=file("walls/"+WALLS[w]+".jpg");if(cov!=null){int W=320,H=180;Bitmap q=Bitmap.createScaledBitmap(b,W,H,true).copy(Bitmap.Config.ARGB_8888,true),c=Bitmap.createScaledBitmap(Bitmap.createScaledBitmap((Bitmap)cov,6,4,true),W,H,true);int[] x=new int[W*H],y=new int[W*H];q.getPixels(x,0,W,0,0,W,H);c.getPixels(y,0,W,0,0,W,H);Tint.room(x,y);q.setPixels(x,0,W,0,0,W,H);b=q;}
        final Bitmap o=b;hd.post(new Runnable(){public void run(){if(my!=walls)return;ui.stage.wall=o;stage.kick();v.invalidate();}});}catch(Throwable t){}}}.start();}
  void colour(int n){ui.accent=n;pf.edit().putInt("accent",n).apply();lineArt();stage.kick();v.invalidate();}
  void lookSwitch(int dir){ui.look((ui.look()+dir+3)%3);pf.edit().putInt("look",ui.look()).apply();loads2++;ui.stage.lit=null;ui.stage.set(new HashMap<String,Stage.Pic>());ui.pic.clear();art();theme();if(loop())reelSwitch();else reel.off();mapSwitch();stage.kick();v.invalidate();}
  private volatile int loads2;

  // ---- the film of the car ----
  int cutting=-1;
  boolean moving(){return ui.stage.driving||ui.stage.demo;}
  /** Puts the film full size on the screen, or a little smaller and to the left where the parked car lives. */
  void place(boolean wide,int ms){ui.stage.wide=wide;float w=root.getWidth(),h=root.getHeight();if(w==0){w=1280;h=720;}float k=w/1280f,c=wide?1:Pilot.SC,x=wide?0:(640*(1-Pilot.SC)+Pilot.TX)*k,y=wide?0:(360*(1-Pilot.SC)+Pilot.TY)*k;reel.setPivotX(0);reel.setPivotY(0);reel.animate().cancel();if(ms==0){reel.setScaleX(c);reel.setScaleY(c);reel.setTranslationX(x);reel.setTranslationY(y);}else reel.animate().scaleX(c).scaleY(c).translationX(x).translationY(y).setDuration(ms).start();}
  /** The map fills the screen and the film behind it can't be seen. */
  boolean covers(){return moving()&&scene.up()&&plot()&&ui.stage.bye<0;}
  /** The player reports which clip is on the glass; -1 when it has stopped. */
  void clip(int k){Stage s=ui.stage;int was=s.seg;if(k>=0)place(k==Cut.INTRO||k==Cut.DIVE||k==Cut.BYE,k==Cut.DIVE?900:was==Cut.DIVE&&k==Cut.PARK?700:0);s.reel=k>=0;s.seg=k;for(View q:new View[]{v,dial})q.animate().alpha(k==Cut.DIVE?0:1).setDuration(k==Cut.DIVE?350:600).start();if(s.film&&((k>=0&&k!=Cut.INTRO&&(was==Cut.INTRO||was<0))||(k<0&&!reel.usable())))endFilm();if(k>=0&&reel.shown>=60)s.trim();sync();stage.kick();}
  /** Dissolves from whatever is showing into another clip. */
  void cutTo(int k){Stage s=ui.stage;Bitmap b=null;if(s.live>.02f&&!reel.hold&&reel.isAvailable())try{b=reel.getBitmap(1280,720);}catch(Throwable t){}s.dissolve(b,k);reel.play(k);stage.kick();}
  /** Keeps the film in step with the car: which way round it is, how fast the road runs, and still whenever it can't be seen. */
  final Runnable soon=new Runnable(){public void run(){if(shown)sync();}};
  private float mapShows=0;
  void sync(){if(cover.on)return;Stage s=ui.stage;boolean m=moving();boolean loop=loop(),plot=plot();s.easy=!loop&&!plot;int lay=plot?View.VISIBLE:View.GONE;if(scene.getVisibility()!=lay)scene.setVisibility(lay);int see=ui.h<600||(!loop&&!s.film&&!s.byeFilm&&!reel.running())?View.INVISIBLE:View.VISIBLE;if(reel.getVisibility()!=see)reel.setVisibility(see);reel.moving=m;reel.rate=s.rate();reel.hold=!ui.isHome()||ui.h<600||s.bye>(s.byeFilm?3.2f:1);
    // The map: behind the home and Maps screens, but never over the start-up film, the goodbye or the close-up.
    boolean plan=ui.screen.equals("maps"),here=shown&&ui.h>=600&&(ui.isHome()||plan)&&scene.ok(),full=!plan&&(s.film||s.bye>=0||(s.reel&&(s.seg==Cut.DIVE||s.seg==Cut.INTRO)));
    scene.warm=full;scene.cutOut=!m&&ui.isHome();scene.tour=s.demo;scene.tourKmh=s.shown;scene.brake=s.brake>.4f;scene.acc=ui.t().acc;scene.sky=ui.media&&ui.playing?ui.tint:0;scene.card=ui.turn!=null;
    int mode=!here?Scene.OFF:plan?Scene.PLAN:m?Scene.DRIVE:Scene.PARK;if(scene.mode!=mode){scene.mode=mode;scene.poke();}
    boolean map=here&&!full&&scene.up();s.front=map&&!plan;if(map!=ui.map){ui.map=map;v.invalidate();}float want=map?1:0;if(want!=mapShows){mapShows=want;scene.animate().alpha(Math.max(want,Scene.HIDDEN)).setStartDelay(want>0&&s.reel&&s.seg==Cut.WAKE?900:0).setDuration(want>0?800:s.film?0:280).start();}if(!scene.road.equals(ui.road)){ui.road=scene.road;v.invalidate();}
    if(covers()&&!s.film){cutting=-1;if(s.drive>=1&&mapShows>0&&reel.running())reel.off();return;}
    if(!s.film&&s.bye<0&&(!m||SystemClock.uptimeMillis()-back>3000)&&shown&&!reel.running()&&reel.usable()&&loop()&&ui.h>=600&&hasWindowFocus()&&ui.isHome()&&reel.isAvailable()){reel.play(m?Cut.DRIVE:Cut.PARK);reel.on();}
    if(!s.reel||s.film){cutting=-1;return;}int c=Cut.cut(s.seg,m);if(c<0)cutting=-1;else if(c!=cutting){cutting=c;cutTo(reel.hold?(m?Cut.DRIVE:Cut.PARK):c);}}
  /** The first seconds of the start-up film have the stereo to themselves; the map starts after them. */
  final Runnable mapOn=new Runnable(){public void run(){hd.removeCallbacks(this);if(!shown)return;long n=SystemClock.uptimeMillis();if(ui.stage.film&&n-filmAt<3000)hd.postDelayed(this,3000-(n-filmAt));else scene.start();}};long filmAt;
  void mapSwitch(){if(plot()){scene.fails=0;scene.start();}else{scene.stop();scene.end();}sync();stage.kick();}
  void mapDelete(){final java.io.File d=new java.io.File(getFilesDir(),"map");scene.end();new Thread(){public void run(){java.io.File[] l=d.listFiles();if(l!=null)for(java.io.File f:l)f.delete();hd.post(new Runnable(){public void run(){say("Saved map deleted");if(shown)scene.start();if(ui.screen.equals("cc"))rows();}});}}.start();}
  void turns(){boolean on=pf.getBoolean("turns",false)&&Ears.turn!=null&&SystemClock.elapsedRealtime()-Ears.turnAt<600000;ui.turn=on?Ears.turn:null;ui.turnPic=on?Ears.pic:null;if(v!=null)v.invalidate();}
  void reelSwitch(){if(loop()){reel.fails=0;reel.play(moving()?Cut.DRIVE:Cut.PARK);reel.on();}else reel.off();}
  void bye(){if(!shown||cover.on||ui.stage.bye>=0||!pf.getBoolean("bye",true)||(Ride.kmh>=3&&ui.stage.fix))return;endFilm();if(!ui.isHome()){ui.go("home");ui.enter=1;}ui.stage.demo=false;ui.stage.bye=0;if(ui.stage.reel){ui.stage.byeFilm=true;reel.hold=false;cutTo(Cut.BYE);}else if(reel.usable()&&loop()){ui.stage.byeFilm=true;reel.hold=false;reel.play(Cut.BYE);reel.on();}stage.kick();v.invalidate();hd.removeCallbacks(byeOver);hd.postDelayed(byeOver,8000);}
  void wake(){hd.removeCallbacks(byeOver);if(!shown)return;if(ui.stage.bye>=0){ui.stage.bye=-1;ui.stage.byeFilm=false;arrive();}v.invalidate();}

  // ---- time, theme, speed, weather, place ----
  static boolean dark(){int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);return h>=19||h<6;}
  void theme(){ui.theme=pf.getBoolean("nightTheme",false)&&dark()?1:Math.max(0,Math.min(3,pf.getInt("theme",0)));if(stage!=null)stage.kick();}
  void clock(){Date d=new Date();ui.time=new SimpleDateFormat(android.text.format.DateFormat.is24HourFormat(this)?"HH:mm":"h:mm",Locale.ENGLISH).format(d);ui.date=new SimpleDateFormat("EEEE, d MMMM",Locale.ENGLISH).format(d);
    boolean n=nightOn||(pf.getBoolean("autodim",true)&&dark());WindowManager.LayoutParams p=getWindow().getAttributes();float b=n?(nightOn?.25f:.55f):WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;if(p.screenBrightness!=b){p.screenBrightness=b;getWindow().setAttributes(p);}ui.night=nightOn;ui.dark=dark();int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);scene.day=h>=7&&h<18;if(pf.getBoolean("nightTheme",false))theme();}
  boolean gps(){return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
  @Override public void onRequestPermissionsResult(int q,String[] p,int[] r){if(gps()&&shown)Ride.start(this);ride();}
  private long told,took;private float kmhWas;private double tripWas;
  void ride(){Stage s=ui.stage;long now=SystemClock.elapsedRealtime();s.fix=Ride.at>0&&now-Ride.at<4000;s.speed=s.fix?Ride.kmh*(1+pf.getInt("trim",0)/100f):0;
    if(!s.fix)s.braking=false;else if(Ride.took!=took){float dt=(Ride.took-took)/1000f;s.braking=dt>.2f&&dt<3&&(Ride.kmh-kmhWas)/3.6f/dt<-.9f;took=Ride.took;kmhWas=Ride.kmh;}
    if(s.fix&&Ride.kmh>=6){if(moveAt==0)moveAt=now;stillAt=0;}else if(s.fix&&Ride.kmh<2){moveAt=0;if(stillAt==0)stillAt=now;}else if(!s.fix){moveAt=0;if(stillAt==0)stillAt=now;}
    boolean was=s.driving;if(moveAt>0&&now-moveAt>1500)s.driving=pf.getBoolean("drive",true);if(stillAt>0&&now-stillAt>(s.fix?8000:60000))s.driving=false;if(!pf.getBoolean("drive",true))s.driving=false;
    if(s.driving){s.demo=false;if(s.bye>=0)s.bye=-1;if(!was){endFilm();if(ui.screen.equals("cc")||ui.search)ui.go("home");}}
    ui.head=Ride.turned?new String[]{"N","NE","E","SE","S","SW","W","NW"}[Math.round(((Ride.bearing%360)+360)%360/45)%8]:"";ui.alt=s.fix&&Ride.high?""+Math.round(Ride.alt):"";
    if(s.fix&&Ride.at!=told){told=Ride.at;scene.fix(Ride.lat,Ride.lon,Ride.bearing,Ride.turned,Ride.kmh,Ride.acc,Ride.took);if(Ride.trip.metres<tripWas)scene.forget();tripWas=Ride.trip.metres;}
    Trip t=Ride.trip;float km=(float)(t.metres/1000);ui.dist=String.format(Locale.US,km<100?"%.1f":"%.0f",km);long m=t.movingMs/60000;ui.dur2=m/60+":"+(m%60<10?"0":"")+m%60;ui.avg=""+Math.round(t.avg());if(was!=s.driving)sync();if(was!=s.driving||s.driving)stage.kick();}
  void weather(){if(ui.line)return;String c=pf.getString("wx3",null);long at=pf.getLong("wxAt",0),now=System.currentTimeMillis();
    if(c!=null&&Math.abs(now-at)<3*3600000L){String[] q=c.split("\\|");ui.temp=q[0]+"\u00b0";ui.wx=Integer.parseInt(q[1]);ui.sky=sky(ui.wx);}else ui.temp="";
    if(wxBusy||Ride.at==0||(c!=null&&Math.abs(now-at)<30*60000L)||(wxTry>0&&SystemClock.elapsedRealtime()-wxTry<120000))return;wxBusy=true;wxTry=SystemClock.elapsedRealtime();
    // Rounded to about 10 km, so the weather service never gets an exact position.
    final String u=String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&current=temperature_2m,weather_code",Ride.lat,Ride.lon);
    new Thread(){public void run(){try{java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL(u).openConnection();h.setConnectTimeout(8000);h.setReadTimeout(8000);Scanner q=new Scanner(h.getInputStream(),"UTF-8").useDelimiter("\\A");String b=q.hasNext()?q.next():"";q.close();h.disconnect();
        org.json.JSONObject j=new org.json.JSONObject(b).getJSONObject("current");pf.edit().putString("wx3",Math.round(j.getDouble("temperature_2m"))+"|"+j.getInt("weather_code")).putLong("wxAt",System.currentTimeMillis()).apply();}catch(Throwable t){}wxBusy=false;}}.start();}
  static String sky(int c){return c==0?"Clear":c<=2?"Partly cloudy":c==3?"Cloudy":c<=48?"Fog":c<=57?"Drizzle":c<=67?"Rain":c<=77?"Snow":c<=82?"Showers":c<=86?"Snow":"Storm";}
  void where(){if(ui.look()<2)return;long now=SystemClock.elapsedRealtime();if(placeBusy||Ride.at==0||(placeTry>0&&now-placeTry<(ui.place.length()>0?90000:30000)))return;if(ui.place.length()>0&&Trip.dist(plat,plon,Ride.lat,Ride.lon)<500)return;placeBusy=true;placeTry=now;final double la=Ride.lat,lo=Ride.lon;
    new Thread(){public void run(){String s="";try{List<android.location.Address> l=new android.location.Geocoder(Home.this,Locale.ENGLISH).getFromLocation(la,lo,1);if(l!=null&&l.size()>0){android.location.Address x=l.get(0);String p=x.getSubLocality(),q=x.getLocality();s=p!=null&&q!=null?p+", "+q:p!=null?p:q!=null?q:"";}}catch(Throwable t){}
      final String o=s;hd.post(new Runnable(){public void run(){if(o.length()>0){ui.place=o;plat=la;plon=lo;}placeBusy=false;}});}}.start();}

  // ---- now playing ----
  final MediaController.Callback cb=new MediaController.Callback(){@Override public void onMetadataChanged(MediaMetadata m){meta(m);v.invalidate();}@Override public void onPlaybackStateChanged(PlaybackState s){ps=s;progress();v.invalidate();}@Override public void onSessionDestroyed(){choose();}};
  final MediaSessionManager.OnActiveSessionsChangedListener sl=new MediaSessionManager.OnActiveSessionsChangedListener(){@Override public void onActiveSessionsChanged(List<MediaController> l){pick(l);v.invalidate();}};
  void listen(){try{ComponentName me=new ComponentName(this,Ears.class);List<MediaController> l=ms.getActiveSessions(me);if(!listening){ms.addOnActiveSessionsChangedListener(sl,me,hd);listening=true;}ui.access=true;pick(l);}catch(SecurityException e){ui.access=false;}}
  void choose(){try{pick(ms.getActiveSessions(new ComponentName(this,Ears.class)));}catch(SecurityException e){ui.access=false;}v.invalidate();}
  static boolean on(MediaController c){PlaybackState s=c.getPlaybackState();return s!=null&&s.getState()==PlaybackState.STATE_PLAYING;}
  void pick(List<MediaController> l){MediaController n=null;if(l!=null)for(MediaController c:l){if(on(c)){n=c;break;}if(n==null&&c.getMetadata()!=null)n=c;}
    if(mc!=null)mc.unregisterCallback(cb);mc=n;ui.source="";if(mc!=null){mc.registerCallback(cb,hd);try{ui.source=String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(mc.getPackageName(),0)));}catch(Exception e){}ps=mc.getPlaybackState();meta(mc.getMetadata());}else{ps=null;meta(null);}progress();}
  static String s(MediaMetadata m,String... k){for(String q:k){CharSequence c=m.getText(q);if(c!=null&&c.length()>0)return c.toString();}return "";}
  void meta(MediaMetadata m){ui.title=m==null?"":s(m,MediaMetadata.METADATA_KEY_TITLE,MediaMetadata.METADATA_KEY_DISPLAY_TITLE);ui.artist=m==null?"":s(m,MediaMetadata.METADATA_KEY_ARTIST,MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);ui.album=m==null?"":s(m,MediaMetadata.METADATA_KEY_ALBUM);ui.media=ui.title.length()>0;ui.dur=m==null?0:m.getLong(MediaMetadata.METADATA_KEY_DURATION);
    Bitmap b=null;if(m!=null)for(String k:new String[]{MediaMetadata.METADATA_KEY_ALBUM_ART,MediaMetadata.METADATA_KEY_ART,MediaMetadata.METADATA_KEY_DISPLAY_ICON})if(b==null)b=m.getBitmap(k);
    final int my=++covers;
    // Players often send the new title first and the cover a moment later: keep the old cover until then.
    if(b==null){if(!ui.media||ui.melt==null)bare();else hd.postDelayed(new Runnable(){public void run(){if(my==covers)bare();}},1800);return;}final Bitmap src=b;final String t1=ui.title,t2=ui.artist;
    // Preparing the cover takes a moment, so it happens in the background and the old one stays until then.
    new Thread(){public void run(){try{final Bitmap q=square(src,464),bl=Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(q,40,40,true),9,9,true),160,160,true);final int tint=tint(q);final Bitmap me=melt(q);
        hd.post(new Runnable(){public void run(){if(my!=covers)return;ui.art=q;ui.blur=bl;ui.melt=me;ui.tint=tint;if(pf.getInt("wall",2)==4)wallArt();if(v!=null)v.invalidate();if(t1.length()>0){ui.lastTitle=t1;ui.lastArtist=t2;ui.lastMelt=me;ui.lastArt=q;pf.edit().putString("lastTitle",t1).putString("lastArtist",t2).apply();}}});
        if(t1.length()>0&&my==covers){java.io.File f=new java.io.File(getFilesDir(),"last.new");java.io.FileOutputStream o=new java.io.FileOutputStream(f);try{q.compress(Bitmap.CompressFormat.JPEG,88,o);}finally{o.close();}f.renameTo(new java.io.File(getFilesDir(),"last.jpg"));}}catch(Throwable t){}}}.start();}
  volatile int covers;void bare(){ui.art=ui.blur=ui.melt=null;ui.tint=0;if(pf.getInt("wall",2)==4)wallArt();if(v!=null)v.invalidate();}
  static int tint(Bitmap q){Bitmap s=Bitmap.createScaledBitmap(q,48,48,true);int[] p=new int[48*48];s.getPixels(p,0,48,0,0,48,48);return Tint.glow(p);}
  static Bitmap melt(Bitmap q){int n=q.getWidth();int[] p=new int[n*n];q.getPixels(p,0,n,0,0,n,n);Tint.melt(p,n);return Bitmap.createBitmap(p,n,n,Bitmap.Config.ARGB_8888);}
  /** What was playing last time, shown until something plays again. */
  void lastCover(){ui.lastTitle=pf.getString("lastTitle","");ui.lastArtist=pf.getString("lastArtist","");if(ui.lastTitle.length()>0)new Thread(){public void run(){try{Bitmap b=BitmapFactory.decodeFile(new java.io.File(getFilesDir(),"last.jpg").getPath());if(b==null)return;final Bitmap sq=square(b,464),m=melt(sq);hd.post(new Runnable(){public void run(){if(ui.lastMelt==null)ui.lastMelt=m;if(ui.lastArt==null)ui.lastArt=sq;v.invalidate();}});}catch(Throwable t){}}}.start();}
  static Bitmap square(Bitmap b,int n){if(b.getConfig()!=null&&"HARDWARE".equals(b.getConfig().name()))b=b.copy(Bitmap.Config.ARGB_8888,false);int q=Math.min(b.getWidth(),b.getHeight());Bitmap o=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);int x=(b.getWidth()-q)/2,y=(b.getHeight()-q)/2;new Canvas(o).drawBitmap(b,new Rect(x,y,x+q,y+q),new Rect(0,0,n,n),new Paint(Paint.FILTER_BITMAP_FLAG));return o;}
  void progress(){ui.playing=ps!=null&&ps.getState()==PlaybackState.STATE_PLAYING;ui.pos=ps==null?0:ps.getPosition();if(ui.playing&&ps.getLastPositionUpdateTime()>0)ui.pos+=(long)((SystemClock.elapsedRealtime()-ps.getLastPositionUpdateTime())*ps.getPlaybackSpeed());}
  void key(int k){if(mc!=null){MediaController.TransportControls t=mc.getTransportControls();if(k==KeyEvent.KEYCODE_MEDIA_NEXT)t.skipToNext();else if(k==KeyEvent.KEYCODE_MEDIA_PREVIOUS)t.skipToPrevious();else if(k==KeyEvent.KEYCODE_MEDIA_PLAY||!ui.playing)t.play();else t.pause();return;}
    AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,k));a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,k));}

  // ---- sound ----
  /** Puts the saved equaliser back on the output, for example after the stereo wakes. */
  static void sound(Context c){SharedPreferences p=c.getSharedPreferences("city",0);float[] e=new float[10];for(int i=0;i<10;i++)e[i]=p.getFloat("eq"+i,0);if(p.getBoolean("eqOn",false))Dsp.apply(e,p.getFloat("pre",0),p.getFloat("bal",0),true);}
  void eq(boolean save){Dsp.apply(ui.eq,ui.pre,ui.bal,ui.eqOn);ui.eqNote=ui.eqOn?Dsp.note:"Off. The sound is exactly as the stereo makes it.";
    if(save){SharedPreferences.Editor e=pf.edit().putBoolean("eqOn",ui.eqOn).putInt("prof",ui.prof).putFloat("pre",ui.pre).putFloat("bal",ui.bal);for(int i=0;i<10;i++){e.putFloat("eq"+i,ui.eq[i]);if(ui.prof>=4)e.putFloat("mine"+ui.prof+"_"+i,ui.eq[i]);}if(ui.prof>=4)e.putFloat("mine"+ui.prof+"_p",ui.pre);e.apply();}}
  void profile(int i){ui.prof=i;if(i<4){ui.eq=Ui.preset(i);ui.pre=i==2?-4:0;}else{float[] e=new float[10];for(int j=0;j<10;j++)e[j]=pf.getFloat("mine"+i+"_"+j,0);ui.eq=e;ui.pre=pf.getFloat("mine"+i+"_p",0);}eq(true);}

  // ---- apps ----
  static int cat(ApplicationInfo a,String l){String s=(a.packageName+" "+l).toLowerCase(Locale.ENGLISH);
    if(s.matches(".*(reverse|carsetting|carassist|tpms|\\.keypad|steering|auxin|\\.dvr|360|devicefan|carmate|rightview).*"))return 3;if(s.matches(".*(\\.maps|waze|navi|gps|mappls|osmand).*"))return 0;if(s.matches(".*(tw\\.bt|whatsapp|telegram|dialer|contacts|messag|zlink|carplay|android auto|kdeconnect|diplay).*"))return 2;
    if(s.matches(".*(music|video|youtube|radio|player|spotify|gaana|saavn|wynk|equal|\\.eq|dsp|soundamp|recorder|netflix|hotstar|poweramp|maxmpz).*"))return 1;if(s.matches(".*(settings|termux|shizuku|magisk|adb|wadb|root|debug|vending|packageinstaller|activitylauncher|bootanimation|launcher|variety|cpu).*"))return 5;
    try{int c=ApplicationInfo.class.getField("category").getInt(a);if(c==1||c==2)return 1;if(c==4)return 2;if(c==6)return 0;}catch(Throwable t){}return 4;}
  /** Which City icon suits a stereo or system app. Brands keep their own logo, turned to metal. */
  static final String[][] SETS={{"maps","apps.maps"},{"link","zjinnova.zlink"},{"radio","com.tw.radio"},{"phone","com.tw.bt","android.dialer"},{"music","com.tw.music"},{"video","com.tw.video"},{"sound","com.tw.eq","soundamplifier"},{"tune","dofun.carsetting"},{"settings","com.android.settings"},{"car","carassistant","tw.carchoose"},
    {"wheel","tw.keypad","steering"},{"files","twfileexplore","documentsui","filemanager","fileexplor"},{"store","dofun.market"},{"wx_cloud","weather"},{"jack","tw.auxin"},{"camera","tw.reverse","tw.rightview",".dvr","zt360","android.camera"},{"fan","devicefan"},{"power","bootanimation"},{"gps","gps.test","gpstest"},{"chip","cpu_z","tw.core"},{"shield","rootcheck","bug.report"},
    {"plug","usbdebug","standardadb","adbotg","adb_tools","usb_tethering",".wadb"},{"download","providers.downloads"},{"person","android.contacts"},{"calendar","android.calendar"},{"clock","deskclock"},{"calc","calculator"},{"gallery","gallery"},{"chat","android.mms"},{"mail","android.email"},{"globe","android.browser","com.tw.net"},{"apps","dofun.variety","android.launcher","activitylauncher"}};
  static String glyph(String pkg){pkg=pkg.toLowerCase(Locale.ENGLISH);for(String[] q:SETS)for(int i=1;i<q.length;i++)if(pkg.contains(q[i]))return q[0];return null;}
  final Map<String,Object> madeOf=Collections.synchronizedMap(new HashMap<String,Object>());volatile int loads;
  void loadApps(){final int my=++loads;new Thread(){public void run(){try{PackageManager pm=getPackageManager();final List<Ui.App> l=new ArrayList<Ui.App>(),todo=new ArrayList<Ui.App>();Set<String> fav=pf.getStringSet("fav",new HashSet<String>());
      for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){if(r.activityInfo.packageName.equals(getPackageName()))continue;Object ic=null;String n=r.activityInfo.packageName;try{n=String.valueOf(r.loadLabel(pm));if(n.equals("Settings")&&r.activityInfo.packageName.equals("com.dofun.carsetting"))n="Car settings";ic=icon(r.loadIcon(pm));}catch(Throwable t){}
        Ui.App x=new Ui.App(n,r.activityInfo.packageName,r.activityInfo.name,ic);x.cat=cat(r.activityInfo.applicationInfo,n);x.fav=fav.contains(x.pkg+"/"+x.cls);l.add(x);
        String q=glyph(x.pkg);if(q!=null){x.art=pics("t_"+q+"_k");x.led=pics("t_"+q+"_l");}else x.art=madeOf.get(x.pkg+"/"+x.cls);if(x.art==null&&ic!=null)todo.add(x);}
      Collections.sort(l,new Comparator<Ui.App>(){public int compare(Ui.App a,Ui.App b){return a.label.compareToIgnoreCase(b.label);}});
      hd.post(new Runnable(){public void run(){if(my!=loads)return;ui.apps=l;ui.turn(0);v.invalidate();}});
      // Everything else gets its own logo turned to metal, a few at a time so the stereo stays smooth.
      Bitmap base=(Bitmap)pics("t_tile_k");if(base==null)return;int n=base.getWidth();int[] tile=new int[n*n];base.getPixels(tile,0,n,0,0,n,n);android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
      for(final Ui.App x:todo){if(my!=loads)return;try{Bitmap b=Bitmap.createScaledBitmap((Bitmap)x.icon,n,n,true);int[] px=new int[n*n];b.getPixels(px,0,n,0,0,n,n);final Bitmap o=Bitmap.createBitmap(Metal.make(px,n,tile),n,n,Bitmap.Config.ARGB_8888);madeOf.put(x.pkg+"/"+x.cls,o);hd.post(new Runnable(){public void run(){x.art=o;if(ui.screen.equals("apps"))v.invalidate();}});}catch(Throwable t){}}
    }catch(Throwable t){}}}.start();}
  final Map<String,Object> tiles=Collections.synchronizedMap(new HashMap<String,Object>());
  Object pics(String n){Object o=tiles.get(n);if(o==null){o=file("icons/"+n+".jpg");if(o!=null)tiles.put(n,o);}return o;}
  static Bitmap icon(Drawable d){Bitmap b=Bitmap.createBitmap(132,132,Bitmap.Config.ARGB_8888);d.setBounds(0,0,132,132);d.draw(new Canvas(b));return b;}
  void open(ComponentName c){try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));}catch(Exception e){say("That app wouldn't open");}}
  void openSlot(String id){String c=pf.getString("slot_"+id,null);if(c!=null){open(ComponentName.unflattenFromString(c));return;}String[] d=DEF.get(id);if(d!=null)for(String p:d){Intent i=getPackageManager().getLaunchIntentForPackage(p);if(i!=null)try{startActivity(i);return;}catch(Exception e){}}
    if(id.equals("marques")||id.equals("factoryeq")||id.equals("local")){say("That app isn't installed");return;}choose(id);}
  void choose(String id){ui.go("apps");ui.pick=id;v.invalidate();}
  void view(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){say("No maps app could open that");}}
  void saved(String k){String p=k.equals("home")?ui.home:ui.work;if(p.length()==0)say("Hold to save where you are now");else view("google.navigation:q="+p);}
  void save(String k){if(!ui.stage.fix){say("Waiting for GPS");return;}String p=String.format(Locale.US,"%.5f,%.5f",Ride.lat,Ride.lon);pf.edit().putString(k,p).apply();if(k.equals("home"))ui.home=p;else ui.work=p;say((k.equals("home")?"Home":"Work")+" is saved here");}
  void rows(){ui.rows=cc.rows(ui.sec);v.invalidate();}

  static final List<String> DK=Arrays.asList(Ui.DOCK);
  void tap(String id,float x){
    if(ui.stage.reel&&ui.stage.seg==Cut.DIVE){cutTo(Cut.PARK);return;}if(id.length()==0)return;boolean drv=ui.stage.driving;
    if(id.length()==2&&id.charAt(0)=='c'&&id.charAt(1)>='0'&&id.charAt(1)<='3'){colour(id.charAt(1)-'0');return;}
    if(id.equals("wake"))hello();
    else if(ui.sheet!=null){Ui.App p=ui.sheet;ui.sheet=null;if(id.equals("sheet0"))open(new ComponentName(p.pkg,p.cls));else if(id.equals("sheet1")){p.fav=!p.fav;Set<String> s=new HashSet<String>();for(Ui.App q:ui.apps)if(q.fav)s.add(q.pkg+"/"+q.cls);pf.edit().putStringSet("fav",s).apply();say(p.fav?"Added to favourites":"Removed from favourites");}
      else if(id.equals("sheet2"))try{startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",Uri.parse("package:"+p.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){say("App info isn't available");}}
    else if((id.equals("maps")||id.equals("music"))&&ui.pick.length()==0)openSlot(id);   // straight into the app: one tap, not two
    else if(id.equals("now")||id.equals("plan"))ui.go(id.equals("now")?"music":"maps");
    else if(id.equals("radio")||id.equals("radio2"))openSlot("radio");else if(id.equals("link"))openSlot("link");
    else if(DK.contains(id)){if(ui.screen.equals(id)&&ui.pick.length()==0)home();else{ui.go(id);if(id.equals("sound"))ui.eqNote=ui.eqOn?Dsp.note:"Off. The sound is exactly as the stereo makes it.";}}
    else if(id.equals("back")){if(ui.search){ui.search=false;ui.query="";ui.page=0;}else home();}
    else if(id.equals("cc")){if(drv)say("Available when parked");else{ui.go("cc");rows();}}
    else if(id.equals("night")){nightOn=!nightOn;pf.edit().putBoolean("night",nightOn).apply();clock();stage.invalidate();}
    else if(id.equals("access"))cc.go("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
    else if(id.equals("play"))key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);else if(id.equals("next"))key(KeyEvent.KEYCODE_MEDIA_NEXT);else if(id.equals("prev"))key(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
    else if(id.equals("seek")){if(mc!=null&&ui.dur>0)mc.getTransportControls().seekTo((long)(Math.max(0,Math.min(1,(x-544)/660))*ui.dur));}
    else if(id.equals("musicapp")){Intent i=mc==null?null:getPackageManager().getLaunchIntentForPackage(mc.getPackageName());if(i!=null)try{startActivity(i);}catch(Exception e){openSlot("music");}else openSlot("music");}
    else if(id.equals("mapsapp"))openSlot("maps");else if(id.equals("phoneapp"))openSlot("phone");else if(id.equals("local")||id.equals("marques")||id.equals("factoryeq"))openSlot(id);else if(id.equals("btset"))cc.go(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);else if(id.equals("factoryapps"))factory();
    else if(id.equals("go_home"))saved("home");else if(id.equals("go_work"))saved("work");else if(id.equals("near_fuel"))view("geo:0,0?q=petrol+pump");else if(id.equals("near_park"))view("geo:0,0?q=parking");else if(id.equals("near_food"))view("geo:0,0?q=restaurant");
    else if(id.equals("car")){if(!gps())requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION},1);else if(ui.stage.demo){ui.stage.demo=false;}else if(drv&&ui.map){scene.zoom=(scene.zoom+1)%3;scene.poke();}else if(!drv&&ui.stage.reel){if(ui.stage.seg==Cut.PARK&&!nightOn)cutTo(Cut.DIVE);}else if(ui.mid)ui.stage.lights=0;else if(!drv&&ui.stage.sweepT<0)ui.stage.sweepT=0;stage.kick();}
    else if(id.equals("trip"))say("Hold to reset the trip");
    else if(id.equals("eq_on")){ui.eqOn=!ui.eqOn;eq(true);if(ui.screen.equals("cc"))rows();}
    else if(id.startsWith("pf"))profile(id.charAt(2)-'0');
    else if(id.startsWith("cat")){ui.cat=id.charAt(3)-'0';ui.page=0;}
    else if(id.equals("search")){ui.search=true;ui.query="";ui.page=0;}
    else if(id.startsWith("k")&&id.length()==2){char c=id.charAt(1);if(c=='<'){if(ui.query.length()>0)ui.query=ui.query.substring(0,ui.query.length()-1);}else if(ui.query.length()<18)ui.query+=c;}
    else if(id.startsWith("sec")){ui.sec=id.charAt(3)-'0';rows();}
    else if(id.startsWith("th")&&id.length()==3){pf.edit().putInt("theme",id.charAt(2)-'0').apply();theme();ui.stage.sweepT=0;if(pf.getBoolean("nightTheme",false)&&dark())say("Midnight stays on after dark. Turn that off in Automation.");}
    else if(id.equals("locked"))say("Run city-home.sh allow on the Mac to unlock this");
    else if(id.charAt(0)=='r'&&id.length()>=2&&Character.isDigit(id.charAt(1))){int i=id.charAt(1)-'0';if(i<ui.rows.size()){Ui.Row r=ui.rows.get(i);try{cc.act(r.id,id.endsWith("-")?-1:id.endsWith("+")?1:0);}catch(Throwable t){say("The stereo didn't allow that");}if(ui.screen.equals("cc")){rows();if(r.id.equals("wifi"))hd.postDelayed(new Runnable(){public void run(){if(ui.screen.equals("cc"))rows();}},1800);}}}
    else if(id.charAt(0)=='a'){int n=Integer.parseInt(id.substring(1));List<Ui.App> l=ui.visible();if(n<l.size()){Ui.App a=l.get(n);ComponentName c=new ComponentName(a.pkg,a.cls);if(ui.pick.length()>0){pf.edit().putString("slot_"+ui.pick,c.flattenToString()).apply();home();say("Saved: "+a.label);}else open(c);}}
    v.invalidate();if(ui.enter<1)v.slide();}
  void hold(String id){boolean drv=ui.stage.driving;
    if(id.equals("trip")){Ride.trip.reset();Ride.save(this);ride();say("Trip reset");}
    else if(id.equals("car")){if(!drv&&gps()&&ui.stage.speed<3){ui.stage.demoStart();stage.kick();hd.postDelayed(new Runnable(){public void run(){ui.stage.demo=false;stage.kick();}},23500);}}
    else if(id.equals("go_home"))save("home");else if(id.equals("go_work"))save("work");
    else if(drv)return;
    else if(id.equals("maps")||id.equals("music")||id.equals("radio")||id.equals("phone")||id.equals("link"))choose(id);else if(id.equals("mapsapp"))choose("maps");else if(id.equals("musicapp"))choose("music");else if(id.equals("phoneapp"))choose("phone");
    else if(id.charAt(0)=='a'&&id.length()>1&&Character.isDigit(id.charAt(1))&&ui.pick.length()==0){int n=Integer.parseInt(id.substring(1));List<Ui.App> l=ui.visible();if(n<l.size())ui.sheet=l.get(n);}
    v.invalidate();}

  // ---- artwork ----
  void art(){lineArt();wallArt();if(ui.line)return;final int my=loads2,look=ui.look();new Thread(){public void run(){
    try{final Map<String,Object> m=new HashMap<String,Object>();for(String f:getAssets().list("icons"))if(f.startsWith("f_")){Object o=file("icons/"+f);if(o!=null)m.put(f.substring(0,f.length()-4),o);}hd.post(new Runnable(){public void run(){if(my!=loads2)return;ui.pic.putAll(m);v.invalidate();}});}catch(Throwable t){}
    try{Scanner q=new Scanner(getAssets().open("car/boxes.txt"),"UTF-8").useDelimiter("\\A");final Map<String,Stage.Pic> m=new HashMap<String,Stage.Pic>();for(Map.Entry<String,float[]> e:Stage.boxes(q.next()).entrySet()){String n=e.getKey();boolean cut=n.startsWith("m_");if(look==1?!(cut||n.equals("f_lamps")||n.equals("r_lamps")||n.equals("r_brake")):cut||(!loop()&&(n.contains("_sw")||n.equals("r_go"))))continue;Object o=file("car/"+n+(cut?".png":".jpg"));if(o!=null)m.put(e.getKey(),new Stage.Pic(o,e.getValue()));if(e.getKey().equals("f_lamps"))done(m);}q.close();done(m);}catch(Throwable t){}}
    void done(final Map<String,Stage.Pic> m){final Map<String,Stage.Pic> c=new HashMap<String,Stage.Pic>(m);hd.post(new Runnable(){public void run(){if(my!=loads2)return;ui.stage.set(c);if(reel.shown>=60)ui.stage.trim();stage.kick();}});}}.start();}
  Bitmap file(String n){java.io.InputStream i=null;try{i=getAssets().open(n);return BitmapFactory.decodeStream(i);}catch(Throwable t){return null;}finally{try{if(i!=null)i.close();}catch(Exception e){}}}

  /** Draws the car, road and speed. Runs only while something moves; full rate if the stereo keeps up, half rate if not. */
  static final class Car extends View {
    final Home a;final Droid g;long last;boolean run,half;float ema=16;int frames,slow;float wasDrive=-1;
    final Runnable frame=new Runnable(){public void run(){run=false;if(!a.shown||a.cover.on){last=0;return;}long n=SystemClock.uptimeMillis();float dt=last==0?.016f:(n-last)/1000f;if(last>0&&dt<.2f){frames++;float e=half?33:16;if(dt*1000>e*1.7f)slow++;if(!half){ema+=(dt*1000-ema)*.06f;if(ema>23)half=true;}}
      Stage s=a.ui.stage;boolean more=s.step(dt);last=more?n:0;if(s.dirty&&!hid())invalidate();a.dial.touch(s);a.sync();if(s.up<1||s.drive!=wasDrive||(s.bye>=0&&s.bye<2.3f)){wasDrive=s.drive;a.v.invalidate();}if(more)go();}};
    Car(Home h){super(h);a=h;g=new Droid(h);}
    String report(){return frames==0?"not measured yet":frames+" frames, "+slow+" late ("+Math.round(100f*slow/frames)+"%), running at "+(half?"30":"60")+" fps";}
    void go(){if(!run&&!a.cover.on&&a.ui.isHome()&&a.ui.h>=600){run=true;if(half||a.ui.stage.drive>=1)postDelayed(frame,Math.max(1,31-(SystemClock.uptimeMillis()-last)));else postOnAnimation(frame);}}
    void kick(){invalidate();a.dial.invalidate();go();}
    boolean hid(){return a.ui.map&&a.ui.stage.drive>=1;}
    /** Only during the start-up film: a tap skips it. */
    @Override public boolean onTouchEvent(MotionEvent e){if(!a.ui.stage.film)return false;if(e.getActionMasked()==MotionEvent.ACTION_UP)a.endFilm();return true;}
    @Override protected void onDraw(Canvas c){if(!a.ui.isHome()||a.ui.h<600||getWidth()==0||hid())return;float k=getWidth()/1280f;c.save();c.scale(k,k);g.c=c;a.ui.stage.render(g,a.ui.t());c.restore();}
  }
  /** The speed, by itself, because it changes thirty times a second and the rest doesn't. */
  static final class Dial extends View {
    final Home a;final Droid g;float was=-1,wasDrive=-1;
    Dial(Home h){super(h);a=h;g=new Droid(h);}
    void touch(Stage s){if(Math.abs(s.shown-was)>.15f||s.drive!=wasDrive||(s.shown==0&&was!=0)||s.up<1||s.bye>=0){was=s.shown;wasDrive=s.drive;invalidate();}}
    @Override protected void onDraw(Canvas c){if(!a.ui.isHome()||a.ui.h<600||getWidth()==0)return;float k=getWidth()/1280f;c.save();c.scale(k,k);g.c=c;a.ui.stage.dial(g,a.ui.t());c.restore();}
  }
  /** Everything that is touched or read. */
  static final class Screen extends View {
    final Home a;final Droid g;float k=1,dx,dy;boolean held,moved;String grab="";long lastEq;
    final Runnable lp=new Runnable(){public void run(){held=true;String d=a.ui.down;a.ui.down="";a.hold(d);invalidate();}};
    final Runnable sl=new Runnable(){public void run(){a.ui.enter=Math.min(1,a.ui.enter+.1f);invalidate();if(a.ui.enter<1)postOnAnimation(this);}};
    Screen(Home h){super(h);a=h;g=new Droid(h);}
    void slide(){removeCallbacks(sl);postOnAnimation(sl);}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){k=w/1280f;a.ui.h=h/k;a.stage.kick();}
    @Override protected void onDraw(Canvas c){if(getWidth()==0)return;c.save();c.scale(k,k);g.c=c;a.ui.render(g);c.restore();a.hd.removeCallbacks(a.soon);a.hd.post(a.soon);if(a.ui.enter<1)slide();}
    @Override public boolean onTouchEvent(MotionEvent e){float x=e.getX()/k,y=e.getY()/k;Ui u=a.ui;
      switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:dx=x;dy=y;held=moved=false;u.down=u.at(x,y);grab=Ui.drags(u.down)?u.down:"";if(grab.length()>0){if(u.drag(grab,x,y))a.eq(false);}else postDelayed(lp,600);break;
        case MotionEvent.ACTION_MOVE:if(grab.length()>0){if(u.drag(grab,x,y)&&SystemClock.uptimeMillis()-lastEq>60){lastEq=SystemClock.uptimeMillis();a.eq(false);}}else if(!moved&&Math.hypot(x-dx,y-dy)>28){moved=true;removeCallbacks(lp);u.down="";}break;
        case MotionEvent.ACTION_CANCEL:removeCallbacks(lp);u.down="";if(grab.length()>0){grab="";a.eq(true);}break;
        case MotionEvent.ACTION_UP:removeCallbacks(lp);String d=u.down;u.down="";
          if(grab.length()>0){grab="";a.eq(true);}else if(!held){if(!moved)a.tap(d,x);else if(Math.abs(x-dx)>90&&Math.abs(x-dx)>Math.abs(y-dy)*1.5f){if(u.isHome()){if(x<dx)u.go("apps");}else if(u.screen.equals("apps")){if(x>dx&&u.page==0)a.home();else u.turn(x<dx?1:-1);}else if(x>dx)a.home();}}break;}
      invalidate();return true;}
  }
}
