import com.rehan.cityhome.*;import java.awt.*;import java.awt.image.*;import java.nio.file.*;import java.util.*;import java.util.regex.*;
public class Fit{static Font[] F=new Font[2];
 public static void main(String[] a)throws Exception{F[0]=Font.createFont(0,new java.io.File("assets/light.ttf"));F[1]=Font.createFont(0,new java.io.File("assets/medium.ttf"));
  Graphics2D g=new BufferedImage(9,9,1).createGraphics();String s=new String(Files.readAllBytes(Paths.get("src/com/rehan/cityhome/Cc.java")),"UTF-8");
  Matcher m=Pattern.compile("l\\.add\\(r\\(\"(\\w+)\",(\\d),\"([^\"]*)\",(.*?)\\)\\)(?=;)").matcher(s);int n=0;
  while(m.find()){n++;String rest=m.group(4);int sub=0,val=0;String[] p=rest.split("\\)\\.val\\(|\\)\\.on\\(",2);
   for(String q:lits(p[0]))sub=Math.max(sub,g.getFontMetrics(F[0].deriveFont(21f)).stringWidth(q));if(rest.contains(".val("))for(String q:lits(p[1]))val=Math.max(val,g.getFontMetrics(F[1].deriveFont(25f)).stringWidth(q));
   int t=g.getFontMetrics(F[1].deriveFont(27f)).stringWidth(m.group(3)),ctl=m.group(2).equals("0")?0:110;int need=Math.max(t,sub)+Math.max(val+(ctl>0?40:0),ctl)+30;System.out.println((need>880?"TIGHT ":"ok    ")+need+"  "+m.group(3)+" | sub "+sub+" val "+val);}
  System.out.println(n+" rows");}
 static java.util.List<String> lits(String x){java.util.List<String> l=new ArrayList<>();Matcher m=Pattern.compile("\"([^\"]*)\"").matcher(x);while(m.find())l.add(m.group(1));return l;}}
