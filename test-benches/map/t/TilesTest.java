package com.rehan.cityhome;
import java.io.*;import java.net.*;import java.nio.file.*;import java.util.*;import java.util.concurrent.*;import com.sun.net.httpserver.*;
/** The map downloader against good, bad, slow and missing networks. */
public class TilesTest{static String edition="A";static int asked=0,json=0;static boolean down=false,junk=false;static HttpServer s;
 static void ok(boolean b,String m){if(!b)throw new RuntimeException("FAILED: "+m);System.out.println("ok  "+m);}
 static Tiles go(File d,Map<Long,Vt> got){Tiles t=new Tiles(d,v->got.put(World.key(v.x,v.y),v));t.start();return t;}
 static void till(Callable<Boolean> c,int ms)throws Exception{long e=System.currentTimeMillis()+ms;while(System.currentTimeMillis()<e&&!c.call())Thread.sleep(20);}
 public static void main(String[] a)throws Exception{s=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);int port=s.getAddress().getPort();
  s.createContext("/",x->{String p=x.getRequestURI().getPath();byte[] b;int c=200;if(down)c=503;if(p.equals("/planet")){json++;b=("{\"name\":\"x\",\"tiles\":[\"http:\\/\\/127.0.0.1:"+port+"\\/"+edition+"\\/{z}\\/{x}\\/{y}.pbf\"],\"maxzoom\":14}").getBytes();}else{asked++;String[] q=p.split("/");File f=new File("/home/claude/map/data/t/"+q[3]+"_"+q[4].replace(".pbf","")+"_.pbf");if(!q[1].equals(edition)){c=404;b=new byte[0];}else if(!f.exists()){c=204;b=new byte[0];}else b=junk?"<html>login</html>".getBytes():Files.readAllBytes(f.toPath());}
    if(c!=200){x.sendResponseHeaders(c,-1);}else{x.sendResponseHeaders(200,b.length);x.getResponseBody().write(b);}x.close();});s.start();
  Tiles.SOURCE="http://127.0.0.1:"+port+"/planet";File d=Files.createTempDirectory("map").toFile();List<int[]> w=Arrays.asList(new int[]{8580,5737},new int[]{8579,5737},new int[]{1,1});
  Map<Long,Vt> g=new ConcurrentHashMap<>();Tiles t=go(d,g);t.want(w,new ArrayList<>());till(()->g.size()==3,8000);ok(g.size()==3&&g.get(World.key(8580,5737)).blocks.size()>0,"three squares fetched, an empty one included, "+t.bytes/1024+" KB");ok(asked==3&&json==1,"each asked for once");
  t.want(w,g.keySet());Thread.sleep(400);ok(asked==3,"not fetched again while on screen");t.end();
  down=true;g.clear();asked=0;t=go(d,g);t.want(w,new ArrayList<>());till(()->g.size()==3,6000);ok(g.size()==3&&asked==0,"no internet: all three from the stereo's own copy ("+t.note+")");t.end();
  // a new place with no internet, then the internet comes back
  g.clear();t=go(d,g);final Tiles t2=t;List<int[]> w2=Arrays.asList(new int[]{8581,5737});t.want(w2,new ArrayList<>());Thread.sleep(1500);ok(g.size()==0&&t.isAlive(),"nothing to show, still running: "+t.note);down=false;till(()->g.size()==1,14000);ok(g.size()==1,"appears by itself once the internet is back");t.end();
  // the map's edition changes
  edition="B";g.clear();t=go(d,g);t.want(Arrays.asList(new int[]{8582,5737}),new ArrayList<>());till(()->g.size()==1,6000);ok(g.size()==1&&g.values().iterator().next().lines.size()>0,"finds the new address when the old edition is taken down");t.end();
  // half a file after a power cut, and a hotel login page
  File f=new File(d,"8580_5737.pbf");byte[] b=Files.readAllBytes(f.toPath());Files.write(f.toPath(),Arrays.copyOf(b,b.length/3));Files.write(new File(d,"9_9.pbf.new").toPath(),b);g.clear();t=go(d,g);t.want(Arrays.asList(new int[]{8580,5737}),new ArrayList<>());Thread.sleep(700);ok(g.size()==0&&!f.exists()&&!new File(d,"9_9.pbf.new").exists(),"a damaged square is thrown away");t.end();
  g.clear();t=go(d,g);t.want(Arrays.asList(new int[]{8580,5737}),new ArrayList<>());till(()->g.size()==1,5000);ok(g.size()==1,"and fetched afresh next time");t.end();
  junk=true;g.clear();t=go(d,g);t.want(Arrays.asList(new int[]{8583,5737}),new ArrayList<>());Thread.sleep(700);ok(g.size()==0&&t.isAlive()&&!new File(d,"8583_5737.pbf").exists(),"a login page is not mistaken for a map");t.end();s.stop(0);System.out.println("map download tests passed");System.exit(0);}}
