// Studio shader. Paint is metallic maroon under clear coat; everything else keeps the photo and picks up reflections.
#include <math.h>
#include <float.h>
#include <string.h>
static inline float cl(float x,float a,float b){return x<a?a:x>b?b:x;} static inline float sm(float a,float b,float x){float k=cl((x-a)/(b-a),0,1);return k*k*(3-2*k);}
// L: [0]sweep x,[1]sweep strength,[2]key,[3]wall,[4]lamps,[5]brake,[6]exposure of paint,[7]wall azimuth,[8]second sweep x,[9]tail
static float boxl(float px,float py,float pz,const float*d,float bx,float by,float ax,float ay,float hz,float s){if(d[2]<.03f)return 0;float t=(hz-pz)/d[2],x=fabsf(px+d[0]*t-bx),y=fabsf(py+d[1]*t-by);return sm(ax+s,ax-s,x)*sm(ay+s,ay-s,y);}
static float env(const float*p,const float*d,const float*L,float rough){
  float s=.12f+rough*1.5f,e=0; float v=0;
  v+=1.25f*L[2]*boxl(p[0],p[1],p[2],d,0.f,-1.9f,3.4f,.42f,3.0f,s);        // long softbox over the near side
  v+=.95f*L[2]*boxl(p[0],p[1],p[2],d,.2f,.75f,2.6f,.50f,3.2f,s);          // and one over the roof
  if(L[1]>0){v+=1.5f*L[1]*boxl(p[0],p[1],p[2],d,L[0],-.6f,.26f,3.2f,2.8f,s*.8f);v+=.7f*L[1]*boxl(p[0],p[1],p[2],d,L[8],-.6f,.12f,3.2f,2.8f,s*.7f);}
  float h=sqrtf(d[0]*d[0]+d[1]*d[1])+1e-6f,el=d[2]/h,az=atan2f(d[1],d[0]); float c=.5f+.5f*cosf(az-L[7]);
  v+=L[3]*.85f*sm(.06f,.10f+rough*.3f,el)*sm(.30f+rough*.3f,.24f,el)*(.35f+.65f*c);float w1=.10f+rough*.35f; v+=L[3]*(.30f+.70f*c*c)*sm(-.02f-w1*.35f,.05f+w1*.35f,el)*expf(-powf(fmaxf(0,el-.10f)/(.20f+rough*.5f),1.4f))*.62f;
  if(d[2]<0)v+=.030f+.05f*expf(d[2]*7.f); else v+=.022f;
  return v;}
// The rig walks round with the camera: L[9] fades from the lights on one side of the car to the same lights on the other.
static float env2(const float*p,const float*d,const float*L,float rough){float m=L[9];if(m<=.001f)return env(p,d,L,rough);float a[3]={p[0],1.52f-p[1],p[2]},b[3]={d[0],-d[1],d[2]};float v=m*env(a,b,L,rough);return m>=.999f?v:v+(1-m)*env(p,d,L,rough);}
void shade(int W,int H,const float*zb,const float*uv,const float*C,const unsigned char*T,int tw,int th,int ch,float sc,const float*N,const float*Pw,const float*wt,int w,int h,const float*L,float*rgb,float*ow,float*oh){
  #pragma omp parallel for schedule(dynamic,8)
  for(int y=0;y<H;y++)for(int x=0;x<W;x++){int q=y*W+x;float*o=rgb+3*q;ow[q]=0;if(zb[q]>=FLT_MAX){o[0]=o[1]=o[2]=0;continue;}
    float u=cl(uv[2*q],0,w-1.001f),v=cl(uv[2*q+1],0,h-1.001f);int iu=u,iv=v;float fu=u-iu,fv=v-iv;float W4[4]={(1-fu)*(1-fv),fu*(1-fv),(1-fu)*fv,fu*fv};long id[4]={(long)iv*w+iu,(long)iv*w+iu+1,(long)(iv+1)*w+iu,(long)(iv+1)*w+iu+1};
    float n[3]={0,0,0},m[3]={0,0,0},p[3]={0,0,0},wg=0;for(int k=0;k<4;k++){for(int c=0;c<3;c++){n[c]+=W4[k]*N[6*id[k]+c];m[c]+=W4[k]*N[6*id[k]+3+c];p[c]+=W4[k]*Pw[3*id[k]+c];}wg+=W4[k]*wt[id[k]];}
    float t[24];float U=cl(u*sc,0,tw-1.001f),V=cl(v*sc,0,th-1.001f);int iU=U,iV=V;float a=U-iU,b=V-iV;const unsigned char*t0=T+((long)iV*tw+iU)*ch,*t1=t0+(long)tw*ch;for(int c=0;c<ch;c++)t[c]=((t0[c]*(1-a)+t0[c+ch]*a)*(1-b)+(t1[c]*(1-a)+t1[c+ch]*a)*b)/255.f;
    // t: 0-2 photo bgr, 3 paint, 4 gaps, 5 glass, 6 chrome, 7 head, 8-10 lamps/4, 11-13 brake/4, 14 mask
    float ln=1/sqrtf(n[0]*n[0]+n[1]*n[1]+n[2]*n[2]+1e-9f);for(int c=0;c<3;c++)n[c]*=ln;float vw[3]={C[0]-p[0],C[1]-p[1],C[2]-p[2]};float lv=1/sqrtf(vw[0]*vw[0]+vw[1]*vw[1]+vw[2]*vw[2]);for(int c=0;c<3;c++)vw[c]*=lv;
    float nv=n[0]*vw[0]+n[1]*vw[1]+n[2]*vw[2];float an=fmaxf(nv,.04f),r[3];for(int c=0;c<3;c++)r[c]=2*nv*n[c]-vw[c];
    float f5=powf(1-cl(an,0,1),5),E=env2(p,r,L,.06f),B=env2(p,r,L,.95f),top=.5f+.5f*n[2],ph=.114f*t[0]+.587f*t[1]+.299f*t[2];
    float paint=t[3],glass=t[5],chr=t[6],hd=t[7],rest=cl(1-paint-glass-chr-hd,0,1); static const float base[3]={.040f,.026f,.215f},hot[3]={.10f,.07f,.46f};
    float F=.25f+.74f*f5,lit=.12f+.52f*top*L[2]+1.0f*B; for(int c=0;c<3;c++){
      float pc=(base[c]*lit+hot[c]*B*B*.55f)*L[6]+F*E*1.05f; pc=pc*(.80f+.20f*t[4])*t[4]+.0f; pc=pc*.90f+t[c]*.10f*t[4];
      float gc=.010f+ph*.16f+(.07f+.80f*f5)*E*1.05f; float cc=t[c]*.45f+E*.62f+B*.12f; float hc=t[c]*(.45f+.5f*top)+(.05f+.5f*f5)*E*.8f; float rc=t[c]*(.45f+.75f*top*L[2]+.35f*B)+(.02f+.30f*f5)*E*.5f;
      o[c]=paint*pc+glass*gc+chr*cc+hd*hc+rest*rc+4*t[8+c]*L[4]+4*t[11+c]*L[5];}
    float mv=(m[0]*vw[0]+m[1]*vw[1]+m[2]*vw[2])/sqrtf(m[0]*m[0]+m[1]*m[1]+m[2]*m[2]+1e-9f);ow[q]=wg*(t[14]>.35f?t[14]:0)*sm(-.03f,.10f,mv); oh[q]=p[2];}
}
