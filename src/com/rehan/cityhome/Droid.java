package com.rehan.cityhome;
import android.content.Context;
import android.graphics.*;
import java.util.*;
/** Draws the interface with Android's hardware-accelerated Canvas. */
final class Droid implements G {
  private static final Typeface[] TF=new Typeface[2];
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),pa=new Paint(Paint.FILTER_BITMAP_FLAG);final RectF r=new RectF();final Path tmp=new Path();final Matrix m=new Matrix();
  final Map<String,Path> cache=new HashMap<String,Path>();final Map<Object,BitmapShader> sh=new WeakHashMap<Object,BitmapShader>();final Map<Integer,ColorFilter> cf=new HashMap<Integer,ColorFilter>();
  Canvas c;
  Droid(Context x){pa.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));for(int i=0;i<2;i++)if(TF[i]==null)try{TF[i]=Typeface.createFromAsset(x.getAssets(),i==0?"light.ttf":"medium.ttf");}catch(Exception e){TF[i]=Typeface.DEFAULT;}}
  public void rect(float x,float y,float w,float h,float q,int col){if(col>>>24==0)return;p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(col);if(q<=0)c.drawRect(x,y,x+w,y+h,p);else{r.set(x,y,x+w,y+h);c.drawRoundRect(r,q,q,p);}}
  private Path get(String d,float sx,float sy){String key=d+sx;Path q=cache.get(key);if(q==null){final Path n=new Path();final float U=sx,V=sy;
      Svg.draw(d,new Svg.Pen(){public void m(float x,float y){n.moveTo(x*U,y*V);}public void l(float x,float y){n.lineTo(x*U,y*V);}
        public void c(float a,float b,float c,float d,float x,float y){n.cubicTo(a*U,b*V,c*U,d*V,x*U,y*V);}public void z(){n.close();}});
      if(cache.size()>200)cache.clear();cache.put(key,n);q=n;}return q;}
  private void line(int col,float st){p.setShader(null);p.setColor(col);if(st>0){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(st);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);}else p.setStyle(Paint.Style.FILL);}
  public void path(String d,float x,float y,float sx,float sy,int col,float st){if(col>>>24==0)return;line(col,st);c.save();c.translate(x,y);c.drawPath(get(d,sx,sy),p);c.restore();}
  private void set(float[] q,int n){tmp.rewind();tmp.moveTo(q[0],q[1]);for(int i=1;i<n;i++)tmp.lineTo(q[i*2],q[i*2+1]);}
  public void poly(float[] q,int n,int col,float st){set(q,n);line(col,st);c.drawPath(tmp,p);}
  public void quad(float[] q,int n,int a,int b,float y0,float y1){set(q,n);tmp.close();line(y0==y1?a:0xff000000,0);if(y0!=y1)p.setShader(new LinearGradient(0,y0,0,y1,a,b,Shader.TileMode.CLAMP));c.drawPath(tmp,p);p.setShader(null);}
  public void text(String s,float x,float y,float z,int w,int col,int al){if(col>>>24==0)return;p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(col);p.setTypeface(TF[w]);p.setTextSize(z);
    p.setTextAlign(al==1?Paint.Align.CENTER:al==2?Paint.Align.RIGHT:Paint.Align.LEFT);c.drawText(s,x,y,p);}
  public float width(String s,float z,int w){p.setTypeface(TF[w]);p.setTextSize(z);return p.measureText(s);}
  public void image(Object o,float x,float y,float w,float h,float q,float al){int A=Math.round(255*Math.max(0,Math.min(1,al)));if(A==0)return;Bitmap b=(Bitmap)o;p.setColor(0xffffffff);p.setAlpha(A);p.setStyle(Paint.Style.FILL);r.set(x,y,x+w,y+h);
    if(q<=0){p.setShader(null);c.drawBitmap(b,null,r,p);p.setAlpha(255);return;}
    BitmapShader s=sh.get(o);if(s==null){s=new BitmapShader(b,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);sh.put(o,s);}
    m.setScale(w/b.getWidth(),h/b.getHeight());m.postTranslate(x,y);s.setLocalMatrix(m);p.setShader(s);c.drawRoundRect(r,q,q,p);p.setShader(null);p.setAlpha(255);}
  public void strip(Object o,float x,float y,float w,float h,float f,float t,float al){if(o==null||t<=f||al<=.003f)return;c.save();c.clipRect(x+w*f,y,x+w*t,y+h);image(o,x,y,w,h,0,al);c.restore();}
  public void add(Object o,float x,float y,float w,float h,int tint,float al){int A=Math.round(255*Math.max(0,Math.min(1,al)));if(A==0)return;
    ColorFilter f=null;if(tint!=0xffffffff){f=cf.get(tint);if(f==null){f=new PorterDuffColorFilter(tint,PorterDuff.Mode.MULTIPLY);cf.put(tint,f);}}
    pa.setColorFilter(f);pa.setAlpha(A);r.set(x,y,x+w,y+h);c.drawBitmap((Bitmap)o,null,r,pa);}
}
