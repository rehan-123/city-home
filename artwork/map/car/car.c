// Ray-marched sedan seen from behind and above: small sprites for the map. gcc -O3 -march=native -ffast-math
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
typedef struct{float x,y,z;}V;
static V v(float a,float b,float c){V r={a,b,c};return r;}static V add(V a,V b){return v(a.x+b.x,a.y+b.y,a.z+b.z);}static V mul(V a,float k){return v(a.x*k,a.y*k,a.z*k);}static float dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;}
static V nrm(V a){return mul(a,1/sqrtf(dot(a,a)));}static V crs(V a,V b){return v(a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x);}
static float cl(float x,float a,float b){return x<a?a:x>b?b:x;}static float sst(float a,float b,float x){x=cl((x-a)/(b-a),0,1);return x*x*(3-2*x);}
static float smax(float a,float b,float k){float h=fmaxf(k-fabsf(a-b),0)/k;return fmaxf(a,b)+h*h*k*.25f;}static float smin(float a,float b,float k){return -smax(-a,-b,k);}
// monotone-ish curve through points
static float crv(const float (*p)[2],int n,float x){if(x<=p[0][0])return p[0][1];for(int i=1;i<n;i++)if(x<=p[i][0]){float t=(x-p[i-1][0])/(p[i][0]-p[i-1][0]);float m0=i>1?(p[i][1]-p[i-2][1])/(p[i][0]-p[i-2][0]):(p[i][1]-p[i-1][1])/(p[i][0]-p[i-1][0]),m1=i<n-1?(p[i+1][1]-p[i-1][1])/(p[i+1][0]-p[i-1][0]):(p[i][1]-p[i-1][1])/(p[i][0]-p[i-1][0]);float d=p[i][0]-p[i-1][0],t2=t*t,t3=t2*t;return (2*t3-3*t2+1)*p[i-1][1]+(t3-2*t2+t)*d*m0+(-2*t3+3*t2)*p[i][1]+(t3-t2)*d*m1;}return p[n-1][1];}
static const float BELT[][2]={{-2.30f,.98f},{-2.12f,1.045f},{-1.75f,1.06f},{-1.2f,1.03f},{-.3f,.985f},{.7f,.965f},{1.10f,.955f},{1.6f,.88f},{2.0f,.75f},{2.25f,.60f}};
static const float ROOF[][2]={{-1.98f,1.00f},{-1.72f,1.10f},{-1.30f,1.29f},{-.95f,1.405f},{-.45f,1.475f},{.05f,1.462f},{.42f,1.38f},{.85f,1.15f},{1.25f,.93f}};
static const float PLAN[][2]={{-2.26f,.60f},{-2.12f,.735f},{-1.85f,.815f},{-1.3f,.848f},{0,.848f},{1.3f,.845f},{1.75f,.80f},{2.05f,.70f},{2.24f,.50f}};
static float wheel(V p,float *hub){float d=1e9;*hub=1e9;for(int i=0;i<2;i++){float x=p.x-(i?1.33f:-1.27f),z=p.z-.315f,y=fabsf(p.y)-.745f;float r=sqrtf(x*x+z*z);float t=smax(r-.315f,fabsf(y)-.10f,.05f);float h=smax(r-.225f,fabsf(y-.02f)-.092f,.02f);d=fminf(d,t);*hub=fminf(*hub,h);}return d;}
static float body(V p,float *green){
  float ay=fabsf(p.y),w=crv(PLAN,9,p.x),z=p.z;
  float side=ay-w*(1-.10f*sst(.62f,1.05f,z)-.09f*sst(.45f,.16f,z))+.012f*expf(-powf((z-.80f)/.035f,2)); // a crease along the flank
  float top=(z-crv(BELT,10,p.x)-.035f*(1-ay*ay/(w*w)))*.93f,bot=.185f+.05f*sst(1.6f,2.2f,fabsf(p.x))-z;
  float back=-2.215f+.10f*sst(.62f,.30f,z)+.14f*sst(.90f,1.08f,z)*0+.05f*sst(.2f,.8f,ay)-p.x,front=p.x-2.21f+.28f*(ay*ay)+.12f*sst(.5f,.8f,z);
  float a=smax(smax(side,top,.10f),smax(bot,smax(back,front,.1f),.10f),.10f);
  // boot lip
  float lip=smax(smax(fabsf(p.x+2.10f)-.05f,fabsf(z-1.055f)-.016f,.03f),ay-.66f,.05f);a=smin(a,lip,.05f);
  for(int i=0;i<2;i++){float x=p.x-(i?1.33f:-1.27f),q=z-.32f;a=smax(a,-(smax(sqrtf(x*x+q*q)-.375f,.52f-ay,.02f)),.03f);}
  float hw=.79f-.40f*cl((z-.95f)/.53f,0,1.2f)*.62f;hw-=.10f*sst(-1.2f,-1.95f,p.x)+.05f*sst(.6f,1.2f,p.x);
  float g=smax((z-crv(ROOF,9,p.x)-.03f*(1-ay*ay/.5f))*.82f,smax((ay-hw)*.95f,.80f-z,.05f),.16f);g=smax(g,smax(-1.93f-p.x,p.x-1.22f,.05f),.05f);*green=g;
  float d=smin(a,g,.035f);
  V m=v(p.x-.78f,ay-.955f,z-1.02f);float mr=sqrtf(m.x*m.x*2.2f+m.y*m.y+m.z*m.z*2.0f)-.105f;d=fminf(d,mr*.6f);
  float fin=smax(fabsf(p.y)-.018f*(1.6f-cl((z-1.44f)/.06f,0,1.5f)),smax(smax(z-1.545f,1.36f-z,.01f),fabsf(p.x+.93f+(z-1.44f)*.7f)-.075f,.02f),.02f);d=fminf(d,fin);
  return d;}
static float map(V p){float g,h,w=wheel(p,&h);return fminf(body(p,&g),fminf(w,h));}
static V grad(V p){float e=.0025f;return nrm(v(map(v(p.x+e,p.y,p.z))-map(v(p.x-e,p.y,p.z)),map(v(p.x,p.y+e,p.z))-map(v(p.x,p.y-e,p.z)),map(v(p.x,p.y,p.z+e))-map(v(p.x,p.y,p.z-e))));}
// night studio: long soft light overhead, cool horizon, dark ground
static V env(V d){float up=d.z;V c=up>0?v(.030f,.040f,.060f):v(.010f,.011f,.014f);float hz=expf(-fabsf(up-.05f)*7);c=add(c,mul(v(.20f,.30f,.48f),hz*.55f));
  if(up>.02f){float x=d.x/up,y=d.y/up;float s=sst(1.15f,.55f,fabsf(y+.15f))*sst(3.6f,2.0f,fabsf(x+.3f));c=add(c,mul(v(1.0f,1.14f,1.40f),s*1.15f));float t=sst(.5f,.15f,fabsf(y-2.6f))*sst(4,2,fabsf(x));c=add(c,mul(v(1.f,.86f,.72f),t*1.2f));}return c;}
int main(int ac,char**av){int S=atoi(av[1]),N=atoi(av[2]);float pitch=atof(av[3]),span=atof(av[4]);int AA=4;FILE*f=fopen(av[5],"wb");float*im=malloc(sizeof(float)*S*S*7);
  for(int n=0;n<N;n++){float rel=(n-(N-1)/2)*(span*2/(N-1))*M_PI/180;float el=(90-pitch)*M_PI/180;
    // camera looks along its own forward; the car is turned right by rel
    float D=13.f;V fw=v(cosf(rel)*cosf(el),sinf(rel)*cosf(el),-sinf(el));V tgt=v(0,0,.45f);V eye=add(tgt,mul(fw,-D));V rt=nrm(crs(fw,v(0,0,1))),up=crs(rt,fw);float fov=.215f;
    #pragma omp parallel for schedule(dynamic)
    for(int j=0;j<S;j++)for(int i=0;i<S;i++){float A[7]={0};for(int q=0;q<AA*AA;q++){float px=((i+(q%AA+.5f)/AA)/S*2-1)*fov,py=(1-(j+(q/AA+.5f)/AA)/S*2)*fov;V d=nrm(add(fw,add(mul(rt,px),mul(up,py))));float t=D-3.4f;int hit=0;V p;for(int k=0;k<220;k++){p=add(eye,mul(d,t));float h=map(p);if(h<.0009f){hit=1;break;}t+=h*.62f;if(t>D+4)break;}
        if(!hit)continue;V nn=grad(p);float g,hb,w=wheel(p,&hb),b=body(p,&g);float ay=fabsf(p.y);
        V alb=v(.052f,.0014f,.0068f);float coat=1,met=.55f,em=0,br=0;V ec=v(0,0,0);
        if(w<b||hb<b){coat=.12f;met=0;alb=hb<=w?v(.045f,.047f,.052f):v(.012f,.012f,.013f);if(hb<=w){float x=p.x-(p.x>0?1.33f:-1.27f),z=p.z-.315f,a=atan2f(z,x);alb=mul(alb,.4f+1.3f*sst(.1f,.5f,cosf(a*5)));coat=.5f;}}
        else{ float belt=crv(BELT,10,p.x),roof=crv(ROOF,9,p.x);int glass=0;
          if(p.z>belt+.035f&&g<.012f){if(fabsf(nn.y)>.62f){if(p.z<roof-.085f&&p.x>-1.42f&&p.x<.88f&&fabsf(p.x+.30f)>.035f)glass=1;}else if(p.x<-.98f&&ay<.60f&&p.z<1.385f)glass=1;else if(p.x>.18f&&ay<.62f)glass=1;}
          if(glass){alb=v(.004f,.005f,.007f);met=0;coat=.55f;}
          else if(p.x<-1.70f&&p.z>.80f-.05f*sst(.45f,.8f,ay)&&p.z<.965f+.02f*ay&&ay>.40f+.10f*sst(.90f,.82f,p.z)&&nn.z<.75f){alb=v(.20f,.006f,.008f);met=0;coat=.8f;float bar=sst(.045f,.015f,fabsf(p.z-.885f));em=.55f+1.0f*bar;br=1;}
          else if(p.x<-2.0f&&ay<.41f&&fabsf(p.z-.945f)<.017f){alb=v(.6f,.62f,.66f);met=1;coat=1.2f;}
          else if(p.x<-2.0f&&ay<.25f&&p.z>.745f&&p.z<.865f){alb=v(.52f,.53f,.52f);met=0;coat=.25f;}
          else if(p.x<-1.9f&&p.z<.36f&&ay<.62f){alb=v(.012f,.012f,.014f);met=0;coat=.3f;}
          else if(p.x<-2.0f&&fabsf(p.z-.455f)<.022f&&ay>.50f&&ay<.70f){alb=v(.25f,.01f,.01f);em=.25f;}
          else if(p.x<-2.05f&&ay<.05f&&p.z>.97f&&p.z<1.025f){alb=v(.6f,.62f,.66f);coat=1;}
          else if(p.x>1.75f&&p.z>.60f&&p.z<.80f&&ay>.45f){alb=v(.5f,.55f,.6f);em=0;coat=1;}
          else if(fabsf(nn.y)>.6f&&(fabsf(p.x+.30f)<.006f||fabsf(p.x-.82f)<.006f||fabsf(p.x+1.18f)<.006f)&&p.z<belt&&p.z>.3f)alb=mul(alb,.15f);
          else if(fabsf(nn.y)>.6f&&fabsf(p.z-.86f)<.014f&&((p.x>-.52f&&p.x<-.36f)||(p.x>-1.10f&&p.x<-.94f+.0f))){alb=v(.6f,.62f,.66f);met=1;}}
        float ao=1,sc=1;for(int k=1;k<=5;k++){float h=.05f*k;ao-=sc*(h-map(add(p,mul(nn,h))))*1.6f;sc*=.72f;}ao=cl(ao,.12f,1);ao*=.45f+.55f*sst(0,.5f,p.z);
        V L=nrm(v(-.35f,-.35f,1.1f));float nl=cl(dot(nn,L)*.75f+.25f,0,1);V dif=mul(v(1.f,1.06f,1.16f),nl*1.25f*ao);dif=add(dif,mul(v(.20f,.27f,.40f),.55f*ao*(.6f-.4f*nn.x)));
        V r=add(d,mul(nn,-2*dot(d,nn)));float fr=.045f+.955f*powf(1-cl(-dot(d,nn),0,1),5);V e=env(r);
        // broad metallic sheen: average of a few directions round the reflection
        V sh=v(0,0,0);for(int k=0;k<6;k++){float a=k*1.0472f;V q=nrm(add(r,add(mul(v(cosf(a),sinf(a),0),.42f),v(0,0,.12f*(k&1)))));sh=add(sh,env(q));}sh=mul(sh,1.f/6);
        V c=v(alb.x*dif.x*(1-met*.4f),alb.y*dif.y*(1-met*.4f),alb.z*dif.z*(1-met*.4f));c=add(c,mul(v(alb.x*sh.x*2.6f,alb.y*sh.y*2.6f,alb.z*sh.z*2.6f),met*ao*.95f));c=add(c,mul(e,fr*coat*(.35f+.65f*ao)));
        c=add(c,mul(v(.95f,.018f,.012f),em*.60f));A[0]+=c.x;A[1]+=c.y;A[2]+=c.z;A[3]+=1;A[4]+=br*(.6f+em);}
      for(int k=0;k<7;k++)im[(j*S+i)*7+k]=A[k]/(AA*AA);}
    fwrite(im,4,S*S*7,f);}
  fclose(f);}
