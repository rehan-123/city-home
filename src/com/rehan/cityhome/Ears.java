package com.rehan.cityhome;
import android.app.Notification;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.service.notification.*;
/**
 * Lets the home screen see what is playing, restarts the trip computer on wake, and keeps the power diary.
 * It reads one notification only, and only if that is switched on: the turn-by-turn one from Google Maps.
 */
public class Ears extends NotificationListenerService {
  static final String MAPS="com.google.android.apps.maps";static String[] turn;static Bitmap pic;static long turnAt;static Runnable onTurn;
  private final BroadcastReceiver on=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){String a=i.getAction();Log2.add(c,a.substring(a.lastIndexOf('.')+1));
    if(a.equals(Intent.ACTION_SCREEN_ON)||a.endsWith("ACC_ON")||a.endsWith("DO_WAKEUP")){Ride.start(Ears.this);Home.sound(Ears.this);}}};
  @Override public void onCreate(){super.onCreate();Log2.add(this,"service started, "+SystemClock.elapsedRealtime()/1000+" s after boot");registerReceiver(on,Log2.filter());Ride.start(this);Home.sound(this);}
  @Override public void onDestroy(){super.onDestroy();unregisterReceiver(on);}
  @Override public void onNotificationPosted(StatusBarNotification n){if(MAPS.equals(n.getPackageName()))step(n,false);}
  @Override public void onNotificationRemoved(StatusBarNotification n){if(MAPS.equals(n.getPackageName()))step(n,true);}
  private static String s(CharSequence c){return c==null?"":c.toString().trim();}
  /** The arrow can come dark, for a white background: turn it light. */
  static Bitmap light(Bitmap b){int w=b.getWidth(),h=b.getHeight();int[] p=new int[w*h];b.getPixels(p,0,w,0,0,w,h);long s=0,n=0;for(int c:p)if(c>>>24>128){n++;s+=((c>>16&255)*3+(c>>8&255)*6+(c&255))/10;}if(n==0||s/n>=95||n>w*h*.8f)return b;for(int i=0;i<p.length;i++)p[i]=(p[i]&0xff000000)|0xf2f3f5;return Bitmap.createBitmap(p,w,h,Bitmap.Config.ARGB_8888);}
  private void step(StatusBarNotification n,boolean gone){
    String[] t=null;Bitmap b=null;try{Notification q=n.getNotification();String c=q.category;if(getSharedPreferences("city",0).getBoolean("turns",false)&&n.isOngoing()&&(c==null||c.equals("navigation")||c.equals("transport"))){
        if(!gone){Bundle e=q.extras;String a=s(e.getCharSequence(Notification.EXTRA_TITLE));if(a.length()>0){t=new String[]{a,s(e.getCharSequence(Notification.EXTRA_TEXT)),s(e.getCharSequence(Notification.EXTRA_SUB_TEXT))};Icon i=q.getLargeIcon();Drawable d=i==null?null:i.loadDrawable(this);if(d!=null)b=light(Home.icon(d));}}}
      else if(!gone)return;}catch(Throwable x){return;}
    final String[] o=t;final Bitmap p=b;new Handler(Looper.getMainLooper()).post(new Runnable(){public void run(){turn=o;pic=p;turnAt=SystemClock.elapsedRealtime();if(onTurn!=null)onTurn.run();}});}
}
