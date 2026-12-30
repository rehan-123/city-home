# Outline of the parked car on the film, and how far the film's camera has drifted in every picture, so the map can be cut out around it.
import cv2,numpy as np
F='/home/claude/foot/fr/%04d.png'
def lum(i): return cv2.imread(F%i).max(2).astype(np.float32)
ref=lum(240); H,W=ref.shape; crop=(slice(150,600),slice(280,1010))
win=cv2.createHanningWindow((730,450),cv2.CV_32F)
def shift(i):
    b=lum(i)[crop]; s,_=cv2.phaseCorrelate(np.sqrt(ref[crop]),np.sqrt(b),win); return s
import sys
off={}
for i in list(range(240,600)): off[i]=shift(i)
print(off[240],off[360],off[420],off[599])
acc=np.zeros_like(ref); n=0
for i in range(240,600,6):
    dx,dy=off[i]; M=np.float32([[1,0,-dx],[0,1,-dy]]); acc=np.maximum(acc,cv2.warpAffine(lum(i),M,(W,H)))
g=cv2.GaussianBlur(acc,(0,0),1.2); m=(g>7).astype(np.uint8)
m=cv2.morphologyEx(m,cv2.MORPH_CLOSE,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(41,41)))
c,_=cv2.findContours(m,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); c=max(c,key=cv2.contourArea); f=np.zeros_like(m); cv2.drawContours(f,[c],-1,1,-1)
print('box',cv2.boundingRect(c),'area',cv2.contourArea(c))
cv2.imwrite('/tmp/m0.png',np.hstack([np.clip(acc*3,0,255).astype(np.uint8),f*255])[::2,::2])
np.save('/tmp/sil.npy',f)
open('/tmp/off.txt','w').write('\n'.join('%.1f %.1f'%off[i] for i in range(240,600)))
