package com.rehan.cityhome;
/** One look for the whole system. */
public final class Theme {
  public final String name;public final int bg,surf,surf2,line,ink,dim,acc,rim,warn;
  Theme(String n,int bg,int surf,int surf2,int ink,int dim,int acc,int rim){name=n;this.bg=bg;this.surf=surf;this.surf2=surf2;this.ink=ink;this.dim=dim;this.acc=acc;this.rim=rim;line=0x24ffffff&((ink&0xffffff)|0xff000000);warn=0xffe8a33d;}
  public static final Theme[] ALL={
    // Silver metal with the cool blue that's already in the car's reflections. Red is left for the lamps and warnings.
    new Theme("Nightfall",   0xff000000,0xff111418,0xff1c2128,0xfff2f3f5,0xff939aa3,0xff8fb6e6,0xff86b2f2),
    new Theme("Midnight",    0xff000000,0xff0f1215,0xff1a1f24,0xffe9ecef,0xff8b939b,0xffcfd6de,0xffc6d0dc),
    new Theme("Grand Touring",0xff000000,0xff17140f,0xff252019,0xfff5eddf,0xffa19687,0xffd8b98c,0xffe9b673),
    new Theme("Sport",       0xff000000,0xff121417,0xff1e2126,0xfff3f2ef,0xff949aa0,0xffe5232f,0xffff2c30)};
  public static int a(int c,float k){return (Math.round((c>>>24)*Math.max(0,Math.min(1,k)))<<24)|(c&0xffffff);}
}
