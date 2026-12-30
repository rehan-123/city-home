import cv2,numpy as np
src=open("cut.py").read(); exec(src.split("def bake(")[0])
f=full('f_key','f_lamps'); fk=full('f_key'); r=full('r_key')
px,py=338,308; m=np.zeros((720,1280),np.uint8); q=np.float32([(7.6,10.5),(20,15.2),(33.6,21.5),(34.2,27),(32.2,35.5),(18,30.5),(4.6,25)])+(px,py); cv2.fillPoly(m,[np.int32(np.round(q*16))],255,cv2.LINE_AA,4)
face=np.median(r[cv2.erode(m,np.ones((3,3)))>200],0); k=cv2.GaussianBlur(m.astype(np.float32)/255,(0,0),.7)[...,None]; r=r*(1-k)+face*1.12*k
sm=lambda a,b,v:(lambda t:t*t*(3-2*t))(np.clip((v-a)/(b-a),0,1))
def outer(a):
    b=(a>.5).astype(np.uint8); c,_=cv2.findContours(b,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); c=max(c,key=cv2.contourArea); o=np.zeros_like(b); cv2.drawContours(o,[c],-1,1,-1); return o.astype(np.float32)
def shadow(p,spread):
    s=np.zeros((720,1280),np.float32); cv2.fillPoly(s,[np.int32(p)],1); return np.clip(cv2.GaussianBlur(s,(0,0),9,sigmaY=6)*.95+cv2.GaussianBlur(s,(0,0),spread,sigmaY=spread*.45)*.42,0,.96)
def bake(img,body,glass,sh,name,gain,lift,show):
    body=cv2.GaussianBlur(body,(0,0),.7); a=np.clip(body*(1-.22*glass),0,1); keep=sm(.04,.55,body)[...,None]
    P=img*gain; P=np.where(P>200,200+(P-200)*.45,P); lum=P.max(2,keepdims=True); P=P+np.float32([12,10,10])*np.clip(1-lum/60,0,1)*body[...,None]*lift; P=np.clip(P,0,255)*keep
    A=a+(1-a)*sh; y,x=np.where(A>.012); x0,x1,y0,y1=x.min(),x.max()+1,y.min(),y.max()+1; rgb=P/np.maximum(A,.02)[...,None]; o=np.dstack([np.clip(rgb,0,255),A*255]).round().astype(np.uint8)[y0:y1,x0:x1]
    cv2.imwrite('/home/claude/city/car/'+name+'.png',o,[cv2.IMWRITE_PNG_COMPRESSION,9]); 
    w=cv2.imread('/home/claude/city/walls/showroom.jpg').astype(np.float32)*1.3; return f'{name} {x0} {y0} {x1-x0} {y1-y0}',np.clip(w*(1-A[...,None])+P+show*body[...,None],0,255).astype(np.uint8)
fi,ri=np.load('f_is.npy'),np.load('r_is.npy'); fo=np.maximum(fi,outer(fi)); ro=outer(ri); gl=cv2.GaussianBlur(np.clip(ro-np.clip(ri*1.3,0,1),0,1),(0,0),1.2); gl[:, :]=np.where(gl<.25,0,gl)
b1,s1=bake(fk,fo,np.zeros_like(fo),shadow([(352,436),(505,522),(530,524),(660,500),(860,492),(905,472),(700,430),(400,405)],24),'m_front',1.10,1,f-fk)
b2,s2=bake(r,ro,gl,shadow([(384,452),(430,478),(570,516),(600,514),(720,474),(866,432),(890,428),(860,400),(600,415)],24),'m_rear',1.28,1,0)
L=[l for l in open('/home/claude/city/car/boxes.txt') if l.strip() and not l.startswith('m_')]; open('/home/claude/city/car/boxes.txt','w').write(''.join(L)+b1+'\n'+b2+'\n'); print(b1,'|',b2)
cv2.imwrite('/tmp/c2.png',np.vstack([s1[150:580,270:990],s2[180:580,270:990]]))
