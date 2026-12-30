package com.rehan.cityhome;
/**
 * Follows a phone on the stereo's USB port, so the driver can see where Android Auto stops: not seen at all, seen but never asked to start,
 * or started and dropped. When an Android phone is asked to start Android Auto it leaves the port and comes back under Google's own number.
 * It only looks; it never talks to the phone. No Android classes.
 */
final class Auto {
  boolean phone,link;String name="";long phoneAt=-1,goneAt=-1,linkAt=-1,dropAt=-1;private boolean was;
  /** The numbers a phone uses once Android Auto (or any USB accessory) has been started on it. */
  static boolean accessory(int vid,int pid){return vid==0x18d1&&pid>=0x2d00&&pid<=0x2d05;}
  private static final int[] MAKERS={0x22d9,0x2a70,0x18d1,0x04e8,0x2717,0x2d95,0x12d1,0x22b8,0x0bb4,0x0fce,0x1004,0x05ac,0x17ef,0x0e8d,0x2ae5,0x1ebf,0x3339};
  static boolean maker(int vid){for(int m:MAKERS)if(m==vid)return true;return false;}
  /** What is on the port right now. Returns a line for the diary when something changed, or null. */
  String look(boolean p,boolean l,String n,long now){
    String say=null;boolean before=phone||link;if(n!=null&&n.length()>0&&!l)name=n;
    if(l&&!link){linkAt=now;dropAt=-1;say="USB: phone is in Android Auto mode";}
    else if(!l&&link){dropAt=now;say="USB: Android Auto mode ended after "+(now-linkAt)/1000+" s";}
    else if(p&&!phone&&!link){phoneAt=now;if(!before&&(goneAt<0||now-goneAt>5000)){linkAt=dropAt=-1;}say="USB: phone seen"+(name.length()>0?" ("+name+")":"");}
    else if(!p&&!l&&phone)say="USB: phone gone";
    if(!p&&!l&&(phone||link))goneAt=now;phone=p;link=l;return say;}
  String seen(){return phone||link?name.length()>0?name:"Seen":phoneAt>=0||linkAt>=0?"Unplugged":"Not seen";}
  String seenNote(){return phone||link?"The cable and this USB lead are fine":phoneAt>=0||linkAt>=0?"It was seen earlier, so the cable works":"Plug it in unlocked. Then try another cable or lead";}
  String state(long now){return link?"Running":dropAt>=0?"Dropped after "+Math.max(1,(dropAt-linkAt)/1000)+" s":phone?now-phoneAt>12000?"Never started":"Waiting":phoneAt>=0?"Never started":"";}
  String stateNote(long now){return link?"TLink has started it. Open TLink to see it":dropAt>=0?"It started, then the phone or TLink ended it":phoneAt>=0&&(!phone||now-phoneAt>12000)?"The stereo sees the phone, but TLink isn't starting it":phone?"Open TLink now and watch the phone's screen":"Needs the phone on the cable first";}
}
