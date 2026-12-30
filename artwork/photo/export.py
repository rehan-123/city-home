"""Places the layers on the home and driving frames and writes them for the app."""
import cv2,numpy as np,sys
from layers import *
D='/home/claude/city/car/'
FS,FX,FY=.385,348.1,168.8; FB=(240,128,800,450)      # cut-out pixels -> home screen, and the frame drawn there
RS,RX,RY=.36,322,212;     RB=(280,170,704,396)
def place(a,o,S,X,Y,B,k=1):
    """work-area image -> frame B, k times larger than on the screen"""
    s=S*k; b=cv2.resize(a,None,fx=s,fy=s,interpolation=cv2.INTER_AREA); b=b if b.ndim==3 else b[...,None]
    M=np.float32([[1,0,(X-B[0])*k-o[0]*s],[0,1,(Y-B[1])*k-o[1]*s]]); b=cv2.warpAffine(b,M,(B[2]*k,B[3]*k),flags=cv2.INTER_LINEAR); return b if b.ndim==3 else b[...,None]
def fade(a,k=1):
    h,w=a.shape[:2]; x=np.minimum(np.arange(w),w-1-np.arange(w))/(26*k); y=np.minimum(np.arange(h),h-1-np.arange(h))/(12*k); return a*(np.clip(x,0,1)[None,:]*np.clip(y,0,1)[:,None])[...,None]
def save(n,a,q=92): cv2.imwrite(D+n+'.jpg',np.clip(a*255+np.random.default_rng(3).random(a.shape[:2]+(1,))*.6,0,255).astype(np.uint8),[1,q])
def band(shape,c,w,lean):
    h,wd=shape[:2]; Y,X=np.mgrid[0:h,0:wd].astype(np.float32); X/=wd; Y/=h; return np.exp(-((X+lean*Y-c)/w)**2)[...,None]
if __name__=='__main__':
    d,o=front()
    for n,k in(('f_key','key'),('f_rim','rim'),('f_lamps','lamps')): save(n,fade(place(d[k],o,FS,FX,FY,FB)))
    b=place(d['bright'],o,FS,FX,FY,FB); b=cv2.resize(b,(480,270),interpolation=cv2.INTER_AREA)
    for i in range(12): save('f_sw%02d'%i,b*band(b.shape,.10+i/11*1.15,.10,.35),88)
    r,o,w=rear()
    for n,k in(('r_key','key'),('r_rim','rim'),('r_lamps','lamps'),('r_brake','brake')): save(n,fade(place(r[k],o,RS,RX,RY,RB)))
    b=place(r['bright'],o,RS,RX,RY,RB); b=cv2.resize(b,(440,248),interpolation=cv2.INTER_AREA)
    for i in range(8): save('r_sw%d'%i,b*band(b.shape,1.02-i/7*.98,.085,-.18),88)
    for i,(c,rx,ry,still,spun) in enumerate(w):
        x,y=RX+(c[0]-o[0])*RS,RY+(c[1]-o[1])*RS; h=np.ceil(ry*RS)+2; W2=int(np.ceil(rx*RS)+2); B=(int(round(x))-W2,int(round(y))-int(h),2*W2,2*int(h)); print('wheel',i,B)
        save('r_w%ds'%i,place(still,o,RS,RX,RY,B,2)); save('r_w%dm'%i,place(spun,o,RS,RX,RY,B,2))
    # a street lamp: small soft light
    y,x=np.mgrid[-32:32,-32:32]+.5; q=np.sqrt(x*x+y*y)/32; save('r_star',(np.exp(-(q/.13)**2)+np.exp(-(q/.42)**2)*.32)[...,None].repeat(3,2)*np.clip((1-q)*3,0,1)[...,None])
