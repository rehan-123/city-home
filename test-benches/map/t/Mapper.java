package com.rehan.cityhome;
import java.awt.image.*;import java.io.*;import java.nio.file.*;import java.util.*;import javax.imageio.ImageIO;
/** The live map for previews: the stereo's own Pilot and World, fed from the sample map. */
public class Mapper{public final World w;public final Pilot p;long ask=0;int n=0;Random r=new Random(3);static Map<Long,Vt> dummy;
  public Mapper(double la,double lo,float dir)throws Exception{w=Pic.make();w.setMask(Pic.pix(ImageIO.read(new File("/home/claude/city/assets/map_cut.png"))));p=new Pilot(w);p.g.rest(la,lo,dir);p.step(.001f);Pic.feed(w);}
  public String road(){return p.g.road;}public boolean card,day;public float kmh(){return p.g.kmh;}public float drive(){return 0;}
  public BufferedImage step(float dt,int mode,boolean cut,float at,boolean brake,int sky,int acc,boolean tour,float kmh)throws Exception{p.mode=mode;p.cutOut=cut;p.cutAt=at;p.brake=brake;p.sky=sky;p.acc=acc;p.card=card;p.day=day;p.tour(tour,kmh);p.step(dt);if(n++%15==0)Pic.feed(w);w.draw(dt);return Pic.grab();}
  public void quiet(float dt,int mode,boolean cut,boolean tour,float kmh)throws Exception{p.mode=mode;p.cutOut=cut;p.tour(tour,kmh);p.step(dt);if(n++%30==0)Pic.feed(w);}
  public static int[] tint(int[] px){return new int[]{Tint.glow(px)};}public static void melt(int[] px,int n){Tint.melt(px,n);}
  public static float[] box(){return new float[]{Pilot.SC,640*(1-Pilot.SC)+Pilot.TX,360*(1-Pilot.SC)+Pilot.TY};}
}
