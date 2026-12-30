"""Every clip the home screen plays, made from Rehan's own Power On and Power Off films and his rear photo. 1280 x 720, 30 a second."""
import cv2,numpy as np,sys,os,subprocess,plate
from front import *
from rear import grade,G as RM
ON,OFF='/home/claude/foot/sr_on/%03d.jpg','/home/claude/foot/sr_off/%03d.jpg'; FPS=30
yy2,xx2=np.mgrid[0:H,0:W].astype(np.float32)
def pic(p,i):
    a=cv2.imread(p%i).astype(np.float32)/255; return plate.film(i,a,cv2.imread(p%35).astype(np.float32)/255) if p==OFF else a          # the number plate is blank
def src(p,f,n):
    f=min(n,max(1,f)); i=int(f); r=f-i; a=pic(p,i); return a if r<.03 or i>=n else a*(1-r)+pic(p,i+1)*r
def full(a,lamps=0): a=cv2.resize(a,(1280,750),interpolation=cv2.INTER_AREA)[15:735]; return np.clip(tone(a,1,lamps),0,1)
def ease(t): t=min(1,max(0,t)); return t*t*t*(t*(6*t-15)+10)

# ---- parked, from the Power On film ----------------------------------------------------------------------------------
def park(i,n=360):
    """The film's own camera drifts round the car and back while a light runs along the shine. Ends exactly where it began."""
    u=i/n; c=(u*2)%1; return glint(car(.5-.5*np.cos(2*np.pi*u)),-.25+1.5*c,.75*sf(0,.1,c)*sf(1,.9,c))
_f0=None
def front0():
    global _f0
    if _f0 is None: _f0=car(0)
    return _f0
def wake(i,n=54):
    """Light finds the car from the back to the nose, the way the Power On film does it."""
    a=front0(); u=i/(n-1); e=-.12+1.62*sf(0,1,u*1.02); x=(xx2-X0)/(X1-X0)+.18*(yy2-350)/350; m=sf(e,e-.42,x)[...,None]; return glint(a*m,e-.12,1.3*sf(0,.15,u)*sf(1,.8,u),.13)
def dive(i,n=165):
    """Tap the car: the camera goes from the home view into the grille, waits for the badge to light, and comes back."""
    D,Q=80,28; k=ease(i/D) if i<D else 1 if i<D+Q else ease(1-(i-D-Q)/(n-D-Q)); f=78+(166-78)*k+(10*np.sin(np.pi*(i-D)/Q) if D<=i<D+Q else 0); w=sf(.10,.62,k)
    if f<117.9: u=np.clip((f-78)/38,0,1); a=car(u); x0,x1,y0,_,m=[np.polyval(q,u) for q in FIT]; s=(X1-X0)/(x1-x0); o=np.float32([X0-x0*s,Y0-y0*s])
    else: x0,x1,y0,_,m=[np.polyval(q,1.) for q in FIT]; s=(X1-X0)/(x1-x0); o=np.float32([X0-x0*s,Y0-y0*s])
    if w<=0: return a
    b=tone(src(ON,f,240)); g=np.clip(.29/m,1,1.8); g=g*(1-w)+w*1.; b=b*g; b=np.where(b<.72,b,.72+.28*np.tanh((b-.72)/.28)); fe=cv2.resize(FE[...,0],(2048,1200))[...,None]*(1-sf(.5,1,w))+sf(.5,1,w); S=s*(1.25/s)**w; O=np.float32([(o[0]*(1.25-S)+0*(S-s))/(1.25-s),(o[1]*(1.25-S)-15*(S-s))/(1.25-s)])
    z=cv2.warpAffine((b*fe).astype(np.float32),np.float32([[S,0,O[0]*2+.5],[0,S,O[1]*2+.5]]),(W*2,H*2),flags=cv2.INTER_CUBIC); return np.clip(cv2.resize(z,(W,H),interpolation=cv2.INTER_AREA),0,1)

# ---- driving, from the rear photo ------------------------------------------------------------------------------------
class Rear:
    """Half-size plates of the graded photo, with both alloys unwrapped so they can turn. Units below are photo pixels."""
    S=.361; O=(309.,203.)                                             # photo to screen: the car sits between the columns
    def __init__(s):
        o,A=grade(); o=plate.photo(o); h=lambda z:cv2.resize(z.astype(np.float32),(1740,930),interpolation=cv2.INTER_AREA); s.a=h(A); s.o=h(o*A[...,None]); em,br=RM('em'),RM('brake'); s.em,s.br=h(em),h(br)
        s.o[...]=np.clip(s.o*1.06,0,1); y,x=np.mgrid[0:930,0:1740].astype(np.float32); s.x,s.y=x,y; s.wh=[]
        for cx,cy,rx,ry,sk in((778,705,93,115,.02),(1584,525,45,77,.02)):
            n=256; t=np.linspace(-1,1,n,dtype=np.float32); X,Y=np.meshgrid(t,t); tex=cv2.remap(s.o,cx+X*rx+Y*rx*sk,cy+Y*ry-X*ry*sk,cv2.INTER_LINEAR); u,v=(x-cx)/rx,(y-cy)/ry; u,v=u-sk*v,v+sk*u; r=np.hypot(u,v); s.wh.append((tex,((u+1)*.5*(n-1)).astype(np.float32),((v+1)*.5*(n-1)).astype(np.float32),sf(.985,.93,r)[...,None]))
        # the tail lamp's light on the boot, bumper and side, as in the Power Off film
        g=cv2.GaussianBlur(cv2.resize(s.em,(435,232),interpolation=cv2.INTER_AREA),(0,0),20); s.sp=cv2.resize(g,(1740,930))*s.a[...,None]
    def plate(s,ang=None,blur=0,c=None,lamp=1,brake=0,body=None):
        o=s.o.copy()
        if ang is not None:
            for tex,u,v,m in s.wh:
                n=tex.shape[0]; k=7 if blur else 1; t=sum(cv2.warpAffine(tex,cv2.getRotationMatrix2D((n/2-.5,n/2-.5),-np.degrees(ang+blur*(j/(k-1)-.5) if k>1 else ang),1),(n,n),borderMode=cv2.BORDER_REPLICATE) for j in range(k))/k; o=o*(1-m)+cv2.remap(t,u,v,cv2.INTER_LINEAR)*m
        if c is not None:                                             # a light running along what already shines
            l=o.max(2); sh=cv2.GaussianBlur(sf(.14,.5,l),(0,0),2); b=np.exp(-(((s.x-50)/1628+.10*(s.y-400)/400-c)/.085)**2)*s.a; o=o+(o*(.95*(sh*b))[...,None]+(.13*b*sf(.03,.2,l))[...,None]*o/(l[...,None]+.05))*np.clip(1-l,0,1)[...,None]**1.2
        if body is not None: o=o*body[...,None]
        t_=s.em.max(2,keepdims=True); d_=np.clip(s.o.max(2,keepdims=True)*2.2,.35,1.25); e=(s.em*(1.0*lamp+.5*brake)+s.br*brake*.6)*d_; o=o+e+s.sp*np.float32([.22,.13,.80])*(.34*lamp+.62*brake)*.5
        return o
R=None
def road(k,d):
    """A dark floor, a soft shadow and slow lane marks that follow the photo's own perspective."""
    X,Y=(xx2-Rear.O[0])/Rear.S,(yy2-Rear.O[1])/Rear.S; out=np.zeros((H,W),np.float32)
    pool=np.exp(-(((xx2-650)/430)**2+((yy2-505)/62)**2)); sh=np.exp(-(((yy2-(518-.30*(xx2-596)*sf(596,900,xx2)-0*xx2))/16)**2))*sf(330,420,xx2)*sf(935,870,xx2); out+=.050*pool*(1-.8*sh)
    fl=out[...,None]*np.float32([1.25,1.0,.95])
    if k>0:
        vx,vy=3031.,189.; p0=np.float32([560.,1010.]); z1=.80; dz=.567/2.6; m=np.zeros((H,W),np.float32)
        for j in range(-1,5):
            t0=j*6.-(d%6.)-1.5; t1=t0+1.5; q=[]
            for t,o in((t0,-.026),(t1,-.026),(t1,.026),(t0,.026)):
                z=z1+t*dz
                if z<.25: z=.25
                q.append(((p0[0]*z1+t*vx*dz)/z*Rear.S+Rear.O[0],((p0[1]*z1+t*vy*dz)+o*520*z1)/z*Rear.S+Rear.O[1]))
            cv2.fillConvexPoly(m,np.int32(np.round(np.float32(q)*16)),1.,cv2.LINE_AA,4)
        m=cv2.GaussianBlur(m,(0,0),2.2,sigmaY=.9)*sf(330,470,xx2)*sf(935,840,xx2)*sf(572,530,yy2); fl=fl+m[...,None]*.30*k*np.float32([1.03,1,.98])
    return fl
def rshow(o,z=1.,at=(300.,330.),fl=None):
    """Puts the rear plate on the screen, zoomed by z about photo point at."""
    s=Rear.S*z; tx,ty=Rear.O[0]+at[0]*(Rear.S-s),Rear.O[1]+at[1]*(Rear.S-s); f=min(1,s*2.1); q=cv2.resize(o,None,fx=f,fy=f,interpolation=cv2.INTER_AREA) if f<1 else o; a=cv2.resize(R.a,None,fx=f,fy=f,interpolation=cv2.INTER_AREA) if f<1 else R.a
    M=np.float32([[s/f,0,tx],[0,s/f,ty]]); w=lambda p:cv2.resize(cv2.warpAffine(p,M*np.float32([[2,2,2],[2,2,2]]),(W*2,H*2),flags=cv2.INTER_LINEAR),(W,H),interpolation=cv2.INTER_AREA); im,al=w(q),w(a)
    if fl is not None: im=im+fl*(1-al[...,None])
    hot=np.clip(im-.70,0,2); b=cv2.GaussianBlur(cv2.resize(hot,(320,180),interpolation=cv2.INTER_AREA),(0,0),3)*.5+cv2.GaussianBlur(cv2.resize(hot,(320,180),interpolation=cv2.INTER_AREA),(0,0),11)*.55; im=im+cv2.resize(b,(W,H)); return np.where(im<.75,im,.75+.25*np.tanh((im-.75)/.25))
TW=2*np.pi/5
def roll(i): return (i*.105)%TW
def init():
    global R
    if R is None: R=Rear()
def rest(lamp=1,brake=0,body=1.): init(); return rshow(R.plate(lamp=lamp,brake=brake)*1. if body==1 else R.plate(lamp=lamp,brake=brake,body=np.full(R.a.shape,body,np.float32)),fl=road(0,0)*body)
def drive(i,n=120):
    """Fixed view, so nothing pulls the eye: alloys turning, one light at a time sliding from nose to tail, slow lane marks."""
    init(); u=(i/60)%1; return rshow(R.plate(ang=roll(i)%TW,blur=.75,c=1.3-1.6*u),fl=road(1,i*24/n))
def leave(i,n=66):
    """Setting off: the tail lamp wakes in the dark, light opens up the car from the back as the camera eases away, and the wheels take up."""
    init(); t=i/30; k=i-n; lamp={2:.5,3:.9,4:.25,5:.2,6:.7}.get(i,sf(5,10,i)); e=-.15+1.65*ease((t-.25)/1.45); x=(R.x-50)/1628; body=sf(e,e-.45,x)*sf(.15,.6,t); z=1+.30*(1-ease(t/1.95)); g=sf(.9,2.1,t); u=((i-n)/60)%1
    return rshow(R.plate(ang=roll(k)%TW,blur=.75*g,c=(1.3-1.6*u) if g>.5 else e-.1,lamp=lamp,body=body),z,fl=road(g,k*24/120)*sf(.5,1.7,t))
def arrive(i,n=54): return wake(i,n)
# ---- the two films, full screen --------------------------------------------------------------------------------------
def intro(i,n=240): return full(src(ON,i+1,240))*sf(n-1,n-10,i)
def bye(i,n=102):
    """The Power Off film, quickened: the stereo may only have a second or two of power left, so the car goes first and the badge follows."""
    if i<46: return full(src(OFF,5+i*97/46.,180),40)
    if i<84: return full(src(OFF,104+(i-46)*50/38.,180))*sf(84,77,i)
    return np.zeros((H,W,3),np.float32)
SHOTS=[('intro',240),('park',360),('leave',66),('drive',120),('wake',54),('dive',165),('bye',102)]
def sheet(name,ids,out,c=3):
    o=[]
    for i in ids: a=cv2.resize((np.clip(globals()[name](i),0,1)*255).astype(np.uint8),(640,360),interpolation=cv2.INTER_AREA); cv2.putText(a,f'{name} {i}',(8,20),0,.5,(150,150,150),1); o.append(a)
    while len(o)%c: o.append(o[0]*0)
    cv2.imwrite(out,cv2.vconcat([cv2.hconcat(o[j:j+c]) for j in range(0,len(o),c)]),[1,92])
