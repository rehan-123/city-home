package com.rehan.cityhome;
/** Which clip of the car plays next. No Android classes, so the order can be tested off the car. */
public final class Cut {
  public static final int INTRO=0,PARK=1,LEAVE=2,DRIVE=3,WAKE=4,DIVE=5,BYE=6,N=7;
  public static final String[] NAME={"intro","park","leave","drive","wake","dive","bye"};
  /** What follows clip s once its last picture has been shown. */
  public static int next(int s,boolean moving){return s==BYE?BYE:s==LEAVE||s==DRIVE?(moving?DRIVE:WAKE):moving?LEAVE:s==INTRO?WAKE:PARK;}
  /** The clip to cut to straight away when the car sets off or stops, or -1 to let the present one carry on. */
  public static int cut(int s,boolean moving){boolean road=s==LEAVE||s==DRIVE;return moving==road||s==BYE?-1:moving?LEAVE:WAKE;}
  /** Reads "name first-picture pictures" lines. */
  public static int[][] table(String t){int[][] o=new int[N][];for(String l:t.trim().split("\\s*\n\\s*")){String[] q=l.split(" ");for(int i=0;i<N;i++)if(q[0].equals(NAME[i]))o[i]=new int[]{Integer.parseInt(q[1]),Integer.parseInt(q[2])};}for(int[] a:o)if(a==null||a[1]<2)throw new IllegalArgumentException("clip table");return o;}
}
