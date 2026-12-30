"""Places the enhanced layers on the home and driving frames and writes them for the app."""
import cv2,numpy as np
import layers2 as L
from layers2 import front,rear
D='/home/claude/city/car/'
FS,FX,FY=.385,348.1,168.8; FB=(240,128,800,450)
RS,RX,RY=.36,322,212;     RB=(280,170,704,396)
def place(a,x0,y0,s,S,X,Y,B,k=1):
    """layer (s pixels per photo pixel, starting at x0,y0) -> frame B at k times screen size"""
    q=S*k/s; b=a if abs(q-1)<1e-6 else cv2.resize(a,None,fx=q,fy=q,interpolation=cv2.INTER_AREA if q<1 else cv2.INTER_CUBIC); b=b if b.ndim==3 else b[...,None]
    b=cv2.warpAffine(b,np.float32([[1,0,(X+x0*S-B[0])*k],[0,1,(Y+y0*S-B[1])*k]]),(int(B[2]*k),int(B[3]*k)),flags=cv2.INTER_LINEAR); return b if b.ndim==3 else b[...,None]
def crisp(a,k=.35): return np.clip(a+(a-cv2.GaussianBlur(a,(0,0),.9).reshape(a.shape))*k,0,1.5)
def fade(a,k=1):
    h,w=a.shape[:2]; x=np.minimum(np.arange(w),w-1-np.arange(w))/(26*k); y=np.minimum(np.arange(h),h-1-np.arange(h))/(12*k); return a*(np.clip(x,0,1)[None,:]*np.clip(y,0,1)[:,None])[...,None].astype(np.float32)
def save(n,a,q=92): cv2.imwrite(D+n+'.jpg',np.clip(a*255+np.random.default_rng(3).random(a.shape[:2]+(1,))*.6,0,255).astype(np.uint8),[1,q])
def band(shape,c,w,lean): h,wd=shape[:2]; Y,X=np.mgrid[0:h,0:wd].astype(np.float32); X/=wd; Y/=h; return np.exp(-((X+lean*Y-c)/w)**2)[...,None]
if __name__=='__main__':
    s=2; b0=(-300,-110); d=front(s=s); f=lambda a:place(a,*b0,s,FS,FX,FY,FB)
    for n,k in(('f_key','key'),('f_rim','rim'),('f_lamps','lamps')): save(n,fade(crisp(f(d[k])) if k!='rim' else f(d[k])))
    b=cv2.resize(f(d['bright']),(480,270),interpolation=cv2.INTER_AREA); del d
    for i in range(12): save('f_sw%02d'%i,b*band(b.shape,.10+i/11*1.15,.10,.35),88)
    b0=(-20,-20); r,w=rear(s=s); f=lambda a:place(a,*b0,s,RS,RX,RY,RB)
    for n,k in(('r_key','key'),('r_rim','rim'),('r_lamps','lamps'),('r_brake','brake')): save(n,fade(crisp(f(r[k])) if k!='rim' else f(r[k])))
    b=cv2.resize(f(r['bright']),(440,248),interpolation=cv2.INTER_AREA); del r
    for i in range(8): save('r_sw%d'%i,b*band(b.shape,1.02-i/7*.98,.085,-.18),88)
    for i,(c,rx,ry,still,spun) in enumerate(w):
        x,y=RX+c[0]*RS,RY+c[1]*RS; h=int(np.ceil(ry*RS)+2); W2=int(np.ceil(rx*RS)+2); B=(int(round(x))-W2,int(round(y))-h,2*W2,2*h); print('wheel',i,B)
        save('r_w%ds'%i,crisp(place(still,*b0,s,RS,RX,RY,B,2))); save('r_w%dm'%i,place(spun,*b0,s,RS,RX,RY,B,2))
