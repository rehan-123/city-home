package com.rehan.cityhome;
import android.media.MediaCodec;import java.util.*;
/** Runs the real player code against a pretend decoder: order, cuts, pauses, quick restarts and failures. */
public class ReelTest{
  static void ok(boolean b,String m){if(!b){System.out.println("FAILED: "+m+" "+MediaCodec.wrong);System.exit(1);}}
  static List<long[]> g(){synchronized(MediaCodec.glass){return new ArrayList<long[]>(MediaCodec.glass);}}
  static int last(){List<long[]> l=g();return l.isEmpty()?-1:(int)l.get(l.size()-1)[0];}
  static boolean in(int id,int a,int n){return id>=a&&id<a+n;}
  public static void main(String[] z)throws Exception{
    for(int depth:new int[]{0,2,9}){MediaCodec.depth=depth;MediaCodec.glass.clear();MediaCodec.wrong.clear();Home h=new Home();Reel r=new Reel(h);r.play(Cut.INTRO);r.on();
      Thread.sleep(3600);ok(g().get(0)[0]==0,"starts with the film");ok(in(last(),60,90),"film runs on into the parked loop, on "+last());List<long[]> l=g();for(int i=1;i<l.size();i++)ok(l.get(i)[0]==l.get(i-1)[0]+1||(l.get(i-1)[0]==59&&l.get(i)[0]==210)||(l.get(i-1)[0]==229&&l.get(i)[0]==60)||(l.get(i-1)[0]==149&&l.get(i)[0]==60),"in order at "+i);
      long worst=0;for(int i=8;i<l.size();i++)worst=Math.max(worst,l.get(i)[1]-l.get(i-1)[1]);double fps=(l.size()-9)*1000d/(l.get(l.size()-1)[1]-l.get(8)[1]);
      int n=g().size();long t0=System.nanoTime();r.moving=true;r.rate=1;r.play(Cut.LEAVE);while(!in(last(),150,20)&&System.nanoTime()-t0<2e9)Thread.sleep(2);long lag=(System.nanoTime()-t0)/1000000;ok(last()>=150&&last()<154,"cut lands on the start of the next clip, on "+last());
      l=g();for(int i=n+1;i<l.size();i++)ok(!(l.get(i)[0]>=60&&l.get(i)[0]<150&&l.get(i-1)[0]>=150),"nothing old after the cut");
      Thread.sleep(2600);ok(in(last(),170,40),"driving loop, on "+last());r.rate=0;Thread.sleep(200);int a=last();Thread.sleep(500);ok(last()==a,"holds the picture at a standstill");
      r.rate=1.3f;Thread.sleep(300);ok(last()!=a,"moves off again");r.rate=0;Thread.sleep(200);r.moving=false;r.play(Cut.WAKE);Thread.sleep(300);ok(in(last(),210,20),"turns back while held, on "+last());Thread.sleep(900);ok(in(last(),60,90),"parked again");
      r.hold=true;Thread.sleep(200);a=last();Thread.sleep(400);ok(last()==a,"still when hidden");r.play(Cut.DRIVE);r.moving=true;r.rate=1;Thread.sleep(200);ok(last()==a,"stays hidden");r.hold=false;Thread.sleep(250);ok(in(last(),170,40),"comes back in the right clip, on "+last());
      r.off();r.on();r.off();r.on();Thread.sleep(700);ok(r.running(),"survives quick pauses");ok(MediaCodec.wrong.isEmpty(),"clean");r.off();Thread.sleep(200);n=g().size();Thread.sleep(300);ok(g().size()==n&&!r.running(),"lets go of the decoder");ok(h.clips.get(h.clips.size()-1)==-1,"says so");
      System.out.printf("decoder holding %d: %.1f fps, longest gap %d ms, cut lands after %d ms, clips %s%n",depth,fps,worst,lag,h.clips);}
    MediaCodec.broken=true;Home h=new Home();Reel r=new Reel(h);r.on();Thread.sleep(600);ok(!r.usable()&&!r.running(),"gives up after two tries");System.out.println("no decoder: "+r.report());
    MediaCodec.broken=false;MediaCodec.stall=true;h=new Home();r=new Reel(h);r.on();Thread.sleep(7500);ok(!r.usable()&&!r.running(),"gives up on a silent decoder");System.out.println("silent decoder: "+r.report());ok(MediaCodec.wrong.isEmpty(),"clean at the end");
    System.out.println("player tests passed");System.exit(0);}}
