package com.rehan.cityhome;
import android.media.audiofx.DynamicsProcessing;
/** A real ten-band equaliser on the stereo's main output mix (audio session 0), using Android's own Dynamics Processing effect. */
final class Dsp {
  private static final float[] MID={31,62,125,250,500,1000,2000,4000,8000,16000};
  private static DynamicsProcessing fx;static String note="";
  static float edge(int i){return i==9?20000:(float)Math.sqrt(MID[i]*MID[i+1]);}
  /** Applies the whole setting. Returns true when the stereo confirms the effect is on. */
  static synchronized boolean apply(float[] eq,float pre,float bal,boolean on){
    if(!on){if(fx!=null){try{fx.setEnabled(false);}catch(Throwable t){}release();}note="";return false;}
    try{
      if(fx!=null&&!fx.hasControl())release();
      if(fx==null){DynamicsProcessing.Eq e=new DynamicsProcessing.Eq(true,true,10);for(int i=0;i<10;i++)e.setBand(i,new DynamicsProcessing.EqBand(true,edge(i),eq[i]));
        fx=new DynamicsProcessing(100,0,new DynamicsProcessing.Config.Builder(0,2,true,10,false,0,false,0,true).setPreferredFrameDuration(10f).setPreEqAllChannelsTo(e)
          .setLimiterAllChannelsTo(new DynamicsProcessing.Limiter(true,true,0,1f,60f,10f,-1f,0f)).build());}
      for(int i=0;i<10;i++)fx.setPreEqBandAllChannelsTo(i,new DynamicsProcessing.EqBand(true,edge(i),eq[i]));
      fx.setInputGainbyChannel(0,pre-Math.max(0,bal)*2);fx.setInputGainbyChannel(1,pre-Math.max(0,-bal)*2);
      fx.setEnabled(true);boolean ok=fx.hasControl()&&fx.getEnabled();
      note=ok?"Active on the stereo's main output. Radio and calls may bypass it.":"Another sound app is holding the effect. Close it and try again.";return ok;
    }catch(Throwable t){release();note="This stereo refused the effect ("+t.getClass().getSimpleName()+").";return false;}}
  private static void release(){try{fx.release();}catch(Throwable t){}fx=null;}
}
