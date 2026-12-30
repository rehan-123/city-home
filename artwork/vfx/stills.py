"""Layered stills of the same two views, for the arrival and goodbye lights, and as the fallback if the film can't play.
Each layer is cut to the part that isn't black; boxes.txt says where it goes on the 1280 x 720 screen."""
from anim import *
O='/home/claude/city/car/'; os.makedirs(O,exist_ok=True); H0=616; B=[]
u8=lambda a:np.clip(a*255+.5,0,255).astype(np.uint8)
def put(n,a,q=93,k=1,cut=3):
    a=u8(np.clip(a,0,1))[:H0]; m=cv2.dilate((a.max(2)>cut).astype(np.uint8),np.ones((9,9))) if cut else np.ones(a.shape[:2],np.uint8); y,x=np.where(m); x0,x1,y0,y1=x.min()//8*8,min(1280,(x.max()+8)//8*8),y.min()//8*8,min(H0,(y.max()+8)//8*8)
    a=a[y0:y1,x0:x1]; b=cv2.resize(a,((x1-x0)//k,(y1-y0)//k),interpolation=cv2.INTER_AREA) if k>1 else a; cv2.imwrite(O+n+'.jpg',b,[1,q]); B.append(f'{n} {x0} {y0} {x1-x0} {y1-y0}')
if __name__=='__main__':
    c=Car()
    for f in os.listdir(O): os.remove(O+f)
    f=still(c); key=shoot(c,FRONT,light(sw=0,lamp=0)); put('f_key',key,cut=0); put('f_lamps',f-key,90)
    for i in range(10): a=(i+.5)/10; put('f_sw%02d'%i,(shoot(c,FRONT,light(sweep=3.6-7.2*a,sw=.85,sweep2=2.6-7.2*a))-f),84,2)
    r=rest(c); key=rest(c,lamp=0); put('r_key',key,cut=0); put('r_lamps',r-key,90); put('r_brake',rest(c,brake=1.)-r,90); g=shoot(c,REAR,light(sw=0),spin=roll(0),blur=.85); put('r_go',g-(r-key),cut=0)
    for i in range(8): put('r_sw%02d'%i,shoot(c,REAR,light(**band(i*12,96,.6)),spin=roll(0),blur=.85)-g,84,2)
    open(O+'boxes.txt','w').write('\n'.join(B)+'\n'); cv2.imwrite('s0.png',u8(f)); cv2.imwrite('s1.png',u8(drive(c,10))); cv2.imwrite('s2.png',u8(park(c,144))); print(B)
