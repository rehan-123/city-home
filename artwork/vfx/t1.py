from eng import *
import layers3 as L,time
M=np.load('model.npz'); o={}
for k,b in(('front',(0,0,1540,1030)),('rear',(0,0,1740,930))):
    if k=='front': d=L.front(b,1); T=d['key']+d['lamps']*.8
    else: d,w=L.rear(b,1); T=d['key']+d['lamps']+w[0][3]+w[1][3]
    a=d['m'][...,0]; ok=(cv2.erode(a,np.ones((3,3)))>.6); o[k]=dict(P=M[k+'_P'],ok=ok,T=np.clip(T,0,1).astype(np.float32),w=(M[k+'_face']**4*(a>.5)).astype(np.float32))
np.savez('t1.npz',**{f'{k}_{q}':o[k][q] for k in o for q in('ok',)})
W,H=960,540; out=[]
for az in(-12,-30,-50,-70,-90,-110,-130,-150,-165):
    t=time.time(); tg=(.0,.45,.42); C=orbit(az,9,7.2,tg); cam=(look(C,tg),C,1500*W/1280,W/2,H*.52); z,c,w={}, {}, {}
    for k in o:
        q=o[k]; zz,uv=raster(q['P'],q['ok'],cam,W,H); z[k]=zz; c[k]=cv2.remap(q['T'],uv,None,cv2.INTER_LINEAR); w[k]=cv2.remap(q['w'],uv,None,cv2.INTER_LINEAR)*(zz<1e9)
    zf,zr=z['front'],z['rear']; near=np.minimum(zf,zr); wf=w['front']*np.exp(-np.clip(zf-near-.10,0,9)*30)+1e-6*(zf<1e9); wr=w['rear']*np.exp(-np.clip(zr-near-.10,0,9)*30)+1e-6*(zr<1e9); s=wf+wr; im=(c['front']*wf[...,None]+c['rear']*wr[...,None])/np.maximum(s,1e-9)[...,None]*(near<1e9)[...,None]; out.append((im*255).astype(np.uint8)); print(az,round(time.time()-t,2))
cv2.imwrite('t1.jpg',cv2.vconcat([cv2.hconcat(out[i:i+3]) for i in(0,3,6)]),[1,88])
