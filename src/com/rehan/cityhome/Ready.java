package com.rehan.cityhome;
import android.app.ActivityManager;
import android.content.*;
import android.content.pm.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.provider.Settings;
import java.io.File;
import java.util.*;
/**
 * Getting the stereo ready: the set-up page's work, and the three small things done each time the car starts. The apps are switched off through
 * the stereo's own ADB, reached from inside, so no Mac is needed. If the ADB port was closed it is opened for this and closed again after.
 */
final class Ready {
  static final int PORT=5555;static final String LINK="com.zjinnova.zlink",SHARE="persist.tw.ipheth",BLOCK="persist.sys.zlink.cp.wired.disa",BLOCK2="persist.sys.speedplay.cp.wired.disa";
  static volatile boolean busy;static volatile String now="";
  final Home a;final SharedPreferences pf;Ready(Home h){a=h;pf=h.pf;}

  // ---- the cable: the factory's "USB Network Sharing" switch tells TLink to leave the port alone ----
  static boolean shared(){return Cc.prop(SHARE).equals("1")||Cc.prop(BLOCK).equals("1");}
  static boolean put(String k,String v){try{java.lang.Process p=Runtime.getRuntime().exec(new String[]{"/system/bin/setprop",k,v});p.waitFor();return Cc.prop(k).equals(v);}catch(Throwable t){return false;}}
  /** Exactly what the factory switch does when it is turned off. Returns whether it is off now. */
  boolean free(){if(!shared())return true;put(SHARE,"0");put(BLOCK2,"0");put(BLOCK,"0");boolean ok=!shared();if(ok)send("com.zjinnova.zlink.action.USB_IDLE",null);Log2.add(a,ok?"USB Network Sharing switched off":"USB Network Sharing would not switch off");return ok;}
  private void send(String action,String cmd){try{Intent i=new Intent(action).setPackage(LINK);if(cmd!=null)i.putExtra("command",cmd);a.sendBroadcast(i);}catch(Throwable t){}}

  // ---- each time the car starts ----
  boolean wifiMine;private int tries,offs;
  final Runnable wifi=new Runnable(){public void run(){if(wifiMine||!pf.getBoolean("wifi1st",false))return;WifiManager w=(WifiManager)a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);try{if(w.isWifiEnabled()){offs++;w.setWifiEnabled(false);Log2.add(a,"Wi-Fi off, so TLink can make its hotspot");}}catch(Throwable t){}if(++tries<12&&offs<2)a.hd.postDelayed(this,5000);}};
  /** The factory switches Wi-Fi on a few seconds after the car starts, so it is looked at for a minute, and switched off twice at most. Never again until the next start. */
  void start(){wifiMine=false;tries=offs=0;a.hd.removeCallbacks(wifi);a.hd.postDelayed(wifi,2500);
    new Thread(){public void run(){try{if(pf.getBoolean("keepusb",true)&&shared()&&free())a.hd.post(new Runnable(){public void run(){a.say("USB is free for TLink. Restart the stereo once");}});Thread.sleep(5000);if(pf.getBoolean("wake",true))send(LINK,"ACTION_ENTER");}catch(Throwable t){}}}.start();}

  // ---- the page ----
  boolean isHome(){try{ResolveInfo r=a.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);return r!=null&&r.activityInfo.packageName.equals(a.getPackageName());}catch(Throwable t){return false;}}
  /** 0 not on this stereo, 1 on, 2 off. */
  int state(Setup.App p){int s=0;for(String q:p.pk)try{ApplicationInfo i=a.getPackageManager().getApplicationInfo(q,0);if(i.enabled)return 1;s=2;}catch(Exception e){}return s;}
  int left(){int n=0;for(Setup.App p:Setup.APPS)if(p.auto&&state(p)==1)n++;return n;}
  int todo(){return (shared()?1:0)+(left()>0?1:0)+(isHome()?0:1)+(pf.getBoolean("keepusb",true)?0:1)+(pf.getBoolean("wake",true)?0:1)+(pf.getBoolean("wifi1st",false)?0:1)+(pf.getInt("open",0)==2?0:1);}
  List<Ui.Row> page(){List<Ui.Row> l=new ArrayList<Ui.Row>();int n=todo(),off=0,all=0;for(Setup.App p:Setup.APPS){int s=state(p);if(s>0)all++;if(s==2)off++;}
    l.add(Cc.r("doall",3,"Set everything up","One tap. It does each step below that isn't done").val(busy?now:n==0?"All done":n+" to do"));
    l.add(Cc.r("keepusb",1,"Keep the USB port free for TLink",shared()?"USB Network Sharing is on, which blocks the cable":"USB Network Sharing is off, as it should be").on(pf.getBoolean("keepusb",true)));
    l.add(Cc.r("wake",1,"Wake TLink when the car starts","The same signal the factory service sends").on(pf.getBoolean("wake",true)));
    l.add(Cc.r("open",2,"Open when the car starts","").val(new String[]{"Nothing","Maps","Android Auto"}[pf.getInt("open",0)]));
    l.add(Cc.r("wifi1st",1,"Wi-Fi off when the car starts","Leaves it free for TLink's hotspot. Turn it on any time").on(pf.getBoolean("wifi1st",false)));
    l.add(Cc.r("extras",3,"Apps you don't need","Switched off, never removed").val(off+" of "+all+" off"));
    ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);l.add(Cc.r("i1",0,"Memory free","").val(m.availMem/1048576+" MB of "+Cc.gb(m.totalMem)));
    l.add(Cc.r("unset",3,"Put it all back","Apps on again, and the start-up as it was"));return l;}
  List<Ui.Row> apps(){List<Ui.Row> l=new ArrayList<Ui.Row>();for(Setup.App p:Setup.APPS){int s=state(p);l.add(s==0?Cc.r(p.id,0,p.name,"").val("Not on this stereo"):Cc.r(p.id,1,p.name,p.about).on(s==1));}return l;}

  /**
   * The laptop script has done its part over ADB and left a note in City Home's own folder: "go" or "back" with a number, then the apps it
   * switched off. Each note is used once. Wi-Fi is left alone until the next start, because the laptop is still using it.
   */
  boolean told(){try{File f=new File(Log2.dir(a),"setup.txt");if(!f.exists()||f.length()>4000)return false;Scanner q=new Scanner(f,"UTF-8");String w=q.hasNext()?q.next():"",n=q.hasNext()?q.next():"";Set<String> l=new HashSet<String>();while(q.hasNext())if(q.next().equals("off")&&q.hasNext()){String p=q.next();if(Setup.allowed(p))l.add(p);}q.close();
      if(n.length()==0||n.equals(pf.getString("note",""))||!(w.equals("go")||w.equals("back")))return false;SharedPreferences.Editor e=pf.edit().putString("note",n);wifiMine=true;
      if(w.equals("go")){all(e).apply();note(l,new ArrayList<String>());}else{back(e).apply();note(new ArrayList<String>(),l);}f.delete();Log2.add(a,"Set-up from the laptop: "+w);return true;}catch(Throwable t){return false;}}
  private SharedPreferences.Editor all(SharedPreferences.Editor e){if(!pf.contains("pre_open"))e.putInt("pre_open",pf.getInt("open",0));return e.putBoolean("keepusb",true).putBoolean("wake",true).putBoolean("wifi1st",true).putInt("open",2);}
  private SharedPreferences.Editor back(SharedPreferences.Editor e){return e.putBoolean("wifi1st",false).putInt("open",pf.getInt("pre_open",0)).remove("pre_open");}

  boolean act(String id){SharedPreferences.Editor e=pf.edit();
    if(id.equals("doall")){wifiMine=true;all(e).apply();job(null,1);}
    else if(id.equals("unset")){back(e).apply();job(null,-1);}
    else if(id.equals("keepusb")){boolean on=!pf.getBoolean("keepusb",true);e.putBoolean("keepusb",on).apply();if(on)new Thread(){public void run(){free();}}.start();}
    else if(id.equals("wake"))e.putBoolean("wake",!pf.getBoolean("wake",true)).apply();else if(id.equals("wifi1st")){wifiMine=true;e.putBoolean("wifi1st",!pf.getBoolean("wifi1st",false)).apply();}
    else if(id.equals("extras"))a.ui.sec=9;else{Setup.App p=Setup.app(id);if(p==null)return false;job(p,state(p)==1?1:-1);}return true;}

  private String key(){return "off_apps";}
  private void note(Collection<String> add,Collection<String> cut){Set<String> s=new HashSet<String>(pf.getStringSet(key(),new HashSet<String>()));s.addAll(add);s.removeAll(cut);pf.edit().putStringSet(key(),s).commit();}
  private void tell(final String s){now=s;a.hd.post(new Runnable(){public void run(){if(a.ui.screen.equals("cc"))a.rows();}});}
  /** dir 1 switches off (one app, or everything on the short list), -1 switches back on. */
  private void job(final Setup.App one,final int dir){if(busy){a.say("Still working");return;}busy=true;now="Starting";new Thread(){public void run(){String end;try{end=work(one,dir);}catch(Adb.No e){end=e.getMessage().equals("not allowed")?"Not done: Allow wasn't tapped":"Not done: the stereo refused";}catch(Throwable t){end="Not done: "+(t instanceof java.net.SocketTimeoutException?"the stereo took too long":"the connection dropped");}
      Log2.add(a,"Set-up: "+end);final String q=end;busy=false;a.hd.post(new Runnable(){public void run(){a.say(q);a.loadApps();if(a.ui.screen.equals("cc"))a.rows();}});}}.start();}
  private String work(final Setup.App one,int dir)throws Exception{boolean usb=dir<0||one!=null||free();
    boolean need=one!=null||dir<0||left()>0||!isHome()||a.cc.hiding();if(!need)return usb?"All done":"USB Network Sharing is still on: switch it off in the factory settings";
    if(Settings.Global.getInt(a.getContentResolver(),"adb_enabled",0)==0)return "Turn on USB debugging in Developer options, then tap again";
    String was=Cc.prop("service.adb.tcp.port");boolean opened=false;
    try{if(!Adb.up(PORT)){tell("Opening the door");put("service.adb.tcp.port",""+PORT);put("ctl.restart","adbd");opened=true;for(int i=0;i<20&&!Adb.up(PORT);i++)Thread.sleep(500);if(!Adb.up(PORT))return "Not done: run adbon in Termux, then tap again";}
      tell("Connecting");final Adb d=new Adb(PORT,Adb.key(new File(a.getFilesDir(),"adbkey")),90000,new Adb.Wait(){public void asking(){tell("Tap Allow on the screen");}});
      try{Setup s=new Setup(new Setup.Sh(){public String run(String c)throws Exception{return d.sh(c,20000);}},new Setup.Say(){public void now(String q){tell(q);}});
        if(dir<0){Collection<String> l=one!=null?Arrays.asList(one.pk):new ArrayList<String>(pf.getStringSet(key(),new HashSet<String>()));List<String> bad=s.on(l);List<String> ok=new ArrayList<String>(l);ok.removeAll(bad);note(new ArrayList<String>(),ok);return bad.size()>0?"Some wouldn't switch on. Restart and try again":one!=null?one.name+" is on again":"Everything is back as it was";}
        if(one!=null){List<String> l=s.off(one);note(l,new ArrayList<String>());return s.kept.size()>0?one.name+" has to stay on":one.name+" is off";}
        for(Setup.App p:Setup.APPS)if(p.auto){List<String> l=s.off(p);note(l,new ArrayList<String>());}
        boolean home=s.settle(a.cc.hiding());int n=s.done.size();return !usb?"USB Network Sharing is still on: switch it off in the factory settings":!home?"Done, but press Home and choose City Home":"All done. Restart the stereo once";
      }finally{d.close();}
    }finally{if(opened){put("service.adb.tcp.port",was.length()>0?was:"0");put("ctl.restart","adbd");}}}
}
