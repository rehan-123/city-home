import com.rehan.cityhome.*;import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.ImageIO;
/** Records a walkthrough with the launcher's own drawing code and clip order: start-up, home, tap the car, set off, brake, stop, goodbye. */
public class Demo{
  static BufferedOutputStream out;static byte[] row=new byte[1280*720*3];
  /** Straight to the encoder as raw pixels, so the recording adds no loss of its own. */
  static void raw(BufferedImage b)throws Exception{int[] p=b.getRGB(0,0,1280,720,null,0,1280);for(int i=0,k=0;i<p.length;i++){row[k++]=(byte)(p[i]>>16);row[k++]=(byte)(p[i]>>8);row[k++]=(byte)p[i];}out.write(row);}
  static int[][] T;static int seg=Cut.INTRO,at=0;static float acc=0;static BufferedImage prev;
  static void cut(Stage q,int k,BufferedImage now){q.dissolve(now,k);seg=k;at=0;q.seg=k;}
  public static void main(String[] a)throws Exception{out=new BufferedOutputStream(new FileOutputStream(a[0]),1<<20);Shot s=new Shot();Ui u=new Ui();Stage q=u.stage;Shot.load(q);Shot.icons(u);T=Cut.table(new String(java.nio.file.Files.readAllBytes(new File("assets/reel.txt").toPath())));
    u.time="11:48";u.date="Monday, 28 December";u.temp="17\u00b0";u.sky="Clear";u.wx=0;u.head="SE";u.dist="18.6";u.dur2="0:47";u.avg="24";u.media=true;u.playing=true;u.title="Sample song";u.artist="Sample artist";u.source="Music";u.pos=83000;u.dur=262000;q.fix=true;q.lights=1;q.reel=true;q.film=true;q.seg=seg;q.up=0;
    int F=30,n=0,cutting=-1;float ui=1;double end=40.6;
    for(;n<F*end;n++){float t=n/(float)F-8;                                           // 0 is when the start-up film ends
      if(q.film&&seg!=Cut.INTRO){q.film=false;q.up=0;}
      float v=t<14.5f?0:t<19.5f?(t-14.5f)/5*62:t<22?62:t<24?62-(t-22)*21:t<25?20:t<26.2f?20*(1-(t-25)/1.2f):0;q.speed=v;q.driving=t>15.4f&&t<27.2f;q.step(1f/F);
      BufferedImage now=ImageIO.read(new File("/home/claude/foot/fr/"+String.format("%04d.png",T[seg][0]+at)));
      if(Math.abs(t-6)<.5f/F)cut(q,Cut.DIVE,now);if(Math.abs(t-26.9f)<-1)break;if(q.bye<0&&t>=30.0f-8+5.2f&&t>=27.3f+0.0f&&t>=29.4f&&!q.byeFilm){q.bye=0;q.byeFilm=true;cut(q,Cut.BYE,now);}
      int c=q.film?-1:Cut.cut(seg,q.driving);if(c>=0&&c!=cutting){cutting=c;cut(q,c,now);}else if(c<0)cutting=-1;
      ui+=Math.signum((seg==Cut.DIVE?0:1)-ui)*Math.min(Math.abs((seg==Cut.DIVE?0:1)-ui),1f/F/(seg==Cut.DIVE?.35f:.6f));
      BufferedImage b=new BufferedImage(1280,720,1);Graphics2D g=b.createGraphics();g.drawImage(ImageIO.read(new File("/home/claude/foot/fr/"+String.format("%04d.png",T[seg][0]+at))),0,0,null);
      s.over(b,u,q.film?0:ui);raw(s.buf);
      acc+=seg==Cut.DRIVE?q.rate():1;while(acc>=1){acc-=1;if(++at>=T[seg][1]){int k=Cut.next(seg,q.driving);if(k!=seg||k!=Cut.BYE){seg=k;at=0;q.seg=k;}else at=T[seg][1]-1;}}
    }out.close();}}
