"""The parked car: Rehan's own Power On footage, steadied so only the real camera movement round the car is left, placed between the two columns of the home screen."""
import cv2,numpy as np
from look import tone,sf
D='/home/claude/foot/dense2/%08d.png'; W,H=1280,720; A,B=30,313                       # the stretch with clean full-car pictures
def rd(i): return cv2.imread(D%(i+1)).astype(np.float32)/255
def box(a):
    m=(cv2.GaussianBlur(a.max(2),(0,0),1.2)>.085).astype(np.uint8); n,l,s,_=cv2.connectedComponentsWithStats(m); k=1+np.argmax(s[1:,4]); m=l==k; x=np.where(m.sum(0)>8)[0]; y=np.where(m.sum(1)>10)[0]; return x.min(),x.max(),y.min(),y.max(),a[m].mean()
try: FIT=np.load('fit.npy')
except Exception:
    q=np.array([box(rd(i)) for i in range(A,B+1,6)]); t=np.linspace(0,1,len(q)); FIT=np.array([np.polyfit(t,q[:,k],3) for k in range(5)]); np.save('fit.npy',FIT); print(np.round(q[::6],2)); print('worst fit error, px',np.abs(np.array([np.polyval(FIT[k],t) for k in range(4)]).T-q[:,:4]).max(0).round(1))
X0,X1,Y0=332,908,180
yy,xx=np.mgrid[0:900,0:1536].astype(np.float32)/1.5; FE=(sf(0,70,xx)*sf(1023,955,xx)*sf(0,40,yy)*sf(599,520,yy))[...,None]
def place(a,u,k=1.):
    """Picture a, taken at point u of the move, onto the home screen."""
    x0,x1,y0,_,m=[np.polyval(f,u) for f in FIT]; q=(X1-X0)/(x1-x0); g=np.clip(.29/m,1,1.8)*k; b=tone(a)*FE*g; b=np.where(b<.72,b,.72+.28*np.tanh((b-.72)/.28)).astype(np.float32)
    # drawn at twice the size and averaged down, so thin bright lines stay smooth
    z=cv2.warpAffine(b,np.float32([[q*2/1.5,0,(X0-x0*q)*2+.5],[0,q*2/1.5,(Y0-y0*q)*2+.5]]),(W*2,H*2),flags=cv2.INTER_CUBIC,borderValue=0); return np.maximum(cv2.resize(z,(W,H),interpolation=cv2.INTER_AREA),0)
def car(u):
    """u 0..1 along the move; between pictures it blends the two nearest, an eighth of a source frame apart."""
    f=A+u*(B-A); i=int(f); r=f-i; a=rd(i); return place(a if r<.02 else a*(1-r)+rd(min(B,i+1))*r,u)
def glint(im,c,k=.9,w=.10):
    """A light travelling along what already shines: it only strengthens reflections that are in the footage."""
    l=im.max(2); s=cv2.GaussianBlur(sf(.16,.55,l),(0,0),1.0); y,x=np.mgrid[0:H,0:W].astype(np.float32); b=np.exp(-(((x-X0)/(X1-X0)+.25*(y-350)/350-c)/w)**2); add=im*(k*(s*b))[...,None]+(.035*b*sf(.05,.2,l)*k)[...,None]*im/(l[...,None]+.05); return im+add*np.clip(1-l,0,1)[...,None]**1.3   # fades out as it nears white, so nothing burns
if __name__=='__main__':
    o=[]
    for u,c in((0,-1),(.45,.35),(.75,.7),(1,-1)): o.append(cv2.resize((np.clip(glint(car(u),c),0,1)*255).astype(np.uint8),(960,540),interpolation=cv2.INTER_AREA))
    cv2.imwrite('z.jpg',cv2.vconcat([cv2.hconcat(o[:2]),cv2.hconcat(o[2:])]))
