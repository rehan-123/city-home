import layers2 as L,cv2,numpy as np,time
t=time.time(); d=L.front(); print(d['key'].shape,round(time.time()-t,1)); a=d['key']+d['rim']*np.float32([.18,.17,1])+d['lamps']; a=np.clip(a,0,1); 
r,w=L.rear(); print(r['key'].shape,round(time.time()-t,1)); b=r['key']+r['rim']*np.float32([.18,.17,1])+r['lamps']+w[0][3]+w[1][3]; b=np.clip(b,0,1)
A=cv2.resize(a,(1500,int(1500*a.shape[0]/a.shape[1])),interpolation=cv2.INTER_AREA); B=cv2.resize(b,(1500,int(1500*b.shape[0]/b.shape[1])),interpolation=cv2.INTER_AREA); cv2.imwrite('lay3.jpg',(cv2.vconcat([A,B])*255).astype(np.uint8),[1,92])
