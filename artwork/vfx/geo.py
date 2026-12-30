"""Depth -> metric 3D for each photo. Scale comes from known sizes: 0.61 m tyres and a 2.6 m wheelbase."""
import numpy as np,cv2
F=1785.
V={'front':dict(size=(1540,1030),pp=(846,58),wh=[((511,777),(565,978)),((95,465),(350,583))],mask='front_i'),
   'rear':dict(size=(1740,930),pp=(1008,146),wh=[((777,704),(530,872)),((1583,523),(410,626))],mask='rear2_i')}
def load(k,sm=True):
    v=V[k]; w,h=v['size']; d=.45*np.load(f'{k}_1022.npy')+.35*np.load(f'{k}_770.npy')+.20*np.load(f'{k}_518.npy'); d=d.astype(np.float32)
    # tyre height in the photo gives the distance of each wheel; two wheels fix the depth scale
    (c1,(t1,b1)),(c2,(t2,b2))=v['wh']; z1,z2=F*.61/(b1-t1),F*.61/(b2-t2); q=lambda c:np.array([(c[0]-v['pp'][0])/F,(c[1]-v['pp'][1])/F,1.]); L=np.linalg.norm(q(c2)*z2-q(c1)*z1); s=2.6/L; z1*=s; z2*=s
    at=lambda c:float(np.median(d[c[1]-9:c[1]+10,c[0]-9:c[0]+10])); a=(at(c1)-at(c2))/(1/z1-1/z2); b=at(c1)-a/z1
    print(k,'wheels at',round(z1,2),round(z2,2),'m, scale check',round(s,3),'a,b',round(a,2),round(b,2)); return d,a,b,(z1,z2)
if __name__=='__main__':
    for k in V:
        d,a,b,_=load(k); m=cv2.erode(cv2.imread('/home/claude/photo/'+V[k]['mask']+'.png',0),np.ones((9,9)))>200; Z=a/np.maximum(d-b,.05); w,h=V[k]['size']; X,Y=np.meshgrid(np.arange(w),np.arange(h)); px,py=V[k]['pp']; P=np.dstack([(X-px)/F*Z,(Y-py)/F*Z,Z])
        print('  depth range',np.percentile(Z[m],[1,10,50,90,99]).round(2),' x',np.percentile(P[...,0][m],[1,99]).round(2),' y',np.percentile(P[...,1][m],[1,99]).round(2))
        # from above
        im=np.zeros((600,900),np.float32); u=((P[...,0][m]+3)*140).astype(int); q=(560-(P[...,2][m]-1)*100).astype(int); ok=(u>=0)&(u<900)&(q>=0)&(q<600); np.add.at(im,(q[ok],u[ok]),1); cv2.imwrite(f'top_{k}.png',np.clip(im*18,0,255).astype(np.uint8))
