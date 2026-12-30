package com.rehan.cityhome;import android.graphics.SurfaceTexture;import android.opengl.EGL14;import java.io.*;import java.nio.file.*;import java.util.*;import java.util.concurrent.*;
/** The map view's life: opening, app switches, a slow stereo, a stereo that can't draw it. The renderer inside is the real one. */
class SceneTest{static Home h;static void ok(boolean b,String m){if(!b){System.out.println("FAILED: "+m);System.exit(1);}System.out.println("ok  "+m);}
 static void run(int ms,Callable<Boolean> c)throws Exception{long e=System.currentTimeMillis()+ms;while(System.currentTimeMillis()<e){Runnable r=h.hd.q.poll(10,TimeUnit.MILLISECONDS);if(r!=null)r.run();if(c!=null&&c.call())return;}}
 static int threads(){int n=0;for(Thread t:Thread.getAllStackTraces().keySet())if(t.getName().equals("eye")||t.getName().equals("map"))n++;return n;}
 public static void main(String[] a)throws Exception{Tiles.SOURCE="http://127.0.0.1:9/none";h=new Home();h.dir=Files.createTempDirectory("sc").toFile();File m=new File(h.dir,"map");m.mkdirs();for(File f:new File("/home/claude/map/data/t").listFiles()){String[] q=f.getName().split("_");if(Math.abs(Integer.parseInt(q[0])-8580)<3&&Math.abs(Integer.parseInt(q[1])-5737)<3)Files.copy(f.toPath(),new File(m,q[0]+"_"+q[1]+".pbf").toPath());}
  Scene s=new Scene(h);ok(!s.up(),"hidden at first");s.start();s.t=new SurfaceTexture();s.onSurfaceTextureAvailable(s.t,1280,720);s.mode=Scene.PARK;s.poke();run(1500,null);ok(!s.up(),"no place known: stays hidden");
  s.rest(47.3745,8.5410,60);s.poke();run(20000,s::up);ok(s.up(),"shows from the last known place, before GPS");run(3000,null);ok(EGL14.live==1&&threads()==2,"one picture thread, one map thread");System.out.println("    "+s.report());
  s.mode=Scene.DRIVE;for(int i=0;i<6;i++){s.fix(47.3745+i*.0001,8.5410+i*.0002,60,true,40,5,android.os.SystemClock.elapsedRealtime());run(500,null);}ok(s.road!=null,"driving, road: "+s.road);
  // to another app and back, five times
  for(int i=0;i<5;i++){s.stop();SurfaceTexture o=s.t;s.t=null;s.onSurfaceTextureDestroyed(o);o.dead=true;run(60,null);ok(!s.up()&&EGL14.live==0,"away: graphics handed back");s.start();s.t=new SurfaceTexture();s.onSurfaceTextureAvailable(s.t,1280,720);long t=System.currentTimeMillis();run(8000,s::up);ok(s.up()&&s.fails==0,"back after "+(System.currentTimeMillis()-t)+" ms without reading the map again");}
  // paused while still on the glass
  s.stop();run(500,null);int n=EGL14.swaps;run(800,null);ok(EGL14.swaps==n,"paused: draws nothing");s.start();run(800,null);ok(EGL14.swaps>n,"carries on");
  // the reverse camera
  h.cover.camera("3",true,0);s.stop();run(500,null);n=EGL14.swaps;s.start();s.poke();s.fix(47.3745,8.5410,60,true,3,5,android.os.SystemClock.elapsedRealtime());run(900,null);ok(EGL14.swaps==n,"camera open: draws nothing, even when asked to start");h.cover.camera("3",false,1);h.cover.look(5000);s.start();run(800,null);ok(EGL14.swaps>n&&s.up(),"camera closed: carries on");
  // a slow stereo
  EGL14.delay=60;run(40000,()->s.report().contains("854"));ok(s.t.w==854&&s.up(),"slow: steps down to a smaller picture and keeps going");EGL14.delay=0;
  // memory needed elsewhere
  s.stop();s.end();run(300,null);ok(EGL14.live==0&&threads()==0,"lets go of everything when asked");s.start();s.rest(47.3745,8.5410,60);s.poke();run(9000,s::up);ok(s.up(),"and comes back");s.stop();s.end();run(200,null);
  // a stereo that can't
  EGL14.noContext=true;s.start();run(2500,()->s.fails>=2);ok(s.fails==2&&!s.ok()&&!s.up(),"can't draw it: gives up after two tries ("+s.note+")");s.start();run(400,null);ok(threads()<=1,"and doesn't keep trying");System.out.println("map view tests passed");System.exit(0);}}
