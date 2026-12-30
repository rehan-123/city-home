import cv2,numpy as np
F='/home/claude/foot/fr/%04d.png'
L={}
def lum(i):
    if i not in L: L[i]=cv2.imread(F%i).max(2).astype(np.float32)
    return L[i]
crop=(slice(150,600),slice(280,1010)); win=cv2.createHanningWindow((730,450),cv2.CV_32F)
def shift(a,b): return cv2.phaseCorrelate(np.sqrt(lum(a)[crop]),np.sqrt(lum(b)[crop]),win)[0]
print('wake end vs park start',shift(240,838),shift(240,839),'park end vs start',shift(240,599))
X,Y,W,H=264,140,768,480   # part of the full-size film the masks cover
COLS,STEP=8,10; idx=list(range(240,600,STEP)); cw,ch=192,120
def sil(i):
    acc=np.zeros((720,1280),np.float32)
    for j in range(i-60,i+61,6):
        jj=240+(j-240)%360; dx,dy=shift(i,jj) if jj!=i else (0,0)
        if abs(dx)>14: continue
        acc=np.maximum(acc,cv2.warpAffine(lum(jj),np.float32([[1,0,-dx],[0,1,-dy]]),(1280,720)))
    g=cv2.GaussianBlur(acc,(0,0),1.0); m=(g>15).astype(np.uint8); m=cv2.morphologyEx(m,cv2.MORPH_OPEN,np.ones((3,3),np.uint8))
    pad=80; m=cv2.copyMakeBorder(m,pad,pad,pad,pad,cv2.BORDER_CONSTANT); m=cv2.morphologyEx(m,cv2.MORPH_CLOSE,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(61,61)))[pad:-pad,pad:-pad]
    c,_=cv2.findContours(m,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); c=max(c,key=cv2.contourArea); f=np.zeros_like(m); cv2.drawContours(f,[c],-1,1,-1); return f,acc
rows=(len(idx)+COLS-1)//COLS; at=np.zeros((rows*ch,COLS*cw),np.uint8); prev=None; chk=[]
for k,i in enumerate(idx):
    f,acc=sil(i); f=f.astype(np.float32)
    a=cv2.GaussianBlur(cv2.dilate(f,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(5,5))),(0,0),2.2)
    # soft shadow on the ground: the lower half of the shape, spread out flat
    x,y,w,h=cv2.boundingRect(f.astype(np.uint8)); low=f.copy(); low[:int(y+h*.62)]=0; sh=cv2.GaussianBlur(cv2.warpAffine(low,np.float32([[1,0,0],[0,1,10]]),(1280,720)),(0,0),26,sigmaY=14)
    a=np.maximum(a,np.clip(sh*1.35,0,1)*.92); 
    e=np.ones_like(a); e[:]=0; e[Y+6:Y+H-6,X+6:X+W-6]=1; a*=cv2.GaussianBlur(e,(0,0),4)
    t=cv2.resize(a[Y:Y+H,X:X+W],(cw,ch),interpolation=cv2.INTER_AREA); r,c=divmod(k,COLS); at[r*ch:(r+1)*ch,c*cw:(c+1)*cw]=np.clip(t*255,0,255)
    if k%9==0: im=cv2.imread(F%i).astype(np.float32); bg=np.full_like(im,(90,140,60)); al=a[...,None]; chk.append((im*al+bg*(1-al)).astype(np.uint8)[::2,::2]); print(i,cv2.boundingRect(f.astype(np.uint8)),shift(240,i))
z=np.zeros(at.shape+(4,),np.uint8); z[...,3]=at; cv2.imwrite('/home/claude/city/assets/map_cut.png',z); print(at.shape); cv2.imwrite('/tmp/cut.jpg',np.vstack([np.hstack(chk[:2]),np.hstack(chk[2:4])]))
