"""The joined car. Corrects the stretch along its length with points seen in both photos, and prepares both meshes."""
from join import *
from chk import LM
from scipy.interpolate import RBFInterpolator
import cv2,os
LEAN=.12
def build(step=2):
    o=cars(); Fp,Rp=o['front']['P'],o['rear']['P']; Rp[...,0]+=LEAN*Rp[...,2]; o['rear']['cam']=o['rear']['cam']+np.array([LEAN*o['rear']['cam'][2],0,0])
    src,dst=[],[]
    for n in LM['front']:
        if n in('rimB','rrB','rrT'): continue
        a,b=at(Fp,LM['front'][n],3),at(Rp,LM['rear'][n],3); src.append(a[[0,2]]); dst.append(b[0]-a[0])
    pf=[(440,262),(432,215),(418,178),(400,142),(378,112),(350,92),(318,84),(300,100)]; pr=[(1448,276),(1420,238),(1380,202),(1340,172),(1300,146),(1250,122),(1200,105),(1150,102)]
    A=np.array([at(Fp,p,2) for p in pf]); B=np.array([at(Rp,p,2) for p in pr]); B=B[np.argsort(B[:,2])]
    for a in A[:6]: src.append(a[[0,2]]); dst.append(np.interp(a[2],B[:,2],B[:,0])-a[0])
    # the wing's top edge, and a fixed nose
    for z,x in((.69,.96),(.60,1.32)): src.append([1.20 if z>.65 else 1.50,z]); dst.append(x-src[-1][0])
    for p in((2.13,.44),(2.15,.32),(2.10,.06),(2.06,-.10),(1.82,.44),(1.9,.2),(1.7,0),(1.3,0),(1.3,-.25),(-1.3,0),(-1.4,-.27),(0,-.28)): src.append(p); dst.append(0. if p[0]!=1.82 else -.02)
    src,dst=np.array(src,float),np.array(dst,float); f=RBFInterpolator(src,dst[:,None],smoothing=.02,kernel='thin_plate_spline'); res=f(src)[:,0]-dst; print('fit error, cm: mean',np.abs(res).mean().round(3)*100,'worst',np.abs(res).max().round(3)*100)
    q=Fp[::8,::8]; g=f(np.stack([np.clip(q[...,0],-2.2,2.3).ravel(),np.clip(q[...,2],-.4,1.15).ravel()],1)).reshape(q.shape[:2]).astype(np.float32); g=cv2.GaussianBlur(g,(0,0),2); Fp[...,0]+=cv2.resize(g,(Fp.shape[1],Fp.shape[0]),interpolation=cv2.INTER_CUBIC)
    for k in o:
        P=o[k]['P']; m=o[k]['m']
        # surface directions, smoothed so reflections flow, creases kept
        Q=np.dstack([cv2.GaussianBlur(P[...,i],(0,0),2.2) for i in range(3)]); du=cv2.Sobel(Q,cv2.CV_32F,1,0,ksize=5); dv=cv2.Sobel(Q,cv2.CV_32F,0,1,ksize=5); n=np.cross(dv,du); n/=np.linalg.norm(n,axis=2,keepdims=True)+1e-9
        c=o[k]['cam'].astype(np.float32); v=c-P; v/=np.linalg.norm(v,axis=2,keepdims=True); s=np.sign((n*v).sum(2,keepdims=True)); n*=np.where(s==0,1,s); o[k]['n']=n; o[k]['face']=np.clip((n*v).sum(2),0,1)
    return o
if __name__=='__main__':
    o=build(); im=[]
    for ax,j in(('top',1),('side',2)):
        c=np.zeros((420,1240,3),np.float32)
        for t,k in enumerate(o): q=o[k]['P'][o[k]['m']]; u=((q[:,0]+2.6)*240).astype(int); v=((90+q[:,1]*200) if ax=='top' else (320-q[:,2]*240)).astype(int); ok=(u>=0)&(u<1240)&(v>=0)&(v<420); np.add.at(c[...,0 if t else 2],(v[ok],u[ok]),1)
        im.append(np.clip(c*22,0,255).astype(np.uint8))
    cv2.imwrite('join.png',cv2.vconcat(im)); np.savez('model.npz',**{f'{k}_{q}':o[k][q] for k in o for q in('P','n','m','face','cam')})
