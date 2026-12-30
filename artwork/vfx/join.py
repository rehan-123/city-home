"""Puts both photos' 3D into one car frame: x forward, y left, z up, origin on the ground between the right-hand wheels."""
import numpy as np,cv2
from geo import V,F,load
def lift(k):
    d,a,b,_=load(k); w,h=V[k]['size']; m=cv2.imread('/home/claude/photo/'+V[k]['mask']+'.png',0); in_=cv2.erode(m,np.ones((7,7)))>200
    # carry the depth a little past the silhouette so edges stay clean
    d2=d.copy(); bad=~in_; k3=cv2.distanceTransformWithLabels(bad.astype(np.uint8),cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL)[1]; lab=np.zeros(k3.max()+1,np.float32); lab[k3[in_]]=d[in_]; d2[bad]=lab[k3[bad]]
    Z=a/np.maximum(d2-b,.05); X,Y=np.meshgrid(np.arange(w,dtype=np.float32),np.arange(h,dtype=np.float32)); px,py=V[k]['pp']; return np.dstack([(X-px)/F*Z,(Y-py)/F*Z,Z]).astype(np.float32),in_
def at(P,c,r=4): x,y=c; return np.median(P[y-r:y+r+1,x-r:x+r+1].reshape(-1,3),0)
SYM={'front':[((545,304),(1096,290)),((470,112),(866,106))],'rear':[((498,210),(276,186)),((752,92),(596,80))]}   # right point, left point
def frame(k,P):
    (c1,_),(c2,_)=V[k]['wh']; A,B=at(P,c1,8),at(P,c2,8); fw=(A-B) if k=='front' else (B-A); L=np.linalg.norm(fw); f=fw/L
    l=sum((lambda v:v/np.linalg.norm(v))(at(P,q)-at(P,p)) for p,q in SYM[k]); l-=f*(l@f); l/=np.linalg.norm(l); u=np.cross(f,l); 
    if u[1]>0: u=-u
    l=np.cross(u,f); R=np.stack([f,l,u]); mid=(A+B)/2; return R,mid,L
def cars():
    o={}
    for k in V:
        P,m=lift(k); R,mid,L=frame(k,P); Q=((P-mid)@R.T)*(2.6/L); cam=(-mid)@R.T*(2.6/L); o[k]=dict(P=Q.astype(np.float32),m=m,cam=cam,R=R,L=L); print(k,'wheelbase',L.round(3),'camera at',cam.round(2),'azimuth',np.degrees(np.arctan2(cam[1],cam[0])).round(1))
    return o
if __name__=='__main__':
    o=cars(); im=[]
    for ax,(i,j) in (('top',(0,1)),('side',(0,2))):
        c=np.zeros((560,1500,3),np.float32)
        for n,k in enumerate(o):
            q=o[k]['P'][o[k]['m']]; u=((q[:,i]+3)*240).astype(int); v=((300-q[:,1]*240) if ax=='top' else (420-q[:,2]*240)).astype(int); ok=(u>=0)&(u<1500)&(v>=0)&(v<560); np.add.at(c[...,0 if n else 2],(v[ok],u[ok]),1)
        im.append(np.clip(c*22,0,255).astype(np.uint8))
    cv2.imwrite('join.png',cv2.vconcat(im))
    S={'front':{'handleF':(255,305),'handleR':(147,232),'mirror':(330,300),'sillR':(150,520)},'rear':{'handleF':(1255,325),'handleR':(885,308),'mirror':(1495,262),'sillR':(945,690)}}
    for n in S['front']: print(n,at(o['front']['P'],S['front'][n]).round(2),at(o['rear']['P'],S['rear'][n]).round(2))
