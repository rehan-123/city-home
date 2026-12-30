from anim import *
c=Car(); o=[]
for p in(FRONT,dict(FRONT,az=-3,el=2.2,t=(0,.76,.30),f=2000,cx=.5,cy=.5),REAR,dict(FRONT,az=180,t=(0,.76,.36),f=1700,cx=.5),dict(FRONT,az=-90,cx=.5),dict(FRONT,az=-50)): o.append(cv2.resize((shoot(c,p,light(sweep=.4))*255).astype(np.uint8),(960,540),interpolation=cv2.INTER_AREA))
cv2.imwrite('z.jpg',cv2.vconcat([cv2.hconcat(o[i:i+2]) for i in(0,2,4)]))
