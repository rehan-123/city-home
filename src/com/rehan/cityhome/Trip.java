package com.rehan.cityhome;
/** Trip figures worked out from GPS fixes only. */
public final class Trip {
  public double metres=0;public long movingMs=0;public float maxKmh=0;public long lastMove=0;
  private long lastT=0;private double la,lo;
  static final long NEW_TRIP=30*60000L;
  /** wall: clock time, up: monotonic ms, kmh: GPS speed. */
  public void fix(long wall,long up,double lat,double lon,float kmh){
    boolean go=kmh>=2;
    if(go&&lastMove>0&&wall-lastMove>NEW_TRIP)reset();
    if(lastT>0&&up>lastT&&go){long dt=up-lastT;double d=dt<=5000?kmh/3.6*dt/1000.0:dist(la,lo,lat,lon);
      if(d/(dt/1000.0)<70){metres+=d;movingMs+=dt;}}
    if(go){lastMove=wall;if(kmh>maxKmh&&kmh<250)maxKmh=kmh;}
    lastT=up;la=lat;lo=lon;}
  public void reset(){metres=0;movingMs=0;maxKmh=0;}
  /** Call when GPS restarts, so a parked gap is never counted as driving. */
  public void pause(){lastT=0;}
  public float avg(){return movingMs<20000?0:(float)(metres/movingMs*3600);}
  static double dist(double a,double b,double c,double d){double x=Math.toRadians(d-b)*Math.cos(Math.toRadians((a+c)/2)),y=Math.toRadians(c-a);return Math.sqrt(x*x+y*y)*6371000;}
}
