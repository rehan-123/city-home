// Small z-buffer renderer: draws a photo mesh from any camera, giving depth and where in the photo each pixel came from.
#include <math.h>
#include <stdlib.h>
#include <string.h>
#include <float.h>
static inline float mn(float a,float b){return a<b?a:b;} static inline float mx(float a,float b){return a>b?a:b;}
// P: h*w*3 car coords, ok: h*w bytes, R: car->camera rows (right, down, forward), C: camera position
void raster(const float*P,const unsigned char*ok,int w,int h,int st,const float*R,const float*C,float f,float cx,float cy,int W,int H,float*zb,float*uv,int mirror,float gz){
  int gw=(w-1)/st+1,gh=(h-1)/st+1; float*S=malloc(sizeof(float)*3*gw*gh);
  #pragma omp parallel for
  for(int j=0;j<gh;j++)for(int i=0;i<gw;i++){const float*p=P+3*((long)j*st*w+i*st);float x=p[0]-C[0],y=p[1]-C[1],z=(mirror?2*gz-p[2]:p[2])-C[2];float*s=S+3*(j*gw+i);float Z=R[6]*x+R[7]*y+R[8]*z;s[2]=Z;if(Z>.2f){s[0]=f*(R[0]*x+R[1]*y+R[2]*z)/Z+cx;s[1]=f*(R[3]*x+R[4]*y+R[5]*z)/Z+cy;}}
  for(int j=0;j<W*H;j++)zb[j]=FLT_MAX;
  #pragma omp parallel num_threads(2)
  {
  #pragma omp for schedule(static,1)
  for(int half=0;half<2;half++){int Y0=half*H/2,Y1=half?H:H/2;
  for(int j=0;j<gh-1;j++)for(int i=0;i<gw-1;i++){long a=(long)j*st*w+i*st;if(!ok[a]||!ok[a+st]||!ok[a+(long)st*w]||!ok[a+(long)st*w+st])continue;
    int id[4]={j*gw+i,j*gw+i+1,(j+1)*gw+i,(j+1)*gw+i+1};float U[4]={i*st,i*st+st,i*st,i*st+st},Vv[4]={j*st,j*st,j*st+st,j*st+st};
    for(int t=0;t<2;t++){int k0=t?1:0,k1=t?3:1,k2=2;float*A=S+3*id[k0],*B=S+3*id[k1],*D=S+3*id[k2];if(A[2]<=.2f||B[2]<=.2f||D[2]<=.2f)continue;
      float x0=mn(A[0],mn(B[0],D[0])),x1=mx(A[0],mx(B[0],D[0])),y0=mn(A[1],mn(B[1],D[1])),y1=mx(A[1],mx(B[1],D[1]));int ix0=(int)ceilf(mx(x0,0)),ix1=(int)floorf(mn(x1,W-1)),iy0=(int)ceilf(mx(y0,Y0)),iy1=(int)floorf(mn(y1,Y1-1));if(ix0>ix1||iy0>iy1)continue;
      float det=(B[0]-A[0])*(D[1]-A[1])-(D[0]-A[0])*(B[1]-A[1]);if(fabsf(det)<1e-9f)continue;float id2=1/det;
      for(int y=iy0;y<=iy1;y++)for(int x=ix0;x<=ix1;x++){float px=x-A[0],py=y-A[1],b1=(px*(D[1]-A[1])-(D[0]-A[0])*py)*id2,b2=((B[0]-A[0])*py-px*(B[1]-A[1]))*id2;if(b1<-1e-4f||b2<-1e-4f||b1+b2>1.0001f)continue;float z=A[2]+b1*(B[2]-A[2])+b2*(D[2]-A[2]);int q=y*W+x;if(z<zb[q]){zb[q]=z;uv[2*q]=U[k0]+b1*(U[k1]-U[k0])+b2*(U[k2]-U[k0]);uv[2*q+1]=Vv[k0]+b1*(Vv[k1]-Vv[k0])+b2*(Vv[k2]-Vv[k0]);}}}}}
  }
  free(S);}
