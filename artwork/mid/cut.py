import cv2,numpy as np
C='/home/claude/city/car/';B={l.split()[0]:list(map(int,l.split()[1:])) for l in open(C+'boxes.txt') if l.strip()}
def full(*n):
    o=np.zeros((720,1280,3),np.float32)
    for k in n:
        x,y,w,h=B[k]; o[y:y+h,x:x+w]+=cv2.resize(cv2.imread(C+k+'.jpg').astype(np.float32),(w,h))
    return np.clip(o,0,255)
def sil(img,thr,close,cutfloor):
    g=cv2.GaussianBlur(img.max(2),(0,0),1.0); m=(g>thr).astype(np.uint8); m[cutfloor:]=0
    m=cv2.morphologyEx(m,cv2.MORPH_OPEN,np.ones((3,3),np.uint8)); p=90; m=cv2.copyMakeBorder(m,p,p,p,p,cv2.BORDER_CONSTANT)
    m=cv2.morphologyEx(m,cv2.MORPH_CLOSE,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(close,close)))[p:-p,p:-p]
    c,_=cv2.findContours(m,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); c=max(c,key=cv2.contourArea); f=np.zeros_like(m); cv2.drawContours(f,[c],-1,1,-1); return f
def bake(img,f,name,drop):
    a=cv2.GaussianBlur(f.astype(np.float32),(0,0),1.1); x,y,w,h=cv2.boundingRect(f)
    # a soft shadow on the ground, so the car stands on something
    low=f.astype(np.float32).copy(); low[:int(y+h*.70)]=0; sh=cv2.GaussianBlur(cv2.warpAffine(low,np.float32([[1,0,0],[0,1,drop]]),(1280,720)),(0,0),20,sigmaY=9)
    al=np.maximum(a,np.clip(sh*1.2,0,1)*.90); x0,x1,y0,y1=max(0,x-40),min(1280,x+w+40),max(0,y-6),min(720,y+h+34)
    e=np.zeros_like(al); e[y0+3:y1-3,x0+3:x1-3]=1; al*=cv2.GaussianBlur(e,(0,0),2.5)
    col=img*np.clip(a,0,1)[...,None]                                     # nothing outside the car but shadow
    rgb=np.where(al[...,None]>.004,col/np.maximum(al[...,None],.004),0); o=np.dstack([np.clip(rgb,0,255),al*255]).astype(np.uint8)[y0:y1,x0:x1]
    cv2.imwrite('/home/claude/city/car/'+name+'.png',o,[cv2.IMWRITE_PNG_COMPRESSION,9]); print(name,x0,y0,x1-x0,y1-y0,'car',(x,y,w,h)); return al,(x0,y0,x1-x0,y1-y0)
f=full('f_key','f_lamps'); fk=full('f_key'); r=full('r_key')
# the plate: keep its shape and shade, lose the characters
px,py,pw,ph=338,308,44,46; p=r[py:py+ph,px:px+pw]; 
m=np.zeros((720,1280),np.uint8); q=np.float32([(7.6,10.5),(20,15.2),(33.6,21.5),(34.2,27),(32.2,35.5),(18,30.5),(4.6,25)])+(px,py); cv2.fillPoly(m,[np.int32(np.round(q*16))],255,cv2.LINE_AA,4)
face=np.median(r[cv2.erode(m,np.ones((3,3)))>200],0); k=cv2.GaussianBlur(m.astype(np.float32)/255,(0,0),.7)[...,None]; r=r*(1-k)+face*1.12*k
cv2.imwrite('plate2.png',cv2.resize(r[py:py+ph,px:px+pw],(440,460),interpolation=cv2.INTER_NEAREST))
sf=sil(f,9,71,532); sr=sil(np.maximum(r,full('r_brake')*0),17,75,528)
cv2.imwrite('plate.png',cv2.resize(p,(440,460),interpolation=cv2.INTER_NEAREST))
# floor that came along with the cut-out: keep it as plain shadow
def floor(i,boxes):
    for x0,y0,x1,y1 in boxes:
        c=i[y0:y1,x0:x1]; g=cv2.GaussianBlur(c,(0,0),1.6); f=((g[...,2]<g[...,0]+3)&(g.max(2)<46)).astype(np.uint8); f=cv2.morphologyEx(f,cv2.MORPH_OPEN,np.ones((5,5),np.uint8)); n,l,st,_=cv2.connectedComponentsWithStats(f)
        k=np.zeros(f.shape,np.float32)
        for q in range(1,n):
            if st[q,4]>700: k[l==q]=1
        c*=1-cv2.GaussianBlur(cv2.dilate(k,np.ones((3,3))),(0,0),1.2)[...,None]
floor(fk,[(896,372,960,560),(352,430,500,565)])
A,b1=bake(fk,sf,'m_front',8); D,b2=bake(r,sr,'m_rear',8)
bg=np.full((720,1280,3),(120,150,70),np.float32)
def on(i,al,s): return (bg*(1-al[...,None])+i*np.minimum(cv2.GaussianBlur(s.astype(np.float32),(0,0),1.1),1)[...,None]).astype(np.uint8)
cv2.imwrite('chk.png',np.vstack([on(np.clip(f*1.5,0,255),A,sf)[150:580],on(np.clip(r*1.5,0,255),D,sr)[180:580]]))
