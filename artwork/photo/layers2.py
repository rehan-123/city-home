"""Turns the enhanced photos into light layers. Coordinates are in cut-out pixels; S is how many pixels each one gets."""
import cv2,numpy as np
S=2; X0=Y0=0
def sm(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def poly(sh,p,blur=3):
    m=np.zeros(sh[:2],np.uint8); cv2.fillPoly(m,[np.int32([((x-X0)*S*16,(y-Y0)*S*16) for x,y in p])],255,cv2.LINE_AA,4); return (cv2.GaussianBlur(m,(0,0),blur*S) if blur else m).astype(np.float32)[...,None]/255
def g(a,s):
    s=s*S; k=max(1,int(s/3)); h,w=a.shape[:2]; b=cv2.resize(a,(max(1,w//k),max(1,h//k)),interpolation=cv2.INTER_AREA); b=cv2.GaussianBlur(b,(0,0),s/k); b=cv2.resize(b,(w,h),interpolation=cv2.INTER_LINEAR); return b if b.ndim==a.ndim else b[...,None]
def lum(a): return (a@np.float32([.114,.587,.299]))[...,None]
SRC={'front':(120-0,1230-1100,'front_i.png'),'rear':(280-200,820-740,'rear2_i.png')}
def begin(k,box,s):
    """Cuts the working window out of the enhanced photo at the wanted size."""
    global S,X0,Y0
    S=s; X0,Y0=box[:2]; dx,dy,_=SRC[k]; im=cv2.imread(k+'_ai.png'); w,h=int((box[2]-box[0])*S),int((box[3]-box[1])*S); q=S/4; M=np.float32([[q,0,(-dx-X0)*S],[0,q,(-dy-Y0)*S]])
    if q<1: im=cv2.GaussianBlur(im,(0,0),.42/q)
    P=cv2.warpAffine(im,M,(w,h),flags=cv2.INTER_LINEAR).astype(np.float32)/255; Y,X=np.mgrid[0:h,0:w].astype(np.float32); return P,(X/S+X0)[...,None],(Y/S+Y0)[...,None]
def split(p):
    """The blue LED strip's own light, and the photo without it."""
    B,G,R=cv2.split(p); e=np.clip(B-np.maximum(G*1.04,R*.50)-.012,0,1); near=cv2.blur(sm(.03,.16,e),(7*S|1,7*S|1) if isinstance(S,int) else (9,9))
    c=np.clip(G-R*1.02,0,1)*near; G=G-c; B=np.minimum(B-e,B-c); B=np.where(near>.2,np.minimum(B,np.maximum(G,R)*1.02),B)  # cyan edges are the strip as well
    return np.clip(e+c*.7,0,1)[...,None],cv2.merge([B,G,R])
def curve(a,gain,gam): return np.clip(a*gain,0,1)**gam
def mask(k,sh,cuts,er):
    n=SRC[k][2]; m=cv2.imread(n,0); a=cv2.GaussianBlur(cv2.resize(m,None,fx=2,fy=2,interpolation=cv2.INTER_CUBIC),(0,0),1.6).astype(np.float32)/255; a=sm(.5,.88,a); global S,X0,Y0; o=(S,X0,Y0); S,X0,Y0=2,0,0
    for c in cuts: a*=1-poly(a.shape,c,0)[...,0]
    S,X0,Y0=o; a=(a*255).astype(np.uint8); n,l,st,_=cv2.connectedComponentsWithStats((a>90).astype(np.uint8)); a[l!=1+np.argmax(st[1:,4])]=0
    a=cv2.erode(a,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(2*er-1,2*er-1))); q=S/2; a=cv2.warpAffine(a,np.float32([[q,0,-X0*S],[0,q,-Y0*S]]),(sh[1],sh[0]),flags=cv2.INTER_LINEAR); return (cv2.GaussianBlur(a,(0,0),.75*S).astype(np.float32)/255)[...,None]
def front(box=(-300,-110,1780,1110),s=2):
    # work area: the photo with room on the left; F maps cut-out pixels to it
    P,X,Y=begin('front',box,s); F=lambda p:p
    m=mask('front',P.shape,[[(1404,430),(1404,498),(1432,530),(1452,575),(1540,575),(1540,430)],[(0,0),(1040,0),(1040,232),(1090,250),(1095,0)]][:1],5)
    e,b=split(P); H,Wd=P.shape[:2]
    gr=sm(.0,.05,b[...,1:2]-b[...,2:3]); b=b*(1-gr*.9)+lum(b)*gr*.9     # the station's green out of the chrome
    glass=np.maximum(poly(P.shape,F([(462,108),(640,92),(790,96),(870,112),(1000,190),(1098,285),(1060,300),(880,292),(700,316),(545,306)]),4),poly(P.shape,F([(150,195),(240,110),(330,85),(400,130),(438,215),(430,270),(300,262),(180,215)]),4))
    dim=1-glass*.62; ink=b*(1-glass*.6)+lum(b)*glass*.6
    dim=dim*(1-.5*poly(P.shape,F([(1165,790),(1385,730),(1390,800),(1165,866)]),2))*(1-.75*poly(P.shape,F([(925,318),(1010,318),(1010,372),(925,372)]),10))
    head=np.maximum(poly(P.shape,F([(636,500),(770,528),(960,566),(1012,582),(1066,684),(1040,688),(900,662),(735,612),(690,572)]),2),poly(P.shape,F([(1380,470),(1412,505),(1412,600),(1396,612)]),2)); fog=np.zeros(P.shape[:2],np.float32); cv2.ellipse(fog,(int((868-X0)*S),int((848-Y0)*S)),(int(47*S),int(41*S)),0,0,360,1,-1,cv2.LINE_AA); fog=cv2.GaussianBlur(fog,(0,0),5*S)[...,None]; halo=np.exp(-(((X-868)/95)**2+((Y-848)/80)**2))
    lamp=np.maximum(head,fog)
    key=curve(ink,1.02,1.22)*dim*(1-lamp*.78)*(1-halo*.55)*m
    lit=curve(P,1.12,.95)*lamp*m; lit=np.where(head>.02,lit*.72+lum(lit)*np.float32([.30,.29,.28]),lit)
    sp=np.zeros_like(P)
    for x,y,r,k,c in((806,578,13,1.0,(1,.98,.94)),(930,582,9,.9,(.62,.86,1)),(868,848,30,1.0,(.93,1,1)),(1403,548,6,.8,(.9,.95,1))): cv2.circle(sp,(int((x-X0)*S),int((y-Y0)*S)),int(r*S),[k*q for q in c],-1,cv2.LINE_AA)
    sp=cv2.GaussianBlur(sp,(0,0),3*S)
    glow=g(sp,16)*1.5+g(sp,55)*2.6+g(sp,150)*3.0
    gnd=1-sm(.0,.4,g(m,3)); below=sm(930,985,Y)*(1-sm(985,1022,Y))
    pool=lum(P)*gnd*below*np.exp(-(((X-930)/330)**2+((Y-985)/80)**2))*1.1*np.float32([.86,.97,1])
    lamps=lit+sp*.9+glow*(.55+.45*m)+pool
    # the LED light: on the body, and on the ground beside the car
    d=cv2.distanceTransform((m[...,0]<.5).astype(np.uint8),cv2.DIST_L2,5)[...,None]/S
    side=sm(-110,150,X)*(1-sm(540,700,X))*sm(470,680,Y+.35*X)*np.exp(-np.clip(d-60,0,None)/115)*(1-sm(870,1022,Y))
    rim=e*m*1.55*(1-glass*.5)*(1-head*.7)+(e*.95+g(e,26)*.12)*gnd*side*.95
    bright=curve(ink,1.55,.92)*(1-glass*.8)*(1-lamp*.8)*(1-halo*.6)*(1-.85*poly(P.shape,F([(925,318),(1010,318),(1010,372),(925,372)]),10))*(1-.45*poly(P.shape,F([(1165,790),(1385,730),(1390,800),(1165,866)]),2))*m
    return dict(key=key,rim=rim,lamps=lamps,bright=bright,m=m,photo=P,led=e)

def ell(img,c,rx,ry,k):
    """Spins the wheel: unrolls the rim's ellipse, blurs it round, rolls it back."""
    n=720; R=int(max(rx,ry)*1.0); t=np.linspace(0,2*np.pi,n,endpoint=False,dtype=np.float32); r=np.linspace(0,1,R,dtype=np.float32)
    T,Q=np.meshgrid(t,r); pol=cv2.remap(img,c[0]+rx*Q*np.cos(T),c[1]+ry*Q*np.sin(T),cv2.INTER_LINEAR)
    w=int(n*k)|1; pol=cv2.blur(cv2.hconcat([pol,pol,pol]),(w,1))[:,n:2*n]; pol=pol.reshape(R,n,-1)
    H,Wd=img.shape[:2]; Y,X=np.mgrid[0:H,0:Wd].astype(np.float32); u=(X-c[0])/rx; v=(Y-c[1])/ry; q=np.sqrt(u*u+v*v); a=np.mod(np.arctan2(v,u),2*np.pi)*n/(2*np.pi)
    o=cv2.remap(cv2.hconcat([pol,pol[:,:2]]),a.astype(np.float32),(q*(R-1)).astype(np.float32),cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE).reshape(H,Wd,-1); return o,(1-sm(.93,1.0,q))[...,None]
VP=(2398,377); WH=[((778,705),98,122),((1583,522),45,80)]
def rear(box=(-20,-20,2120,1110),s=2):
    P,X,Y=begin('rear',box,s); F=lambda p:p
    roof=[(0,0),(1740,0),(1740,300),(1660,335),(1560,268),(1470,236),(1400,192),(1330,150),(1240,108),(1150,82),(1000,62),(860,54),(725,56),(690,40),(655,36),(628,42),(628,66),(560,74),(420,112),(268,178),(112,196),(80,212),(74,260),(74,310),(60,380),(40,440),(0,450)]
    m=mask('rear',P.shape,[roof],5)
    e,b=split(P); H,Wd=P.shape[:2]
    glass=np.maximum(np.maximum(poly(P.shape,F([(268,186),(420,122),(590,78),(762,90),(640,160),(500,214)]),4),poly(P.shape,F([(716,212),(800,150),(868,116),(1000,98),(1108,98),(1146,268),(990,262),(792,258)]),3)),poly(P.shape,F([(1146,106),(1200,104),(1300,146),(1380,200),(1446,268),(1440,292),(1300,282),(1176,270)]),3))
    soft=g(lum(b),20)*np.float32([1,.95,.9]); lid=poly(P.shape,F([(118,203),(262,190),(420,226),(330,262),(300,258),(110,216)]),5); ink=b*(1-glass)+soft*glass; ink=ink*(1-lid)+g(b,9)*lid*.8
    dim=(1-.8*poly(P.shape,F([(296,186),(350,170),(480,205),(420,250),(318,250)]),9))*(1-.72*poly(P.shape,F([(1630,350),(1700,350),(1700,560),(1640,560)]),10))*(1-glass*.88)*(1-.5*poly(P.shape,F([(84,310),(180,345),(168,408),(84,368)]),2))
    red=poly(P.shape,F([(200,332),(284,286),(330,290),(548,344),(500,388),(300,404),(214,386)]),2); red2=poly(P.shape,F([(74,290),(90,300),(88,335),(74,330)]),2); lamp=np.maximum(red,red2)
    key=curve(ink,1.30,1.08)*dim*(1-lamp*.72)*m
    rl=curve(P,1.0,.9)*np.float32([.35,.6,1.0])*lamp*m
    lamps=rl*.72+(g(rl,14)*.28+g(rl,48)*.6)*np.float32([.5,.5,1])
    hot=np.clip(lum(rl)*1.9,0,1)*np.float32([.22,.26,1])+np.clip(lum(rl)*3-1.0,0,1)*np.float32([.55,.62,.3])
    brake=hot*lamp*m+(g(hot*lamp,14)*.8+g(hot*lamp,50)*2.0+g(hot*lamp,130)*2.2)*np.float32([.25,.28,1])
    # ground light, smeared along the direction of travel because the road is moving
    gnd=1-sm(.0,.4,g(m,3)); v=((VP[0]-X0)*S,(VP[1]-Y0)*S); ge=(e*.9+.10*lum(P))*sm(560,700,X)*sm(395,520,Y)
    n,R=1440,int(2600*S); pol=cv2.warpPolar(np.where(m<.5,ge,0).astype(np.float32),(R,n),v,R,cv2.INTER_LINEAR|cv2.WARP_FILL_OUTLIERS); wt=cv2.warpPolar((m[...,0]<.5).astype(np.float32),(R,n),v,R,cv2.INTER_LINEAR|cv2.WARP_FILL_OUTLIERS)
    pol=cv2.blur(cv2.blur(pol,(int(420*S),3)),(int(260*S),1))/(cv2.blur(cv2.blur(wt,(int(420*S),3)),(int(260*S),1))+.05); ge=cv2.warpPolar(pol.astype(np.float32),(Wd,H),v,R,cv2.INTER_LINEAR|cv2.WARP_INVERSE_MAP)[...,None]
    edge=870-.309*(X-800)                                           # where the light starts, beside the sill
    side=sm(-12,34,Y-edge)*np.exp(-np.clip(Y-edge-20,0,None)/85)*sm(560,1080,X)*(1-sm(1330,1690,X))*(1-sm(900,972,Y))
    rim=e*m*1.7*(1-glass*.8)*(1-lamp*.8)+ge*1.5*gnd*side
    bright=curve(ink,1.7,.95)*(1-.93*poly(P.shape,F([(290,170),(350,160),(490,196),(430,262),(310,262)]),12))*(1-glass)*(1-lamp*.8)*m
    wheels=[]; W3=key+rim*np.float32([.62,.60,.62])*.75
    for c,rx,ry in WH:
        c0,r0=c,(rx,ry); c=((c[0]-X0)*S,(c[1]-Y0)*S); rx*=S; ry*=S; spun,a=ell(W3,c,rx,ry,.20); wheels.append((c0,*r0,W3*a,spun*a)); key=key*(1-a); rim=rim*(1-a); bright=bright*(1-a)
    return dict(key=key,rim=rim,lamps=lamps,brake=brake,bright=bright,m=m,photo=P,led=e),wheels
