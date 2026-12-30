package android.content.pm;import java.nio.file.*;
public class PackageManager{public static final int MATCH_DEFAULT_ONLY=1;static String st(){try{return new String(Files.readAllBytes(Paths.get("/tmp/rd.json")));}catch(Exception e){return "";}}
 public ApplicationInfo getApplicationInfo(String p,int f)throws Exception{String s=st();if(!s.contains("\""+p+"\": "))throw new Exception("none");ApplicationInfo i=new ApplicationInfo();i.enabled=s.contains("\""+p+"\": true");return i;}
 public ResolveInfo resolveActivity(android.content.Intent i,int f){ResolveInfo r=new ResolveInfo();r.activityInfo.packageName=st().replaceAll("(?s).*\"home\": \"([^/]*)/.*","$1");return r;}}
