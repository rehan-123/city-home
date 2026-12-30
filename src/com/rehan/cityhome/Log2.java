package com.rehan.cityhome;
import android.content.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
/** Small diary of ignition, sleep and screen events, so the stereo's real power behaviour can be read back later. */
final class Log2 {
  static final String[] POWER={"com.unisound.intent.action.ACC_ON","com.unisound.intent.action.ACC_OFF","com.unisound.intent.action.DO_SLEEP","com.unisound.intent.action.DO_WAKEUP","com.unisound.intent.action.DO_SHUTDOWN"};
  static IntentFilter filter(){IntentFilter f=new IntentFilter();for(String s:POWER)f.addAction(s);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SHUTDOWN);return f;}
  static File dir(Context c){File f=c.getExternalFilesDir(null);return f!=null?f:c.getFilesDir();}
  static synchronized void add(Context c,String s){try{File f=new File(dir(c),"power.log");if(f.length()>60000)f.delete();FileWriter w=new FileWriter(f,true);w.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS ",Locale.US).format(new Date())+s+"\n");w.close();}catch(Throwable t){}}
}
