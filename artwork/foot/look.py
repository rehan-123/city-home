"""The colour of the whole film, in one place: real burgundy instead of red, cool neutral highlights, red kept for lamps."""
import numpy as np,cv2
def sf(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def tone(im,k=1.,lamps=False,glow=1.):
    """k: how far to go. lamps: leave really bright red alone, because it's a tail lamp. glow: how much of a red glow to keep out."""
    b,g,r=im[...,0],im[...,1],im[...,2]; L=.10*b+.50*g+.40*r; mx=np.maximum(np.maximum(b,g),r)+1e-4
    hi=sf(.2,.5,L); red=np.clip((r-g)/mx*(1.6+3.6*hi)-.25*(1-hi),0,1)*sf(.72,.98,r/(b+1e-3))                     # reds and pinks only; the blue reflections stay as they are
    keep=0.
    if lamps:                                                         # the whole lamp and the first of its glow, with a soft edge
        h=(sf(.55,.80,r)*sf(.45,.7,(r-g)/mx)).astype(np.float32); f=.25; q=cv2.resize(h,None,fx=f,fy=f,interpolation=cv2.INTER_AREA); e=max(3,im.shape[1]/1280*lamps*f); q=cv2.GaussianBlur(cv2.dilate(q,np.ones((int(e)|1,int(e)|1))),(0,0),e*.6); keep=np.clip(cv2.resize(q,(im.shape[1],im.shape[0]))*1.3,0,1)
    s=1-red*(.27+.58*sf(.10,.34,L)+.34*glow*sf(.26,.60,r)*sf(.62,.92,(r-g)/mx))*k*(1-keep)
    o=L[...,None]+(im-L[...,None])*np.clip(s,.12,1)[...,None]
    pink=red*sf(.10,.30,L)*k*(1-keep); o=o*(1+pink[...,None]*np.float32([.08,.03,-.05])); o[...,0]+=red*(1-keep)*k*.16*L*sf(.34,.10,L)   # what was pink turns to cool silver
    blue=np.clip((b-r)/mx,0,1)*k; m=o.mean(2,keepdims=True); o=m+(o-m)*(1-.18*blue)[...,None]          # a little less neon in the blue
    return np.maximum(o,0).astype(np.float32)
def paint8(a,rng,last=[0]):
    """To 8 bits with a fine dither, so dark gradients stay smooth instead of breaking into bands."""
    a=np.clip(a,0,1)*255; n=rng.random(a.shape[:2],np.float32)+rng.random(a.shape[:2],np.float32)-1; on=sf(.15,1.6,a.max(2)); return np.clip(a+.5+(n*on*.9)[...,None],0,255).astype(np.uint8)
