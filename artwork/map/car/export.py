import numpy as np,cv2
S,N=256,32; a=np.fromfile('all.raw',np.float32).reshape(N,S,S,7)
body=np.zeros((S*4,S*8,4),np.uint8); br=np.zeros((512,1024,3),np.uint8)
for k in range(N):
    al=a[k,...,3:4]; c=a[k,...,:3]/np.maximum(al,1e-4); c=c*1.7; c=c*(1+c/5)/(1+c); s=np.clip(c,0,1)**(1/2.2); s=np.clip((s-.03)*1.06,0,1)
    y,x=(k//8)*S,(k%8)*S; body[y:y+S,x:x+S,:3]=(s*255*(al>0)).astype(np.uint8)[...,::-1]; body[y:y+S,x:x+S,3]=(al[...,0]*255).round()
    e=a[k,...,4]; g=cv2.GaussianBlur(e,(0,0),5)*.9+cv2.GaussianBlur(e,(0,0),16)*1.6; rgb=np.stack([e*.55+g*1.0,e*.12+g*.06,e*.08+g*.05],-1); rgb=cv2.resize(rgb,(128,128),interpolation=cv2.INTER_AREA)
    br[y//2:y//2+128,x//2:x//2+128]=(np.clip(rgb,0,1)*255).astype(np.uint8)[...,::-1]
cv2.imwrite('/home/claude/city/assets/map_car.png',body); cv2.imwrite('/home/claude/city/assets/map_brake.jpg',br,[1,92])
