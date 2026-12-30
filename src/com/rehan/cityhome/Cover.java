package com.rehan.cityhome;
import java.util.*;
/**
 * Knows when the reverse camera is over this screen. The factory shows it in a window that Android doesn't report, so two public signs are
 * watched instead: Android's own notice that some app has opened a camera, and the factory's request to hide the status bar, which comes
 * a moment earlier. It only listens. No Android classes, so it can be tested off the car.
 */
final class Cover {
  /** Hold still this long after the camera closes, because parking often means reverse, forward, reverse. */
  static final long REST=1500,HINT=3000;
  boolean on;private final Set<String> busy=new HashSet<String>();private long hint=-1,free=-1;
  void camera(String id,boolean used,long now){if(used)busy.add(id);else busy.remove(id);look(now);}
  /** The hint alone counts for three seconds only: if no camera has opened by then, it was about something else. */
  void bar(boolean hidden,long now){hint=hidden?now:-1;look(now);}
  boolean look(long now){if(hint>=0&&now-hint>=HINT)hint=-1;boolean c=!busy.isEmpty()||hint>=0;if(c){on=true;free=-1;}else if(on){if(free<0)free=now;if(now-free>=REST){on=false;free=-1;}}return on;}
  /** Milliseconds until it is worth looking again, or -1. */
  long next(long now){return free>=0?Math.max(1,REST-(now-free)):busy.isEmpty()&&hint>=0?Math.max(1,HINT-(now-hint)):-1;}
}
