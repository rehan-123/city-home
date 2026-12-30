package com.rehan.cityhome;
/** Cuts a polygon with holes into triangles by clipping ears (after Mapbox's earcut, ISC licence). */
final class Ear {
  private float[] X=new float[256],Y=new float[256];private int[] V=new int[256],P=new int[256],N=new int[256];private int m;
  int[] out=new int[512];int n;
  private void tri(int a,int b,int c){if(n+3>out.length)out=java.util.Arrays.copyOf(out,out.length*2);out[n++]=V[a];out[n++]=V[b];out[n++]=V[c];}
  private int add(int v,float x,float y,int last){if(m==X.length){int q=m*2;X=java.util.Arrays.copyOf(X,q);Y=java.util.Arrays.copyOf(Y,q);V=java.util.Arrays.copyOf(V,q);P=java.util.Arrays.copyOf(P,q);N=java.util.Arrays.copyOf(N,q);}
    int i=m++;X[i]=x;Y[i]=y;V[i]=v;if(last<0){P[i]=N[i]=i;}else{N[i]=N[last];P[i]=last;P[N[last]]=i;N[last]=i;}return i;}
  private void del(int i){P[N[i]]=P[i];N[P[i]]=N[i];}
  private float area(int p,int q,int r){return (Y[q]-Y[p])*(X[r]-X[q])-(X[q]-X[p])*(Y[r]-Y[q]);}
  private boolean eq(int a,int b){return X[a]==X[b]&&Y[a]==Y[b];}
  /** p: x,y pairs. ends: where each ring stops, counted in points; the first ring is the outline, the rest are holes. */
  void cut(float[] p,int[] ends,int rings){
    n=0;m=0;if(rings<1||ends[0]<3)return;int o=ring(p,0,ends[0],true);if(o<0)return;
    if(rings>1){int[] h=new int[rings-1];int k=0;for(int i=1;i<rings;i++){int s=ends[i-1],e=ends[i];if(e-s<3)continue;int l=ring(p,s,e,false);if(l<0)continue;int q=l,left=l;do{if(X[q]<X[left]||(X[q]==X[left]&&Y[q]<Y[left]))left=q;q=N[q];}while(q!=l);h[k++]=left;}
      for(int i=1;i<k;i++){int v=h[i],j=i-1;while(j>=0&&X[h[j]]>X[v]){h[j+1]=h[j];j--;}h[j+1]=v;}
      for(int i=0;i<k;i++){int b=bridge(h[i],o);if(b>=0){int r=split(b,h[i]);filter(r,N[r]);o=filter(b,N[b]);}}}
    clip(o,0);}
  private int ring(float[] p,int s,int e,boolean cw){double a=0;for(int i=s,j=e-1;i<e;j=i++)a+=(p[j*2]-p[i*2])*(double)(p[i*2+1]+p[j*2+1]);int l=-1;
    if(cw==(a>0))for(int i=s;i<e;i++)l=add(i,p[i*2],p[i*2+1],l);else for(int i=e-1;i>=s;i--)l=add(i,p[i*2],p[i*2+1],l);
    if(l>=0&&eq(l,N[l])){int q=N[l];del(l);l=q;}return l;}
  private int filter(int s,int e){if(s<0)return s;if(e<0)e=s;int p=s;boolean again;int guard=0;do{again=false;if(p!=N[p]&&(eq(p,N[p])||area(P[p],p,N[p])==0)){int q=P[p];del(p);p=e=q;if(p==N[p])break;again=true;}else p=N[p];}while((again||p!=e)&&guard++<200000);return e;}
  private void clip(int ear,int pass){
    if(ear<0)return;int stop=ear;int guard=0;
    while(P[ear]!=N[ear]&&guard++<400000){int a=P[ear],c=N[ear];if(isEar(ear)){tri(a,ear,c);del(ear);ear=N[c];stop=N[c];continue;}ear=c;
      if(ear==stop){if(pass==0)clip(filter(ear,-1),1);else if(pass==1){ear=cure(filter(ear,-1));clip(ear,2);}else apart(ear);break;}}}
  private boolean in(float ax,float ay,float bx,float by,float cx,float cy,float x,float y){return (cx-x)*(ay-y)>=(ax-x)*(cy-y)&&(ax-x)*(by-y)>=(bx-x)*(ay-y)&&(bx-x)*(cy-y)>=(cx-x)*(by-y);}
  private boolean isEar(int b){int a=P[b],c=N[b];if(area(a,b,c)>=0)return false;float x0=Math.min(X[a],Math.min(X[b],X[c])),y0=Math.min(Y[a],Math.min(Y[b],Y[c])),x1=Math.max(X[a],Math.max(X[b],X[c])),y1=Math.max(Y[a],Math.max(Y[b],Y[c]));
    for(int p=N[c];p!=a;p=N[p])if(X[p]>=x0&&X[p]<=x1&&Y[p]>=y0&&Y[p]<=y1&&in(X[a],Y[a],X[b],Y[b],X[c],Y[c],X[p],Y[p])&&area(P[p],p,N[p])>=0)return false;return true;}
  private int cure(int s){int p=s;do{int a=P[p],b=N[N[p]];if(!eq(a,b)&&cross(a,p,N[p],b)&&inside(a,b)&&inside(b,a)){tri(a,p,b);del(p);del(N[p]);p=s=b;}p=N[p];}while(p!=s);return filter(p,-1);}
  private void apart(int s){int a=s;do{int b=N[N[a]];int g=0;while(b!=P[a]&&g++<3000){if(V[a]!=V[b]&&valid(a,b)){int c=split(a,b);a=filter(a,N[a]);c=filter(c,N[c]);clip(a,0);clip(c,0);return;}b=N[b];}a=N[a];}while(a!=s);}
  private int bridge(int h,int o){int p=o,r=-1;float hx=X[h],hy=Y[h],qx=Float.NEGATIVE_INFINITY;
    do{if(hy<=Y[p]&&hy>=Y[N[p]]&&Y[N[p]]!=Y[p]){float x=X[p]+(hy-Y[p])*(X[N[p]]-X[p])/(Y[N[p]]-Y[p]);if(x<=hx&&x>qx){qx=x;r=X[p]<X[N[p]]?p:N[p];if(x==hx)return r;}}p=N[p];}while(p!=o);
    if(r<0)return -1;int stop=r;float mx=X[r],my=Y[r],tm=Float.POSITIVE_INFINITY;p=r;
    do{if(hx>=X[p]&&X[p]>=mx&&hx!=X[p]&&in(hy<my?hx:qx,hy,mx,my,hy<my?qx:hx,hy,X[p],Y[p])){float t=Math.abs(hy-Y[p])/(hx-X[p]);if(inside(p,h)&&(t<tm||(t==tm&&X[p]>X[r]))){r=p;tm=t;}}p=N[p];}while(p!=stop);return r;}
  private boolean valid(int a,int b){return V[N[a]]!=V[b]&&V[P[a]]!=V[b]&&!hits(a,b)&&(inside(a,b)&&inside(b,a)&&mid(a,b)&&(area(P[a],a,P[b])!=0||area(a,P[b],b)!=0)||eq(a,b)&&area(P[a],a,N[a])>0&&area(P[b],b,N[b])>0);}
  private boolean cross(int a,int b,int c,int d){int o1=sg(area(a,b,c)),o2=sg(area(a,b,d)),o3=sg(area(c,d,a)),o4=sg(area(c,d,b));return o1!=o2&&o3!=o4||(o1==0&&on(a,c,b))||(o2==0&&on(a,d,b))||(o3==0&&on(c,a,d))||(o4==0&&on(c,b,d));}
  private static int sg(float v){return v>0?1:v<0?-1:0;}
  private boolean on(int p,int q,int r){return X[q]<=Math.max(X[p],X[r])&&X[q]>=Math.min(X[p],X[r])&&Y[q]<=Math.max(Y[p],Y[r])&&Y[q]>=Math.min(Y[p],Y[r]);}
  private boolean hits(int a,int b){int p=a;do{if(V[p]!=V[a]&&V[N[p]]!=V[a]&&V[p]!=V[b]&&V[N[p]]!=V[b]&&cross(p,N[p],a,b))return true;p=N[p];}while(p!=a);return false;}
  private boolean inside(int a,int b){return area(P[a],a,N[a])<0?area(a,b,N[a])>=0&&area(a,P[a],b)>=0:area(a,b,P[a])<0||area(a,N[a],b)<0;}
  private boolean mid(int a,int b){int p=a;boolean k=false;float x=(X[a]+X[b])/2,y=(Y[a]+Y[b])/2;do{if(((Y[p]>y)!=(Y[N[p]]>y))&&Y[N[p]]!=Y[p]&&(x<(X[N[p]]-X[p])*(y-Y[p])/(Y[N[p]]-Y[p])+X[p]))k=!k;p=N[p];}while(p!=a);return k;}
  private int split(int a,int b){int c=add(V[a],X[a],Y[a],-1),d=add(V[b],X[b],Y[b],-1),an=N[a],bp=P[b];N[a]=b;P[b]=a;N[c]=an;P[an]=c;N[d]=c;P[c]=d;N[bp]=d;P[d]=bp;return d;}
}
