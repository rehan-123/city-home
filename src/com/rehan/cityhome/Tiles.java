package com.rehan.cityhome;
import java.io.*;
import java.net.*;
import java.util.*;
/**
 * Fetches the map a square at a time from OpenFreeMap (OpenStreetMap data, free, no account) and keeps every square on the stereo,
 * so roads driven before need no internet. No Android classes.
 */
final class Tiles extends Thread {
  interface Got{void tile(Vt t);}
  static String SOURCE="https://tiles.openfreemap.org/planet";
  static final long FRESH=60*86400000L,CHECK=7*86400000L,ROOM=220L<<20;
  final File dir;private final Got got;private volatile List<int[]> need=new ArrayList<int[]>();private final Set<Long> have=new HashSet<Long>();private final Map<Long,Long> later=new HashMap<Long,Long>(),waits=new HashMap<Long,Long>();
  private volatile boolean quit;private String url="";private long urlAt=0;private long netBad=0,netWait=4000;
  /** For the diagnostics page. */
  volatile int fetched,read;volatile long bytes;volatile String note="waiting for GPS";
  Tiles(File d,Got g){super("map");dir=d;got=g;setDaemon(true);setPriority(3);}
  void end(){quit=true;interrupt();}
  /** The squares in view, most wanted first. gone: squares the screen has let go of. */
  void want(List<int[]> l,Collection<Long> held){synchronized(have){have.retainAll(held);}need=l;synchronized(this){notify();}}
  void again(){synchronized(have){have.clear();later.clear();}}
  static long now(){return System.currentTimeMillis();}

  @Override public void run(){dir.mkdirs();load();tidy();
    while(!quit){boolean did=false;try{for(int[] q:need){if(quit)return;long k=World.key(q[0],q[1]);synchronized(have){if(have.contains(k))continue;Long t=later.get(k);if(t!=null&&now()<t&&now()>t-900000)continue;}
          byte[] b=get(q[0],q[1]);if(b==null){long w=waits.containsKey(k)?Math.min(300000,waits.get(k)*2):8000;waits.put(k,w);synchronized(have){later.put(k,now()+w);}continue;}
          Vt v;try{v=Vt.read(q[0],q[1],b);}catch(RuntimeException e){file(q[0],q[1]).delete();synchronized(have){later.put(k,now()+60000);}continue;}
          waits.remove(k);synchronized(have){have.add(k);}got.tile(v);did=true;break;}
        if(!did)synchronized(this){wait(1500);}}catch(InterruptedException e){}catch(Throwable t){note="stopped, "+t;try{Thread.sleep(5000);}catch(InterruptedException e){}}}}

  private File file(int x,int y){return new File(dir,x+"_"+y+".pbf");}
  private byte[] get(int x,int y){File f=file(x,y);boolean old=f.exists(),fresh=old&&now()-f.lastModified()<(f.length()==0?86400000L:FRESH)&&now()>=f.lastModified()-86400000L;
    if(!fresh&&now()>=netBad){byte[] b=net(x,y,true);if(b!=null){save(f,b);return b;}}
    if(old)try{byte[] b=all(new FileInputStream(f));read++;if(note.startsWith("wait")||note.startsWith("no int"))note="from the stereo's own copy";return b;}catch(IOException e){}
    return null;}
  private byte[] net(int x,int y,boolean retry){
    try{if(url.length()==0||now()-urlAt>CHECK||now()<urlAt){String s=new String(all(open(SOURCE)),"UTF-8");int a=s.indexOf("\"tiles\"");a=a<0?-1:s.indexOf("http",a);int e=a<0?-1:s.indexOf('"',a);if(e<0)throw new IOException("no address in the map list");String u=s.substring(a,e).replace("\\/","/");if(!u.contains("{z}")||!u.contains("{x}")||!u.contains("{y}"))throw new IOException("odd address in the map list");url=u;urlAt=now();save(new File(dir,"source.txt"),(url+"\n"+urlAt).getBytes("UTF-8"));}
      byte[] b=all(open(url.replace("{z}",""+Vt.Z).replace("{x}",""+x).replace("{y}",""+y)));fetched++;bytes+=b.length;note="working";netWait=4000;return b;}
    catch(Gone g){if(retry){url="";return net(x,y,false);}return null;}                          // an old map edition was taken down: ask for the new address
    catch(IOException e){note="no internet, "+e.getClass().getSimpleName();netBad=now()+netWait;netWait=Math.min(60000,netWait*2);return null;}}
  private static final class Gone extends IOException{}
  private InputStream open(String u)throws IOException{HttpURLConnection h=(HttpURLConnection)new URL(u).openConnection();h.setConnectTimeout(8000);h.setReadTimeout(15000);h.setRequestProperty("User-Agent","CityHome/5.0 (personal car home screen)");int c=h.getResponseCode();if(c==204)return new ByteArrayInputStream(new byte[0]);if(c==404||c==410){h.disconnect();throw new Gone();}if(c!=200){h.disconnect();throw new IOException("answer "+c);}return h.getInputStream();}
  private static byte[] all(InputStream in)throws IOException{try{ByteArrayOutputStream o=new ByteArrayOutputStream(65536);byte[] b=new byte[16384];int n;while((n=in.read(b))>0){o.write(b,0,n);if(o.size()>12<<20)throw new IOException("too big");}return o.toByteArray();}finally{in.close();}}
  /** Written beside, then renamed, so a power cut can't leave half a square. */
  private void save(File f,byte[] b){File t=new File(dir,f.getName()+".new");try{FileOutputStream o=new FileOutputStream(t);try{o.write(b);}finally{o.close();}if(!t.renameTo(f)){f.delete();t.renameTo(f);}}catch(IOException e){t.delete();}}
  private void load(){try{String[] q=new String(all(new FileInputStream(new File(dir,"source.txt"))),"UTF-8").split("\n");url=q[0];urlAt=Long.parseLong(q[1].trim());}catch(Exception e){url="";}}
  long size(){long n=0;File[] l=dir.listFiles();if(l!=null)for(File f:l)n+=f.length();return n;}
  private void tidy(){File[] l=dir.listFiles();if(l==null)return;long n=0;for(File f:l){if(f.getName().endsWith(".new"))f.delete();else n+=f.length();}if(n<ROOM)return;Arrays.sort(l,new Comparator<File>(){public int compare(File a,File b){return Long.compare(a.lastModified(),b.lastModified());}});for(File f:l){if(n<ROOM*3/4)break;if(!f.getName().endsWith(".pbf"))continue;n-=f.length();f.delete();}}
}
