package com.rehan.cityhome;
import java.util.*;
/**
 * What the set-up page does, one step at a time, and how to take each step back. Nothing is uninstalled: an app is switched off for the driver,
 * and one command switches it on again. After every app it checks that the parts the car needs are still running, and if one has stopped the
 * app goes straight back on. No Android classes, so the whole thing can be tested against a pretend stereo.
 */
final class Setup {
  /** The shell on the stereo. */ interface Sh{String run(String c)throws Exception;}
  interface Say{void now(String s);}
  static final class App{final String id,name,about;final String[] pk;final boolean auto;App(String id,String name,String about,boolean auto,String... pk){this.id=id;this.name=name;this.about=about;this.auto=auto;this.pk=pk;}}
  /** Only apps the car doesn't need. The first six go off with the one tap; the last two only if the driver picks them. */
  static final App[] APPS={
    new App("x_auto","AutoLauncher","The other car launcher. It uses about 80 MB",true,"com.autolauncher.motorcar"),
    new App("x_otg","ADB OTG","Can grab your phone on the cable before TLink does",true,"com.htetznaing.adbotg"),
    new App("x_print","Printing","Printing from the stereo",true,"com.android.printspooler","com.android.printservice.recommendation"),
    new App("x_dream","Screen saver","The one that came with Android",true,"com.android.dreams.basic"),
    new App("x_book","Old browser bookmarks","Left over from an old browser",true,"com.android.bookmarkprovider","com.android.providers.partnerbookmarks"),
    new App("x_bug","Factory bug reporter","Sends logs to the factory",true,"com.tw.bug.report"),
    new App("x_wx","Factory weather","Only the factory home screen uses it",false,"com.dofun.dofunweather.main"),
    new App("x_nfc","NFC","Tapping cards or tags, if the stereo has it",false,"com.android.nfc","com.android.apps.tag")};
  static App app(String id){for(App a:APPS)if(a.id.equals(id))return a;return null;}
  /** Must never stop: screens, the factory service for the car, Bluetooth, the reverse camera, TLink. */
  static final String[] VITAL={"com.android.systemui","com.tw.service","com.android.bluetooth","com.tw.reverse","com.zjinnova.zlink","com.tw.bt"};
  static boolean allowed(String p){for(App a:APPS)for(String q:a.pk)if(q.equals(p))return true;return false;}

  final Sh sh;final Say say;long pause=1500;final List<String> done=new ArrayList<String>(),kept=new ArrayList<String>();
  Setup(Sh s,Say y){sh=s;say=y;}
  private static Set<String> set(String s){Set<String> l=new HashSet<String>();for(String q:s.split("\n"))if(q.startsWith("package:"))l.add(q.substring(8).trim());return l;}
  Set<String> alive()throws Exception{Set<String> l=new TreeSet<String>();for(String q:sh.run("for p in "+join(VITAL)+"; do [ -n \"$(pidof $p)\" ] && echo up:$p; done").split("\n"))if(q.startsWith("up:"))l.add(q.substring(3).trim());return l;}
  private static String join(String[] a){StringBuilder b=new StringBuilder();for(String q:a)b.append(b.length()>0?" ":"").append(q);return b.toString();}
  boolean isOff(String p)throws Exception{return set(sh.run("pm list packages -d "+p)).contains(p);}
  boolean here(String p)throws Exception{return set(sh.run("pm list packages "+p)).contains(p);}

  /** Switches one app off. Returns the packages that really went off; any that upset something are put back. */
  List<String> off(App a)throws Exception{List<String> l=new ArrayList<String>();
    for(String p:a.pk){if(!allowed(p)||!here(p)||isOff(p))continue;say.now("Switching off "+a.name);Set<String> before=alive();sh.run("pm disable-user --user 0 "+p);if(!isOff(p)){kept.add(a.name);continue;}
      Thread.sleep(pause);Set<String> now=alive();if(!now.containsAll(before)){Thread.sleep(pause*3);now=alive();}   // some parts restart themselves
      if(!now.containsAll(before)){sh.run("pm enable "+p);kept.add(a.name);continue;}l.add(p);done.add(p);}
    return l;}
  /** Switches packages on again. Returns those that would not. */
  List<String> on(Collection<String> l)throws Exception{List<String> bad=new ArrayList<String>();for(String p:l){if(!allowed(p))continue;say.now("Switching back on");sh.run("pm enable "+p);if(isOff(p))bad.add(p);}return bad;}
  /** Makes City Home the home screen, and lets it see the speed and the song: the same as the Mac script's "try" and "keep". */
  boolean settle(boolean dock)throws Exception{say.now("Setting City Home up");String me="com.rehan.cityhome";sh.run("pm grant "+me+" android.permission.ACCESS_FINE_LOCATION");sh.run("cmd notification allow_listener "+me+"/"+me+".Ears");
    if(dock)sh.run("settings delete global policy_control");sh.run("cmd package set-home-activity "+me+"/.Home");return sh.run("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME").contains(me);}
}
