"""Follows the rear number plate through the Power Off film, so it can be made blank. Reference picture: 35."""
import cv2,numpy as np
D='/home/claude/foot/sr_off/%03d.jpg'; REF=35; o=np.float32([235,480]); P=lambda q:np.float32(q)/6+o
OUT=P([(305,140),(1310,455),(1490,810),(1360,1465),(110,900)])                                     # the whole plate
def norm(g,s): g=np.sqrt(np.maximum(g,0)); m=cv2.GaussianBlur(g,(0,0),s); d=np.sqrt(cv2.GaussianBlur((g-m)**2,(0,0),s))+.35; return ((g-m)/d).astype(np.float32)
gray=lambda i:cv2.imread(D%i).astype(np.float32)@np.float32([.4,.4,.2])
g0=norm(gray(REF),14); x0,y0=OUT.min(0)-26; x1,y1=OUT.max(0)+26; x0,y0,x1,y1=map(int,(x0,y0,x1,y1)); T=g0[y0:y1,x0:x1]; m=np.zeros(T.shape,np.uint8); cv2.fillPoly(m,[np.int32(np.round(cv2.convexHull(OUT)[:,0]-(x0,y0)))],255); m=cv2.dilate(m,np.ones((25,25)))
off=np.float32([[1,0,x0],[0,1,y0],[0,0,1]]); H={REF:np.eye(3,dtype=np.float32)}; C={REF:1.}
for seq in(range(REF+1,108),range(REF-1,0,-1)):
    pr=[np.eye(3,dtype=np.float32)]
    for i in seq:
        s=np.sqrt(abs(np.linalg.det(pr[-1][:2,:2]))); g=norm(gray(i),max(5,14*s)); best=None
        for W in(pr[-1],pr[-1]@np.linalg.inv(pr[-2])@pr[-1] if len(pr)>1 else pr[-1]):
            try: c,w=cv2.findTransformECC(T,g,(W@off).astype(np.float32),cv2.MOTION_HOMOGRAPHY,(3,120,1e-6),None,5)
            except cv2.error: continue
            if best is None or c>best[0]: best=(c,w)
        if best is None or best[0]<.55: C[i]=best[0] if best else 0; continue
        w=(best[1]@np.linalg.inv(off)); w=(w/w[2,2]).astype(np.float32); pr.append(w); H[i]=w; C[i]=best[0]
ids=sorted(C); print(' '.join(f'{i}:{C[i]:.2f}' for i in ids)); print('lost',[i for i in ids if i not in H])
q=np.stack([cv2.perspectiveTransform(OUT[None],H[i])[0] for i in sorted(H)]); np.savez('plate_track.npz',ids=np.int32(sorted(H)),H=np.stack([H[i] for i in sorted(H)]),q=q)
print(np.round(q[::9,0]),np.abs(np.diff(q,2,axis=0)).max(1).max(1).round(2).tolist())
