package android.os;import java.util.*;
/** Runs in real time, but fifty times faster for anything delayed. */
public class Handler{final Timer t=new Timer(true);final Map<Runnable,TimerTask> m=new HashMap<Runnable,TimerTask>();public synchronized boolean postDelayed(final Runnable r,long d){TimerTask k=new TimerTask(){public void run(){r.run();}};m.put(r,k);t.schedule(k,d/50);return true;}public boolean post(Runnable r){return postDelayed(r,0);}public synchronized void removeCallbacks(Runnable r){TimerTask k=m.remove(r);if(k!=null)k.cancel();}}
