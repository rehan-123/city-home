package com.rehan.cityhome;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
/** Trip computer. Listens to GPS only while the stereo is awake, and stops itself when the car is parked. */
public class Ride extends Service implements LocationListener {
  static final Trip trip=new Trip();static float kmh,bearing,acc;static double alt,lat,lon;static long at,took;static boolean turned,high,home,loaded;static Runnable onFix;
  static final long IDLE=20*60000L;
  private LocationManager lm;private long busy,saved;private final Handler hd=new Handler(Looper.getMainLooper());
  private final BroadcastReceiver off=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){stopSelf();}};
  private final Runnable check=new Runnable(){public void run(){if(home)busy=SystemClock.elapsedRealtime();if(SystemClock.elapsedRealtime()-busy>IDLE)stopSelf();else hd.postDelayed(this,60000);}};

  static void start(Context c){
    if(c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;
    try{Context.class.getMethod("startForegroundService",Intent.class).invoke(c,new Intent(c,Ride.class));}catch(Throwable t){}}
  static void load(Context c){if(loaded)return;loaded=true;SharedPreferences p=c.getSharedPreferences("trip",0);trip.metres=p.getFloat("m",0);trip.movingMs=p.getLong("t",0);trip.maxKmh=p.getFloat("x",0);trip.lastMove=p.getLong("l",0);}
  static void save(Context c){c.getSharedPreferences("trip",0).edit().putFloat("m",(float)trip.metres).putLong("t",trip.movingMs).putFloat("x",trip.maxKmh).putLong("l",trip.lastMove).putString("at",at>0?lat+" "+lon+" "+bearing:c.getSharedPreferences("trip",0).getString("at","")).apply();}
  /** Where the car was last seen: latitude, longitude, heading. Kept on the stereo only. */
  static double[] last(Context c){try{String[] q=c.getSharedPreferences("trip",0).getString("at","").split(" ");return new double[]{Double.parseDouble(q[0]),Double.parseDouble(q[1]),Double.parseDouble(q[2])};}catch(Exception e){return null;}}

  @Override public IBinder onBind(Intent i){return null;}
  @Override public void onCreate(){super.onCreate();load(this);busy=SystemClock.elapsedRealtime();front();
    IntentFilter f=new IntentFilter(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SHUTDOWN);f.addAction(Log2.POWER[2]);f.addAction(Log2.POWER[4]);registerReceiver(off,f);
    lm=(LocationManager)getSystemService(LOCATION_SERVICE);trip.pause();
    try{lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,500,0,this,Looper.getMainLooper());}catch(Throwable t){}
    hd.postDelayed(check,60000);}
  @Override public int onStartCommand(Intent i,int f,int id){front();return START_NOT_STICKY;}
  private void front(){Notification.Builder b;
    try{ // Android 8+ notification channel, reached by name because this app builds against an older SDK
      Class<?> ch=Class.forName("android.app.NotificationChannel");Object o=ch.getConstructor(String.class,CharSequence.class,int.class).newInstance("trip","Trip computer",1);
      NotificationManager.class.getMethod("createNotificationChannel",ch).invoke(getSystemService(NOTIFICATION_SERVICE),o);
      b=Notification.Builder.class.getConstructor(Context.class,String.class).newInstance(this,"trip");}catch(Throwable t){b=new Notification.Builder(this);}
    startForeground(7,b.setSmallIcon(R.mipmap.ic).setContentTitle("City Home").setContentText("Trip computer").setOngoing(true).build());}
  @Override public void onDestroy(){super.onDestroy();hd.removeCallbacks(check);try{lm.removeUpdates(this);}catch(Throwable t){}unregisterReceiver(off);trip.pause();save(this);kmh=0;at=0;if(onFix!=null)onFix.run();}

  @Override public void onLocationChanged(Location l){
    if(l.hasAccuracy()&&l.getAccuracy()>80)return;
    long up=l.getElapsedRealtimeNanos()/1000000;float k=l.hasSpeed()?l.getSpeed()*3.6f:0;if(k<2)k=0;if(k>260)return;
    kmh=k;acc=l.getAccuracy();at=SystemClock.elapsedRealtime();took=up;lat=l.getLatitude();lon=l.getLongitude();high=l.hasAltitude();alt=l.getAltitude();if(l.hasBearing()&&k>=3){bearing=l.getBearing();turned=true;}
    trip.fix(System.currentTimeMillis(),up,lat,lon,k);if(k>0)busy=at;if(at-saved>15000){saved=at;save(this);}
    if(onFix!=null)onFix.run();}
  @Override public void onStatusChanged(String p,int s,Bundle b){}
  @Override public void onProviderEnabled(String p){}
  @Override public void onProviderDisabled(String p){}
}
