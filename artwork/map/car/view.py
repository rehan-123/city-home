import numpy as np,cv2,sys
S,N,fn=int(sys.argv[1]),int(sys.argv[2]),sys.argv[3]
a=np.fromfile(fn,np.float32).reshape(N,S,S,7); o=[]
for k in range(N):
    al=a[k,...,3:4]; c=a[k,...,:3]; c=c*1.9; c=c*(1+c/6)/(1+c); s=np.clip(c,0,1)**(1/2.2)
    o.append(np.clip((s+(1-al)*np.array([.13,.15,.18]))*255,0,255).astype(np.uint8)[...,::-1])
cv2.imwrite('look.png',np.hstack(o))
