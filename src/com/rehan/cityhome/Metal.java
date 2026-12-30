package com.rehan.cityhome;
/** Restyles another app's own icon as polished metal on the City tile. Works on plain pixels, so it can be tested off the stereo. */
public final class Metal {
  static float lum(int p){return (((p>>16)&255)*.30f+((p>>8)&255)*.59f+(p&255)*.11f)/255f;}
  static float far(int p,int q){float r=((p>>16)&255)-((q>>16)&255),g=((p>>8)&255)-((q>>8)&255),b=(p&255)-(q&255);return (float)Math.sqrt(r*r*.9f+g*g*1.2f+b*b*.7f)/255f;}
  static float sm(float a,float b,float x){float k=Math.max(0,Math.min(1,(x-a)/(b-a)));return k*k*(3-2*k);}
  /** src: n x n ARGB (not premultiplied). tile: n x n RGB. Returns the finished n x n tile. */
  public static int[] make(int[] src,int n,int[] tile){
    // 1. What is solid, and does it fill the whole square or disc (a plate) or is it a loose shape?
    int x0=n,y0=n,x1=-1,y1=-1,solid=0;for(int y=0;y<n;y++)for(int x=0;x<n;x++)if((src[y*n+x]>>>24)>100){solid++;x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);}
    if(x1<0)return tile.clone();
    int w=x1-x0+1,h=y1-y0+1;float fill=solid/(float)(w*h);boolean round=fill<.86f,plate=fill>.74f&&w>n*.55f&&h>n*.55f&&Math.abs(w-h)<n*.12f;
    float[] al=new float[n*n],br=new float[n*n];
    int bg=0;
    if(plate){ // The plate's own colour is the commonest one in a band just inside its edge.
      int[] cnt=new int[4096],sum=new int[4096*3];float cx=(x0+x1)/2f,cy=(y0+y1)/2f,R=Math.min(w,h)/2f;
      for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){int p=src[y*n+x];if((p>>>24)<200)continue;float d=Math.max(Math.abs(x-cx),Math.abs(y-cy))/R,e=(float)Math.hypot(x-cx,y-cy)/R;if(e>.97f||Math.min(d,e)<.58f)continue;int k=((p>>12)&0xf00)|((p>>8)&0xf0)|((p>>4)&15);cnt[k]++;sum[k*3]+=(p>>16)&255;sum[k*3+1]+=(p>>8)&255;sum[k*3+2]+=p&255;}
      int b=0;for(int i=1;i<4096;i++)if(cnt[i]>cnt[b])b=i;if(cnt[b]>0)bg=0xff000000|(sum[b*3]/cnt[b]<<16)|(sum[b*3+1]/cnt[b]<<8)|(sum[b*3+2]/cnt[b]);}
    float cover=0,lo=1,hi=0;
    float mx=(x0+x1)/2f,my=(y0+y1)/2f,rr=Math.min(w,h)/2f;
    for(int i=0;i<n*n;i++){int p=src[i];float a=(p>>>24)/255f;if(plate){float dx=Math.abs(i%n-mx),dy=Math.abs(i/n-my),e=(round?(float)Math.hypot(dx,dy):Math.max(dx,dy))/rr;a*=sm(.14f,.34f,far(p|0xff000000,bg))*(1-(round?sm(.80f,.88f,e):sm(.86f,.94f,e)));}al[i]=a;br[i]=lum(p);if(a>.5f){cover++;}}
    // Ignore stray extremes when stretching the tones.
    int[] hist=new int[64];int tot=0;for(int i=0;i<n*n;i++)if(al[i]>.6f){hist[Math.min(63,(int)(br[i]*64))]++;tot++;}
    if(tot>0){int c=0;for(int i=0;i<64;i++){c+=hist[i];if(c>tot*.04f){lo=i/64f;break;}}c=0;for(int i=63;i>=0;i--){c+=hist[i];if(c>tot*.04f){hi=(i+1)/64f;break;}}}
    boolean busy=plate&&(cover>n*n*.62f||cover<n*n*.012f);  // a picture, or a logo too faint to lift out: keep it whole, in grey
    if(busy){lo=1;hi=0;for(int i=0;i<n*n;i++){al[i]=(src[i]>>>24)/255f;if(al[i]>.6f){lo=Math.min(lo,br[i]);hi=Math.max(hi,br[i]);}}}
    // 2. The mark's box, so every logo ends up the same size on its tile.
    x0=n;y0=n;x1=-1;y1=-1;for(int y=0;y<n;y++)for(int x=0;x<n;x++)if(al[y*n+x]>.4f){x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);}
    if(x1<0)return tile.clone();
    float big=Math.max(x1-x0+1,y1-y0+1),size=n*(busy?.66f:.56f),k=big/size,ox=(x0+x1+1)/2f-n*k/2,oy=(y0+y1+1)/2f-n*(k/2)+n*k*.008f,span=Math.max(.001f,hi-lo);boolean flat=hi-lo<.16f;
    int[] out=new int[n*n];float[] A=new float[n*n],B=new float[n*n];
    int q=Math.max(1,(int)Math.ceil(k*1.4f));
    for(int y=0;y<n;y++)for(int x=0;x<n;x++){float a=0,b=0;int c=0;for(int j=0;j<q;j++)for(int i=0;i<q;i++){float u=(x+(i+.5f)/q)*k+ox-.5f,v=(y+(j+.5f)/q)*k+oy-.5f;int iu=(int)Math.floor(u),iv=(int)Math.floor(v);float fu=u-iu,fv=v-iv;
          for(int t=0;t<4;t++){int px=iu+(t&1),py=iv+(t>>1);float g=((t&1)==1?fu:1-fu)*((t>>1)==1?fv:1-fv);if(px<0||py<0||px>=n||py>=n)continue;float aa=al[py*n+px]*g;a+=aa;b+=aa*br[py*n+px];}c++;}
        A[y*n+x]=a/c;B[y*n+x]=a>0?b/a:0;}
    // 3. Metal: tone from the logo, a soft top-to-bottom falloff, a bright upper edge, a shadow below.
    float top=(n-(y1-y0+1)/k)/2f,hgt=(y1-y0+1)/k;
    for(int y=0;y<n;y++)for(int x=0;x<n;x++){int i=y*n+x;float a=A[i],s=y>2&&x>0?A[(y-3)*n+x]:0;float up=y>0?A[i-n]:0,dn=y<n-1?A[i+n]:0;
        float tone=flat?1:.52f+.48f*Math.max(0,Math.min(1,(B[i]-lo)/span));if(busy)tone*=.8f;float f=1-.26f*sm(0,1,(y-top)/Math.max(1,hgt)),edge=Math.max(0,a-up)*.35f-Math.max(0,a-dn)*.10f,v=Math.max(0,Math.min(1,1.02f*tone*f+edge));
        int p=tile[i];float sh=1-.55f*s*(1-a);int z=0;for(int c=16;c>=0;c-=8){float o=((p>>c)&255)/255f*sh*(1-a)+v*(c==0?1:c==8?.99f:.975f)*a;z|=Math.min(255,Math.round(o*255))<<c;}out[i]=0xff000000|z;}
    return out;}
}
