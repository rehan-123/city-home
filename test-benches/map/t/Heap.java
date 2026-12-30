package com.rehan.cityhome;
import java.io.*;import java.nio.file.*;import java.util.*;
public class Heap{public static void main(String[] a)throws Exception{Runtime r=Runtime.getRuntime();List<Vt> l=new ArrayList<>();for(int i=0;i<5;i++)System.gc();long b=r.totalMemory()-r.freeMemory();for(int x=8578;x<8581;x++)for(int y=5736;y<5739;y++)l.add(Vt.read(x,y,Files.readAllBytes(new File("/home/claude/map/data/t/"+x+"_"+y+"_.pbf").toPath())));for(int i=0;i<5;i++)System.gc();System.out.println(l.size()+" of the densest squares keep "+((r.totalMemory()-r.freeMemory()-b)>>20)+" MB");}}
