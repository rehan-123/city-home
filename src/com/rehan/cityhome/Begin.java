package com.rehan.cityhome;
/**
 * Tells a real start of the car from this screen merely coming back after a while in another app. Only a real start may open an app by itself
 * or touch Wi-Fi. Cranking drops and raises the ignition signal, so signals close together count as one. No Android classes.
 */
final class Begin {
  static final long SAME=20000,GOOD=90000;private long at=-1;private boolean fresh;
  /** An ignition signal, or the stereo has just started up. True if this is a new start. */
  boolean car(long now){boolean n=at<0||now-at>SAME;at=now;if(n)fresh=true;return n;}
  /** Used once per start, and only soon after it. */
  boolean take(long now){boolean f=fresh&&at>=0&&now-at<GOOD;fresh=false;return f;}
}
