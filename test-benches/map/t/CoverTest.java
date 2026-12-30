package com.rehan.cityhome;
public class CoverTest{static void ok(boolean b,String m){if(!b)throw new RuntimeException("FAILED: "+m);System.out.println("ok  "+m);}
 public static void main(String[] a){Cover c=new Cover();long t=1000;for(String i:new String[]{"0","1","2","3"})c.camera(i,false,t);ok(!c.on&&c.next(t)<0,"cameras free at the start: carries on");
  c.bar(true,t+=5000);ok(c.on,"still as soon as the factory hides the status bar");c.camera("3",true,t+=250);ok(c.on&&c.next(t)<0,"camera opens: stays still, no timer needed");ok(c.look(t+=180000),"three minutes of reversing: still");
  c.camera("3",false,t);ok(c.on&&c.next(t)>0,"camera closes, bar still hidden or just back");c.bar(false,t+=20);ok(c.on,"not straight away");ok(c.look(t+1200),"still resting");ok(!c.look(t+1600),"moving again after a second and a half");
  // reverse, forward, reverse
  c=new Cover();t=0;c.camera("3",true,t);c.camera("3",false,t+=4000);c.camera("3",true,t+=900);ok(c.on&&c.look(t+5000),"back into reverse within a second: never moved in between");c.camera("3",false,t+=9000);c.look(t);ok(!c.look(t+1500),"then free");
  // no hint, camera only; hint only
  c=new Cover();c.camera("0",true,10);ok(c.on,"camera alone is enough");c=new Cover();c.bar(true,0);ok(c.on&&c.next(0)==3000,"a hint without a camera");c.look(3000);ok(c.on,"rests");ok(!c.look(4500),"is dropped, so another app hiding the bar can't freeze the screen");
  // the camera app opens the camera twice, as the factory does on start
  c=new Cover();c.camera("3",true,0);c.camera("3",false,100);c.camera("3",true,160);ok(c.on,"closed and opened again on start: still");c=new Cover();c.camera("0",true,0);c.camera("3",true,5);c.camera("0",false,10);ok(c.on&&c.look(99999),"two cameras, one closes: still");System.out.println("camera tests passed");}}
