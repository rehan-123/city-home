import layers3 as L,cv2,numpy as np
d=L.front(); a=np.clip(d['key']+d['lamps'],0,1); r,w=L.rear(); b=np.clip(r['key']+r['lamps']+w[0][3]+w[1][3],0,1)
A,B=[cv2.resize(x,(1500,int(1500*x.shape[0]/x.shape[1])),interpolation=cv2.INTER_AREA) for x in(a,b)]; cv2.imwrite('lay3.jpg',(cv2.vconcat([A,B])*255).astype(np.uint8),[1,92])
