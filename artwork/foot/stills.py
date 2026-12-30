"""Still layers of the same two views, for the lights coming on, and as the fallback if the film can't play. Same places, same pixels."""
from clips import *
import clips
O='/home/claude/city/car/'; B=[]
u8=lambda a:np.clip(a*255+.5,0,255).astype(np.uint8)
def put(n,a,q=93,k=1,cut=3):
    a=u8(np.clip(a,0,1)); m=cv2.dilate((a.max(2)>cut).astype(np.uint8),np.ones((9,9))); m[340:356,600:616]=1 if not m.any() else m[340:356,600:616]; y,x=np.where(m); x0,x1,y0,y1=x.min()//8*8,min(W,(x.max()+8)//8*8),y.min()//8*8,min(H,(y.max()+8)//8*8)
    a=a[y0:y1,x0:x1]; b=cv2.resize(a,((x1-x0)//k,(y1-y0)//k),interpolation=cv2.INTER_AREA) if k>1 else a; cv2.imwrite(O+n+'.jpg',b,[1,q]); B.append(f'{n} {x0} {y0} {x1-x0} {y1-y0}')
for f in os.listdir(O): os.remove(O+f)
f=front0(); m=np.zeros((H,W),np.float32)
s=(X1-X0)/(np.polyval(FIT[1],0)-np.polyval(FIT[0],0)); ox,oy=X0-np.polyval(FIT[0],0)*s,Y0-np.polyval(FIT[2],0)*s
for q in([(410,283),(520,300),(612,322),(618,372),(560,366),(462,346),(425,318)],[(838,350),(868,286),(884,284),(893,316),(872,345)],[(466,425),(530,428),(530,474),(466,470)],[(866,404),(892,404),(892,444),(866,444)]): cv2.fillPoly(m,[np.int32([(x*s+ox,y*s+oy) for x,y in q])],1)
m=cv2.GaussianBlur(m,(0,0),2.5)[...,None]; put('f_key',f*(1-m),cut=1); put('f_lamps',f*m,90)
for i in range(10): put('f_sw%02d'%i,glint(f,-.25+1.5*(i+.5)/10,.9)-f,84,2)
k=rest(lamp=0); r=rest(); put('r_key',k,cut=1); put('r_lamps',r-k,90); put('r_brake',rest(brake=1)-r,90); init()
g=rshow(clips.R.plate(ang=0,blur=.75),fl=road(0,0)); put('r_go',g-(r-k),cut=1)
for i in range(8): put('r_sw%02d'%i,rshow(clips.R.plate(ang=0,blur=.75,c=1.3-1.6*i/8),fl=road(0,0))-g,84,2)
open(O+'boxes.txt','w').write('\n'.join(B)+'\n'); print(B[:3],B[12:16]); cv2.imwrite('z.jpg',np.hstack([cv2.resize(u8(f*m*1.),(640,360)),cv2.resize(u8(f*(1-m)),(640,360))]))
