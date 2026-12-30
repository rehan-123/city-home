import com.rehan.cityhome.*;import java.awt.*;import java.awt.geom.*;import java.awt.image.*;import java.io.*;import javax.imageio.ImageIO;
/** Records a walkthrough of 5.0 with the launcher's own code: start-up film, parked over the map, a drive, stop, Maps, goodbye. */
public class Walk{
  static BufferedImage was;static float k(float a,float b,float x){float q=Math.max(0,Math.min(1,(x-a)/(b-a)));return q*q*(3-2*q);}
  static void lay(Graphics2D g,BufferedImage b,float a){if(a<=0)return;g.setComposite(AlphaComposite.getInstance(3,Math.min(1,a)));g.drawImage(b,0,0,null);g.setComposite(AlphaComposite.SrcOver);}
  public static void main(String[] a)throws Exception{Demo.out=new BufferedOutputStream(new FileOutputStream(a[0]),1<<20);Shot s=new Shot();Ui u=Mock.ui();Stage q=u.stage;u.place="Z\u00fcrich, sample map";u.map=false;Mock.art(u,(BufferedImage)Mock.cover(0));u.dist="0.0";u.dur2="0:00";u.avg="0";u.head="W";
    int[][] T=Cut.table(new String(java.nio.file.Files.readAllBytes(new File("assets/reel.txt").toPath())));Mapper m=new Mapper(47.3752,8.5268,285);int F=30,seg=Cut.INTRO,at=0;float mapA=0,uiA=0,cutK=0,stopAt=1e9f;double km=0,secs=0;q.up=0;q.shown=0;q.speed=0;boolean bye=false;float from=a.length>1?Float.parseFloat(a[1]):0,end=a.length>2?Float.parseFloat(a[2]):54;BufferedImage snap=null;float snapK=0;
    for(int n=0;n<F*54;n++){float t=n/(float)F;boolean show=t>=from&&t<end;
      if(seg==Cut.INTRO&&at>=T[seg][1]){seg=Cut.WAKE;at=0;q.up=0;q.lights=1;}if(seg==Cut.WAKE&&at>=T[seg][1]){seg=Cut.PARK;at=0;}if(seg==Cut.PARK&&at>=T[seg][1])at=0;
      float g=t-15;float v=g<0?0:g<6?g*8:g<10?48:g<11.6f?48-(g-10)*17:g<13?21:g<18?21+(g-13)*8.6f:g<22?64:g<26.5f?64*(1-(g-22)/4.5f):0;boolean drv=g>1.2f&&g<28.2f;q.speed=v;q.driving=drv;q.lights=1;if(seg!=Cut.INTRO)q.step(1f/F);q.speed=v;
      km+=v/3.6/F/1000;if(v>0)secs+=1.0/F;u.dist=String.format("%.1f",km);u.dur2="0:"+String.format("%02d",(int)(secs/60));u.avg=""+(secs>3?Math.round(km/secs*3600):0);u.pos=(long)(83000+t*1000);if(t>=25&&u.title.startsWith("Sample song")){u.title="Another sample song";u.pos=0;Mock.art(u,(BufferedImage)Mock.cover(1));}if(t>=25)u.pos=(long)((t-25)*1000);
      u.turn=t>31&&t<36.6f?new String[]{Math.max(20,Math.round((36.6f-t)*38/10)*10)+" m","Sample turn from Google Maps","4 min"}:null;m.card=u.turn!=null;
      boolean plan=t>=45&&t<48.6f;if(plan&&u.isHome()){u.go("maps");u.enter=0;u.home="1,2";}if(!plan&&!u.isHome()){u.go("home");u.enter=1;}if(u.enter<1)u.enter=Math.min(1,u.enter+.2f);
      if(t>=50&&!bye){bye=true;snap=null;q.bye=0;seg=Cut.BYE;at=0;}if(bye){q.byeFilm=true;q.reel=true;q.live=1;}
      boolean full=seg==Cut.INTRO||bye;mapA+=Math.max(-1f/F/.28f,Math.min(1f/F/.8f,(full||(seg==Cut.WAKE&&at<27)?0:1)-mapA));u.map=!full;uiA+=Math.max(-1f/F/.3f,Math.min(1f/F/.6f,(seg==Cut.INTRO?0:1)-uiA));
      BufferedImage mp=null;if(!full||mapA>0){if(show)mp=m.step(1f/F,plan?3:drv?2:1,!drv&&!plan,seg==Cut.PARK?at/10f:0,q.brake>.4f,u.tint,u.t().acc,v>0&&g>0,v);else m.quiet(1f/F,plan?3:drv?2:1,!drv&&!plan,v>0&&g>0,v);}u.road=drv?m.road():"";
      if(show){BufferedImage b=seg==Cut.BYE&&at>=T[seg][1]?new BufferedImage(1280,720,1):Mock.film(T[seg][0]+Math.min(at,T[seg][1]-1),full);Graphics2D gg=b.createGraphics();if(mp!=null)lay(gg,mp,mapA);s.over(b,u,uiA);Demo.raw(s.buf);if(n%150==0)System.out.println("at "+t+" s, "+m.road());}
      at++;}
    Demo.out.close();}}
