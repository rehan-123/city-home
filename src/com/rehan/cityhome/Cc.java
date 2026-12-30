package com.rehan.cityhome;
import android.app.*;
import android.content.*;
import android.net.wifi.*;
import android.os.*;
import android.provider.Settings;
import java.io.*;
import java.util.*;
/** The Control Centre. Every row either changes something real, shows a real reading, or says that it is unavailable. */
final class Cc {
  static final String ICONS="rotate,alarm_clock,ime,cast,data_saver,managed_profile,nfc,hotspot,mute,headset,sync_active,sync_failing,tty,speakerphone";
  static final String[] AN={"window_animation_scale","transition_animation_scale","animator_duration_scale"};
  final Home a;final SharedPreferences pf;String net="Tap to test";
  Cc(Home h){a=h;pf=h.pf;}
  boolean secure(){return a.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")==0;}
  static volatile int pss;static long pssAt;
  /** Reading memory is slow, so it happens in the background every 20 seconds at most. */
  static void measure(){long n=SystemClock.elapsedRealtime();if(pssAt>0&&n-pssAt<20000)return;pssAt=n;new Thread(){public void run(){try{Debug.MemoryInfo d=new Debug.MemoryInfo();Debug.getMemoryInfo(d);pss=d.getTotalPss();}catch(Throwable t){}}}.start();}
  static Ui.Row r(String id,int t,String n,String s){return new Ui.Row(id,t,n,s);}
  static String gb(long b){return String.format(Locale.US,"%.1f GB",b/1073741824.0);}
  String global(String k){String v=Settings.Global.getString(a.getContentResolver(),k);return v==null?"":v;}
  /** Remembers the stereo's own value once, so "Restore stereo settings" can put it back. */
  void keep(String space,String k,String v){String id="orig_"+space+"_"+k;if(!pf.contains(id))pf.edit().putString(id,v==null?"\u0000":v).apply();}
  void setGlobal(String k,String v){keep("g",k,Settings.Global.getString(a.getContentResolver(),k));Settings.Global.putString(a.getContentResolver(),k,v);}
  void setSecure(String k,String v){keep("s",k,Settings.Secure.getString(a.getContentResolver(),k));Settings.Secure.putString(a.getContentResolver(),k,v);}
  int speed(){String v=global(AN[1]);float f=1;try{f=Float.parseFloat(v);}catch(Exception e){}return f<=0?0:f<1?1:2;}
  int bright(){return Math.round(Settings.System.getInt(a.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,255)*10/255f);}
  static String prop(String k){try{return String.valueOf(Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,k));}catch(Throwable t){return "";}}
  static String ip(){try{for(java.net.NetworkInterface n:Collections.list(java.net.NetworkInterface.getNetworkInterfaces()))for(java.net.InetAddress i:Collections.list(n.getInetAddresses()))if(!i.isLoopbackAddress()&&i instanceof java.net.Inet4Address)return i.getHostAddress();}catch(Throwable t){}return "";}

  List<Ui.Row> rows(int sec){List<Ui.Row> l=new ArrayList<Ui.Row>();boolean s=secure();Ui u=a.ui;
    if(sec==0){l.add(r("look",2,"Look",Ui.LOOKS[u.look()]).val(Ui.LOOK[u.look()]));if(u.look()<2)l.add(r("accent",2,"Colour","Of the light line and the lit icons").val(Ui.COLOUR[u.accent]));if(u.look()<2)l.add(r("wall",2,"Background","A still picture, so it costs almost nothing").val(Ui.WALL[pf.getInt("wall",2)]));if(u.look()==2)l.add(r("theme",4,"Theme","Changes straight away"));l.add(r("bright",2,"Brightness","Android's screen brightness").val(bright()*10+"%").ok(Settings.System.canWrite(a)));l.add(r("autodim",1,"Dim at night","City Home only, 7 pm to 6 am").on(pf.getBoolean("autodim",true)));
      l.add(r("icons2",1,"City icons","Off shows every app's own colours").on(!u.stock));if(u.look()==2)l.add(trim());if(hiding())l.add(r("dock",3,"Bring the dock back in apps","Without it, apps are drawn behind the knobs").ok(s));l.add(r("speed",2,"App animations","Faster makes every app feel quicker").val(new String[]{"Off","Fast","Normal"}[speed()]).ok(s));if(l.size()<8)l.add(r("film",3,"Watch the start-up film","").val("8 seconds"));}
    else if(sec==1){l.add(r("eq",1,"Equaliser",u.eqOn?Dsp.note:"Ten bands on the main output").on(u.eqOn));l.add(r("eqopen",3,"Adjust the sound","").val(u.prof>=0?Ui.PROF[u.prof]:"Custom"));l.add(r("factoryeq",3,"Factory EQ","Tone, balance and fader inside the stereo"));l.add(r("marques",3,"Marques DSP","Use one equaliser at a time"));
      l.add(r("i1",0,"Subwoofer level and crossover","The stereo has no control for these").val("On the bass tube"));l.add(r("i2",0,"Time alignment","Not possible with this stereo's output").val("Needs a DSP amplifier"));}
    else if(sec==2){ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);StatFs f=new StatFs(Environment.getDataDirectory().getPath());measure();
      l.add(r("i1",0,"Memory free","").val(gb(m.availMem)+" of "+gb(m.totalMem)));l.add(r("i2",0,"Storage free","").val(gb(f.getAvailableBytes())+" of "+gb(f.getTotalBytes())));l.add(r("i3",0,"City Home uses","").val(pss>0?pss/1024+" MB":"Measuring"));long up=SystemClock.elapsedRealtime()/60000;l.add(r("i4",0,"Running for","Includes sleep").val(up/60+" h "+up%60+" min"));
      l.add(r("apps",3,"Installed apps","Android's app list"));l.add(r("dev",3,"Developer options",""));}
    else if(sec==3){WifiManager w=(WifiManager)a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);boolean on=w.isWifiEnabled();String n="";try{n=w.getConnectionInfo().getSSID();if(n==null||n.contains("unknown"))n="";n=n.replace("\"","");}catch(Throwable t){}
      l.add(r("wifi",1,"Wi-Fi",on?n.length()>0?"Connected to "+n:"On":"Off").on(on));l.add(r("i1",0,"Address","Changes after each restart").val(ip().length()>0?ip():"Not connected"));boolean fix=Ride.at>0&&SystemClock.elapsedRealtime()-Ride.at<4000;l.add(r("i2",0,"GPS","").val(fix?"Fix, within "+Math.round(Ride.acc)+" m":"No fix yet"));
      l.add(r("net",3,"Test the internet","").val(net));l.add(r("wifiset",3,"Wi-Fi networks",""));l.add(r("btset",3,"Bluetooth settings",""));}
    else if(sec==4){NotificationManager n=(NotificationManager)a.getSystemService(Context.NOTIFICATION_SERVICE);l.add(r("dnd",1,"Do not disturb","Only alarms get through").on(n.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL).ok(n.isNotificationPolicyAccessGranted()));
      String b=Settings.Secure.getString(a.getContentResolver(),"icon_blacklist");l.add(r("icons",1,"Cleaner status bar","Hides rotation, alarm, keyboard and similar icons").on(b!=null&&b.contains("alarm_clock")).ok(s));l.add(r("listen",1,"Show what's playing","Lets City Home read the current song").on(u.access));l.add(r("turns",1,"Google Maps turns on the home screen","Reads the directions notification from Google Maps only").on(pf.getBoolean("turns",false)).ok(u.access));l.add(r("notif",3,"App notifications","Choose which apps may notify you"));}
    else if(sec==5){l.add(r("intro",1,"Start-up film","Plays when the stereo wakes, never while moving").on(pf.getBoolean("intro",true)));if(u.look()==2)l.add(r("reel",1,"Moving car","Heavy for this stereo. Off shows still pictures").on(pf.getBoolean("reel",true)));if(u.look()==2)l.add(r("map",1,"Live map wallpaper",a.scene.fails>1?"The stereo couldn't draw it":"Heavy for this stereo, and needs internet").on(a.scene.ok()));l.add(r("bye",1,"Goodbye animation","When the ignition signal goes off").on(pf.getBoolean("bye",true)));if(!u.line)l.add(r("drive",1,"Driving view","Switches by itself when the car moves").on(pf.getBoolean("drive",true)));
      if(u.look()==2)l.add(r("nightTheme",1,"Midnight theme after dark","7 pm to 6 am").on(pf.getBoolean("nightTheme",false)));l.add(r("resume",1,"Resume music on start","Presses play a few seconds after waking").on(pf.getBoolean("resume",false)));if(u.mid)l.add(trim());l.add(r("open",2,"Open on start","").val(new String[]{"Nothing","Maps","Android Auto"}[pf.getInt("open",0)]));}
    else if(sec==8)return a.ready.page();else if(sec==9)return a.ready.apps();
    else if(sec==7){Auto q=a.auto2;long n=SystemClock.elapsedRealtime();a.usb();l.add(r("i1",0,"Phone on the cable",q.seenNote()).val(q.seen()));l.add(r("i2",0,"Android Auto on it",q.stateNote(n)).val(q.state(n)));
      WifiManager w=(WifiManager)a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);String id="";try{if(w.isWifiEnabled()){id=w.getConnectionInfo().getSSID();id=id==null||id.contains("unknown")||w.getConnectionInfo().getNetworkId()<0?"":id.replace("\"","");}}catch(Throwable t){}
      l.add(r("i3",0,"Stereo's Wi-Fi",id.length()>0?"If that's your phone's hotspot, turn it off for wireless":"Not on a hotspot, so wireless can use it").val(id.length()>0?id:"Free"));
      android.content.pm.ResolveInfo o=rival();l.add(o==null?r("i4",0,"Other apps waiting for phones","").val("None"):r("rival",3,"Another app waits for phones","It can take the phone first. Tap, then Uninstall").val(String.valueOf(o.loadLabel(a.getPackageManager()))));
      l.add(r("tl_stop",3,"Restart TLink","Press Force stop there. Never Clear data"));l.add(r("tl_open",3,"Open TLink",""));}
    else{String port=prop("service.adb.tcp.port");l.add(r("i1",0,"ADB over Wi-Fi",port.length()>1?"Port "+port:"Run adbon in Termux after a restart").val(port.length()>1?"Open":"Closed"));l.add(r("diag",3,"Save a diagnostics report","Includes the ignition diary"));l.add(r("backup",3,"Back up City Home settings","").val(new File(Log2.dir(a),"settings.json").exists()?"Saved":""));l.add(r("restore",3,"Restore City Home settings",""));
      l.add(r("undo",3,"Put stereo settings back","Dock, icons and animations as they were").ok(s));l.add(r("mapdel",3,"Delete the saved map","Streets you've seen, kept for driving without internet").val(a.scene.size()/1048576+" MB"));l.add(r("factory",3,"Open the factory home screen","City Home 5.5.1"));}
    return l;}

  Ui.Row trim(){return r("trim",2,"Speed correction","GPS shows true speed. Most car dials read a little high").val((pf.getInt("trim",0)>0?"+":"")+pf.getInt("trim",0)+"%");}
  boolean hiding(){return global("policy_control").contains("immersive");}
  /** Another app that asks to be opened when a phone is plugged in, such as ADB OTG. */
  android.content.pm.ResolveInfo rival(){try{for(android.content.pm.ResolveInfo i:a.getPackageManager().queryIntentActivities(new Intent("android.hardware.usb.action.USB_DEVICE_ATTACHED"),0)){String p=i.activityInfo.packageName;if(!p.equals("com.zjinnova.zlink")&&(i.activityInfo.applicationInfo.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)==0)return i;}}catch(Throwable t){}return null;}
  void info(String p){try{a.startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",android.net.Uri.parse("package:"+p)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){a.say("App info isn't available");}}
  /** First start of the light version: the heavy extras go off, and apps get the factory dock back so they end above the knobs. Both extras can be switched on again. */
  void lighten(){if(!pf.contains("look"))pf.edit().putInt("look",1).putInt("accent",0).commit();if(pf.getBoolean("light51",false))return;SharedPreferences.Editor e=pf.edit().putBoolean("light51",true).putBoolean("reel",false).putBoolean("map",false);if(hiding()&&secure())try{Settings.Global.putString(a.getContentResolver(),"policy_control",null);}catch(Throwable t){}
    String o=pf.getString("orig_g_policy_control","");if(o.contains("immersive"))e.putString("orig_g_policy_control","\u0000");e.commit();}
  void flip(String k,boolean def){pf.edit().putBoolean(k,!pf.getBoolean(k,def)).apply();}
  /** dir is -1 or +1 for steppers, 0 otherwise. */
  void act(String id,int dir){
    if(id.equals("wifi")||id.equals("wifiset"))a.ready.wifiMine=true;if(a.ready.act(id))return;
    if(id.equals("bright")){int v=Math.max(1,Math.min(10,bright()+dir));keep("y","screen_brightness",""+Settings.System.getInt(a.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,255));Settings.System.putInt(a.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,Math.round(v*25.5f));}
    else if(id.equals("autodim"))flip("autodim",true);else if(id.equals("icons2")){flip("stock",false);a.ui.stock=pf.getBoolean("stock",false);}else if(id.equals("intro"))flip("intro",true);else if(id.equals("bye"))flip("bye",true);else if(id.equals("reel")){flip("reel",true);a.reelSwitch();}else if(id.equals("map")){flip("map",true);a.mapSwitch();}else if(id.equals("mapdel"))a.mapDelete();else if(id.equals("turns")){flip("turns",false);if(!pf.getBoolean("turns",false)){Ears.turn=null;a.turns();}else a.say("Shows from the next direction Google Maps gives");}else if(id.equals("drive"))flip("drive",true);else if(id.equals("nightTheme")){flip("nightTheme",false);a.theme();}else if(id.equals("resume"))flip("resume",false);
    else if(id.equals("wall")){pf.edit().putInt("wall",(pf.getInt("wall",2)+dir+5)%5).apply();a.wallArt();}
    else if(id.equals("look"))a.lookSwitch(dir);else if(id.equals("accent"))a.colour((a.ui.accent+dir+4)%4);
    else if(id.equals("open"))pf.edit().putInt("open",(pf.getInt("open",0)+dir+3)%3).apply();
    else if(id.equals("dock")){Settings.Global.putString(a.getContentResolver(),"policy_control",null);a.say("Apps end above the knobs again");}
    else if(id.equals("trim")){pf.edit().putInt("trim",Math.max(-10,Math.min(15,pf.getInt("trim",0)+dir))).apply();}
    else if(id.equals("rival")){android.content.pm.ResolveInfo o=rival();if(o!=null)info(o.activityInfo.packageName);}else if(id.equals("tl_stop"))info("com.zjinnova.zlink");else if(id.equals("tl_open"))a.openSlot("link");
    else if(id.equals("speed")){int v=Math.max(0,Math.min(2,speed()+dir));for(String k:AN)setGlobal(k,new String[]{"0","0.5","1.0"}[v]);}
    else if(id.equals("icons")){String b=Settings.Secure.getString(a.getContentResolver(),"icon_blacklist");setSecure("icon_blacklist",b!=null&&b.contains("alarm_clock")?"":ICONS);}
    else if(id.equals("film"))a.film(true);else if(id.equals("eq"))a.tap("eq_on",0);else if(id.equals("eqopen"))a.ui.go("sound");else if(id.equals("factoryeq")||id.equals("marques"))a.tap(id,0);
    else if(id.equals("wifi")){WifiManager w=(WifiManager)a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);w.setWifiEnabled(!w.isWifiEnabled());}
    else if(id.equals("dnd")){NotificationManager n=(NotificationManager)a.getSystemService(Context.NOTIFICATION_SERVICE);n.setInterruptionFilter(n.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL?NotificationManager.INTERRUPTION_FILTER_ALARMS:NotificationManager.INTERRUPTION_FILTER_ALL);}
    else if(id.equals("apps"))go(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);else if(id.equals("dev"))go(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);else if(id.equals("wifiset"))go(Settings.ACTION_WIFI_SETTINGS);else if(id.equals("btset"))go(Settings.ACTION_BLUETOOTH_SETTINGS);
    else if(id.equals("listen"))go("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");else if(id.equals("notif"))go("android.settings.ALL_APPS_NOTIFICATION_SETTINGS");else if(id.equals("factory"))a.factory();
    else if(id.equals("net"))test();else if(id.equals("diag"))diag();else if(id.equals("backup"))backup();else if(id.equals("restore"))restore();else if(id.equals("undo"))undo();}
  void go(String action){try{a.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){a.say("This stereo has no screen for that");}}
  void test(){net="Testing";new Thread(){public void run(){String s;long t=SystemClock.elapsedRealtime();try{java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL("https://www.google.com/generate_204").openConnection();h.setConnectTimeout(6000);h.setReadTimeout(6000);int c=h.getResponseCode();h.disconnect();s=c==204?"Working, "+(SystemClock.elapsedRealtime()-t)+" ms":"Blocked by the network";}catch(Throwable e){s="No internet";}
      final String q=s;a.hd.post(new Runnable(){public void run(){net=q;a.rows();}});}}.start();}
  void undo(){if(!secure())return;for(Map.Entry<String,?> e:pf.getAll().entrySet()){String k=e.getKey();if(!k.startsWith("orig_")||!(e.getValue() instanceof String))continue;String v=(String)e.getValue(),n=k.substring(7);if(v.equals("\u0000"))v=null;
      try{if(k.charAt(5)=='g')Settings.Global.putString(a.getContentResolver(),n,v);else if(k.charAt(5)=='s')Settings.Secure.putString(a.getContentResolver(),n,v);else if(Settings.System.canWrite(a))Settings.System.putString(a.getContentResolver(),n,v);}catch(Throwable t){}}
    a.say("Stereo settings are back as they were");}
  static final String[] BO={"autodim","reel","map","turns","intro","bye","drive","nightTheme","resume","night","eqOn","stock","keepusb","wake","wifi1st"},IN={"theme","open","prof","trim","accent","look","wall"};
  static boolean text(String k){return k.equals("home")||k.equals("work")||k.startsWith("slot_");}
  static boolean num(String k){return k.equals("pre")||k.equals("bal")||k.matches("eq[0-9]|mine[45]_([0-9]|p)");}
  void backup(){try{org.json.JSONObject j=new org.json.JSONObject();for(Map.Entry<String,?> e:pf.getAll().entrySet()){String k=e.getKey();Object v=e.getValue();
        if(Arrays.asList(BO).contains(k)||Arrays.asList(IN).contains(k)||text(k))j.put(k,v);else if(num(k))j.put(k,((Float)v).doubleValue());else if(k.equals("fav"))j.put(k,new org.json.JSONArray((Collection<?>)v));}
      FileWriter w=new FileWriter(new File(Log2.dir(a),"settings.json"));w.write(j.toString(1));w.close();a.say("Settings saved");}catch(Throwable t){a.say("Couldn't save the settings");}}
  /** Only known settings of the right kind are read back, so a damaged file can't break anything. */
  void restore(){try{Scanner q=new Scanner(new File(Log2.dir(a),"settings.json"),"UTF-8").useDelimiter("\\A");org.json.JSONObject j=new org.json.JSONObject(q.next());q.close();SharedPreferences.Editor e=pf.edit();
      for(Iterator<String> i=j.keys();i.hasNext();){String k=i.next();if(Arrays.asList(BO).contains(k))e.putBoolean(k,j.getBoolean(k));else if(Arrays.asList(IN).contains(k))e.putInt(k,j.getInt(k));else if(text(k))e.putString(k,j.getString(k));else if(num(k))e.putFloat(k,(float)j.getDouble(k));
        else if(k.equals("fav")){Set<String> f=new HashSet<String>();org.json.JSONArray l=j.getJSONArray(k);for(int n=0;n<l.length();n++)f.add(l.getString(n));e.putStringSet(k,f);}}
      e.commit();a.load();a.eq(false);a.loadApps();a.say("Settings restored");}catch(Throwable t){a.say("No saved settings found");}}
  void diag(){a.say("Saving the report");new Thread(){public void run(){boolean ok=false;try{File f=new File(Log2.dir(a),"diagnostics.txt");PrintWriter w=new PrintWriter(f,"UTF-8");w.println("City Home 5.5.1  "+new Date());w.println("Build "+Build.FINGERPRINT+"  kernel "+System.getProperty("os.version"));w.println("Free memory and storage:");
        for(Ui.Row r:rows(2))if(r.type==0)w.println("  "+r.title+": "+r.value);w.println("Equaliser: "+(a.ui.eqOn?Dsp.note:"off"));w.println("Permissions: secure="+secure()+" brightness="+Settings.System.canWrite(a)+" gps="+a.gps()+" music="+a.ui.access);w.println("Frame time: "+a.stage.report());w.println("Moving car: "+a.reel.report());w.println("Live map: "+a.scene.report());w.println("Ignition and sleep diary:");
        File p=new File(Log2.dir(a),"power.log");if(p.exists()){Scanner q=new Scanner(p,"UTF-8");while(q.hasNextLine())w.println("  "+q.nextLine());q.close();}w.close();ok=true;}catch(Throwable t){}
      final boolean o=ok;a.hd.post(new Runnable(){public void run(){a.say(o?"Report saved":"Couldn't save the report");}});}}.start();}
}
