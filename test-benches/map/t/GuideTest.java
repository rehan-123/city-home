package com.rehan.cityhome;
import java.nio.file.*;import java.util.*;import java.io.*;
public class GuideTest{static void ok(boolean b,String m){if(!b)throw new RuntimeException(m);}
 public static void main(String[] a)throws Exception{List<Vt> l=new ArrayList<>();for(File f:new File("/home/claude/map/data/t").listFiles()){String[] q=f.getName().split("_");int x=Integer.parseInt(q[0]),y=Integer.parseInt(q[1]);if(Math.abs(x-8580)<=4&&Math.abs(y-5737)<=4)l.add(Vt.read(x,y,Files.readAllBytes(f.toPath())));}
  Random r=new Random(5);double worst=0;for(int run=0;run<12;run++){Guide g=new Guide(),s=new Guide();g.map(l);s.map(l);double la=47.36+r.nextDouble()*.05,lo=8.50+r.nextDouble()*.06;Guide.Tour t=new Guide.Tour(s,Vt.wx(lo),Vt.wy(la),r.nextInt(360));double sum=0,mx=0,jump=0,off=0;int n=0;String names="";double lx=0,ly=0;float tk=0;double m=0;
    for(int i=0;i<30*150;i++){float k=Math.min(48,i/30f*6);t.go(k/3.6/30);if(t.lost)break;m=1/Guide.metre(t.y);if(i%30==0){double e=r.nextGaussian()*4/m,f=r.nextGaussian()*4/m;g.fix(Vt.lat(t.y+f),(t.x+e)*360-180,(float)(t.dir+r.nextGaussian()*4),true,k,6,.0f);}g.step(1/30f);
      if(i>120){double d=Math.hypot(g.x-t.x,g.y-t.y)*m;sum+=d;mx=Math.max(mx,d);n++;double st=Math.hypot(g.x-lx,g.y-ly)*m;jump=Math.max(jump,st);if(i%90==0&&g.road.length()>0&&!names.endsWith(g.road+" "))names+=g.road+" ";}lx=g.x;ly=g.y;}
    System.out.printf("run %d: %s followed %.0f s, mean error %.1f m, worst %.1f m, biggest step %.2f m, trail %d, %s%n",run,t.lost?"dead end,":"",n/30f,n>0?sum/n:0,mx,jump,g.ways,names.length()>90?names.substring(0,90):names);ok(jump<2.5,"smooth");worst=Math.max(worst,n>0?sum/n:0);}
  ok(worst<9,"mean error "+worst);System.out.println("guide tests passed");}}
