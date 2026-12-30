package android.media.audiofx;
/** Compile-time outline only (Android 9+). The real class comes from the stereo. */
public final class DynamicsProcessing extends AudioEffect {
  public DynamicsProcessing(int priority,int session,Config cfg){super();}
  public static class Stage{} public static class BandStage extends Stage{} public static class BandBase{}
  public static final class Config{public static final class Builder{public Builder(int variant,int channels,boolean preEq,int preBands,boolean mbc,int mbcBands,boolean postEq,int postBands,boolean limiter){}
    public Builder setPreferredFrameDuration(float ms){return this;}public Builder setPreEqAllChannelsTo(Eq e){return this;}public Builder setLimiterAllChannelsTo(Limiter l){return this;}public Config build(){return null;}}}
  public static final class Eq extends BandStage{public Eq(boolean inUse,boolean enabled,int bands){}public void setBand(int i,EqBand b){}}
  public static final class EqBand extends BandBase{public EqBand(boolean enabled,float cutoff,float gain){}}
  public static final class Limiter extends Stage{public Limiter(boolean inUse,boolean enabled,int link,float attack,float release,float ratio,float threshold,float post){}}
  public void setPreEqBandAllChannelsTo(int i,EqBand b){}public void setInputGainbyChannel(int ch,float db){}
}
