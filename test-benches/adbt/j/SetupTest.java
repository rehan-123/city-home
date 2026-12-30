package com.rehan.cityhome;
import java.io.*;import java.nio.file.*;import java.security.*;import java.util.*;
public class SetupTest{
  static int bad=0,n=0;static void ok(boolean b,String s){n++;if(!b){bad++;System.out.println("FAIL "+s);}}
  static int port=5610;static java.lang.Process d;static File st;
  static void stereo(String json)throws Exception{if(d!=null)d.destroy();port++;st=new File("/tmp/st"+port+".json");new ProcessBuilder("python3","state.py",st.getPath(),json).inheritIO().start().waitFor();d=new ProcessBuilder("python3","adbd.py",""+port,st.getPath()).redirectErrorStream(true).redirectOutput(new File("/tmp/adbd"+port+".log")).start();for(int i=0;i<50&&!Adb.up(port);i++)Thread.sleep(100);}
  static String read()throws Exception{return new String(Files.readAllBytes(st.toPath()),"UTF-8");}
  static boolean off(String p)throws Exception{return read().matches("(?s).*\""+p.replace(".","\\.")+"\": false.*");}
  static Setup setup(final Adb a,final List<String> said){Setup s=new Setup(new Setup.Sh(){public String run(String c)throws Exception{return a.sh(c,5000);}},new Setup.Say(){public void now(String q){said.add(q);}});s.pause=20;return s;}
  static final int[] asked={0};static Adb open(KeyPair k,int ms)throws Exception{asked[0]=0;return new Adb(port,k,ms,new Adb.Wait(){public void asking(){asked[0]++;}});}
  public static void main(String[] z)throws Exception{
    File f=new File("/tmp/citykey"+System.nanoTime());KeyPair k=Adb.key(f);KeyPair k2=Adb.key(f);ok(k.getPublic().equals(k2.getPublic()),"key kept");ok(f.length()>1000,"key file");
    // broken key file: a new one is made, nothing crashes
    File g=new File(f+"x");Files.write(g.toPath(),new byte[900]);ok(Adb.key(g)!=null&&g.length()>1000,"damaged key replaced");
    ok(!Adb.up(5),"closed port");try{new Adb(5,k,1000,null);ok(false,"closed port should fail");}catch(IOException e){}
    stereo("{}");Adb a=open(k,5000);ok(asked[0]==1,"asked once");ok(a.banner.contains("A133"),"banner "+a.banner);ok(a.sh("pm list packages printspooler",3000).equals("package:com.android.printspooler\n"),"one command");ok(a.sh("big",5000).length()==100005,"long answer "+a.sh("big",5000).length());ok(a.sh("nonsense",3000).contains("not found"),"unknown");a.close();
    a=open(k2,5000);ok(asked[0]==0,"second time it isn't asked again");try{a.sh("slow",700);ok(false,"slow should time out");}catch(java.net.SocketTimeoutException e){}a.close();
    // everything on the short list, and nothing else
    a=open(k,5000);List<String> said=new ArrayList<String>();Setup s=setup(a,said);int count=0;for(Setup.App p:Setup.APPS)if(p.auto)count+=s.off(p).size();ok(count==8&&s.done.size()==8&&s.kept.isEmpty(),"eight packages off: "+s.done);
    for(Setup.App p:Setup.APPS)for(String q:p.pk)if(read().contains("\""+q+"\": "))ok(off(q)==p.auto,"state of "+q);for(String v:Setup.VITAL)if(read().contains("\""+v+"\": "))ok(!off(v),"vital "+v);
    ok(s.off(Setup.APPS[0]).isEmpty(),"already off is left alone");ok(s.settle(true),"home set");ok(read().contains("\"home\": \"com.rehan.cityhome/.Home\"")&&read().contains("\"policy\": null"),"home and dock");
    ok(s.on(new ArrayList<String>(s.done)).isEmpty(),"all back on");for(Setup.App p:Setup.APPS)for(String q:p.pk)ok(!off(q),"back on "+q);
    ok(s.on(Arrays.asList("com.tw.service","com.zjinnova.zlink")).isEmpty()&&!read().contains("pm enable com.tw.service"),"only listed apps are ever touched");
    boolean any=false;for(String v:Setup.VITAL)any|=Setup.allowed(v);ok(!any,"no vital part is on the list");ok(!read().contains("uninstall"),"never uninstalls");ok(!read().contains("pm clear"),"never clears data");a.close();
    // an app whose loss stops the reverse camera goes straight back on
    stereo("{\"secure\":false,\"breaks\":{\"com.tw.bug.report\":\"com.tw.reverse\"}}");a=open(k,5000);ok(asked[0]==0,"open stereo doesn't ask");s=setup(a,said);for(Setup.App p:Setup.APPS)if(p.auto)s.off(p);ok(!off("com.tw.bug.report")&&s.kept.contains("Factory bug reporter")&&s.done.size()==7,"put back what upset the camera");ok(read().contains("com.tw.reverse\""),"camera up");a.close();
    // the stereo refuses one
    stereo("{\"secure\":false,\"refuse\":[\"com.android.printspooler\"]}");a=open(k,5000);s=setup(a,said);for(Setup.App p:Setup.APPS)if(p.auto)s.off(p);ok(s.kept.contains("Printing")&&s.done.size()==7,"refusal is reported "+s.kept);a.close();
    // the driver doesn't tap Allow
    stereo("{\"allow\":false}");try{open(k,1500);ok(false,"should not connect");}catch(Adb.No e){ok(e.getMessage().equals("not allowed")&&asked[0]==1,"not allowed: "+e.getMessage());}
    // the driver takes a while
    stereo("{\"think\":4}");a=open(k,9000);ok(asked[0]==1,"waits for a slow tap");a.close();
    // half the apps are missing, as on another stereo
    stereo("{\"secure\":false,\"pk\":{\"com.tw.bug.report\":true,\"com.tw.service\":true}}");a=open(k,5000);s=setup(a,said);for(Setup.App p:Setup.APPS)if(p.auto)s.off(p);ok(s.done.size()==1&&s.kept.isEmpty(),"missing apps are skipped");a.close();
    // the connection drops halfway
    stereo("{\"secure\":false}");a=open(k,5000);d.destroy();Thread.sleep(300);try{a.sh("pm list packages",2000);ok(false,"dropped");}catch(IOException e){}a.close();
    // something else is on that port
    final java.net.ServerSocket w=new java.net.ServerSocket(5698);new Thread(){public void run(){try{java.net.Socket c=w.accept();c.getOutputStream().write("HTTP/1.1 400 Bad Request\r\n\r\n12345678901234567890".getBytes());}catch(Exception e){}}}.start();port=5698;try{open(k,1000);ok(false,"not adb");}catch(Adb.No e){ok(e.getMessage().equals("not adb"),"not adb: "+e.getMessage());}
    for(File q:new File("/tmp").listFiles())if(q.getName().matches("adbd56.*log"))ok(!new String(Files.readAllBytes(q.toPath())).contains("PROTOCOL"),"protocol error in "+q);
    d.destroy();System.out.println((bad==0?"ALL OK ":"BAD "+bad+" of ")+n);System.exit(bad);}
}
