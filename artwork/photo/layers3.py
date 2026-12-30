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
def grey(b,wheels):
    """Tyres and black alloys stay neutral."""
    w=np.zeros(b.shape[:2],np.float32)
    for (cx,cy),ax in wheels: cv2.ellipse(w,(int((cx-X0)*S),int((cy-Y0)*S)),(int(ax[0]*S),int(ax[1]*S)),0,0,360,1,-1)
    w=g(w[...,None],4); return b*(1-w)+lum(b)*np.float32([1,.99,.98])*w,w
def soft_light(e,b,m,glass):
    """What the LED strip lit becomes plain soft light: maroon on paint, grey on tyres, wheels and trim."""
    q=g(b,5); mx=q.max(2,keepdims=True); sat=(q[...,2:3]-q[...,1:2])/(mx+.02); k=sm(.10,.32,sat); tint=np.float32([.38,.38,.40])*(1-k)+np.float32([.125,.115,.50])*k
    return np.clip(g(e,1.2),0,.75)*tint*m*(1-glass*.9)
def paint(a,pm):
    """Brings the panels the blue strip had washed out back to the bonnet's maroon. Highlights stay white, cold tints go grey."""
    l=lum(a); cold=sm(.0,.03,a[...,:1]-a[...,2:3]); a=a*(1-cold)+l*np.float32([1.0,.98,.97])*cold; l=lum(a); hi=sm(.30,.62,l); return a*(1-pm*(1-hi))+np.clip(l*np.float32([.50,.50,1.96]),0,1)*pm*(1-hi)
def floor(m,X,Y,cx,cy,rx,ry,y0,y1,amt):
    """A dim studio floor with a soft contact shadow, so the car stands on something."""
    d=cv2.distanceTransform((m[...,0]<.5).astype(np.uint8),cv2.DIST_L2,5)[...,None]/S; out=1-sm(0,.4,g(m,3)); return amt*np.exp(-(((X-cx)/rx)**2+((Y-cy)/ry)**2))*out*(.25+.75*sm(0,150,d))*sm(y0,y0+170,Y)*(1-sm(y1-150,y1,Y))*np.float32([1.0,.97,.95])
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
    b,_=grey(b,[((532,775),(112,212)),((103,478),(44,122))])
    gr=sm(.0,.05,b[...,1:2]-b[...,2:3]); b=b*(1-gr*.9)+lum(b)*gr*.9     # the station's green out of the chrome
    glass=np.maximum(poly(P.shape,F([(462,108),(640,92),(790,96),(870,112),(1000,190),(1098,285),(1060,300),(880,292),(700,316),(545,306)]),4),poly(P.shape,F([(150,195),(240,110),(330,85),(400,130),(438,215),(430,270),(300,262),(180,215)]),4))
    dim=1-glass*.62; ink=b*(1-glass*.6)+lum(b)*glass*.6
    dim=dim*(1-.5*poly(P.shape,F([(1165,790),(1385,730),(1390,800),(1165,866)]),2))*(1-.75*poly(P.shape,F([(925,318),(1010,318),(1010,372),(925,372)]),10))
    head=np.maximum(poly(P.shape,F([(636,500),(770,528),(960,566),(1012,582),(1066,684),(1040,688),(900,662),(735,612),(690,572)]),2),poly(P.shape,F([(1380,470),(1412,505),(1412,600),(1396,612)]),2)); fog=np.zeros(P.shape[:2],np.float32); cv2.ellipse(fog,(int((868-X0)*S),int((848-Y0)*S)),(int(47*S),int(41*S)),0,0,360,1,-1,cv2.LINE_AA); fog=cv2.GaussianBlur(fog,(0,0),5*S)[...,None]; halo=np.exp(-(((X-868)/95)**2+((Y-848)/80)**2))
    lamp=np.maximum(head,fog)
    key=curve(ink,1.10,1.16)*dim*(1-lamp*.78)*(1-halo*.55)*m+soft_light(e,b,m,glass)*.50*(1-head)
    door=poly(P.shape,F([(64,262),(98,196),(150,214),(262,262),(300,300),(420,318),(548,322),(640,470),(690,565),(742,618),(770,800),(790,952),(650,925),(612,690),(560,590),(500,556),(450,590),(428,720),(408,742),(330,640),(215,528),(136,488),(122,400),(96,348),(66,410)]),9)*(1-glass)*(1-sm(600,790,X))
    key=paint(key,door*.60)*(1-door*.10)+floor(m,X,Y,690,820,900,300,470,1022,.105)*sm(-140,330,X)*(1-sm(1290,1560,X))
    lit=curve(P,1.12,.95)*lamp*m; lit=np.where(head>.02,lit*.72+lum(lit)*np.float32([.30,.29,.28]),lit)
    sp=np.zeros_like(P)
    for x,y,r,k,c in((806,578,13,1.0,(1,.98,.94)),(930,582,9,.9,(.62,.86,1)),(868,848,30,1.0,(.93,1,1)),(1403,548,6,.8,(.9,.95,1))): cv2.circle(sp,(int((x-X0)*S),int((y-Y0)*S)),int(r*S),[k*q for q in c],-1,cv2.LINE_AA)
    sp=cv2.GaussianBlur(sp,(0,0),3*S)
    glow=g(sp,16)*1.5+g(sp,55)*2.6+g(sp,150)*3.0
    gnd=1-sm(.0,.4,g(m,3)); pool=gnd*sm(925,985,Y)*(1-sm(955,1022,Y))*np.exp(-(((X-900)/300)**2+((Y-965)/60)**2))*.16*np.float32([.92,.98,1])
    lamps=lit+sp*.9+glow*(.55+.45*m)+pool
    # the LED light: on the body, and on the ground beside the car
    d=cv2.distanceTransform((m[...,0]<.5).astype(np.uint8),cv2.DIST_L2,5)[...,None]/S
    side=sm(-110,150,X)*(1-sm(540,700,X))*sm(470,680,Y+.35*X)*np.exp(-np.clip(d-60,0,None)/115)*(1-sm(870,1022,Y))
    rim=e*m*1.55*(1-glass*.5)*(1-head*.7)+(e*.95+g(e,26)*.12)*gnd*side*.95
    bright=curve(ink,1.55,.92)*(1-glass*.8)*(1-lamp*.8)*(1-halo*.6)*(1-.85*poly(P.shape,F([(925,318),(1010,318),(1010,372),(925,372)]),10))*(1-.45*poly(P.shape,F([(1165,790),(1385,730),(1390,800),(1165,866)]),2))*m
    q=np.clip(halo*1.6,0,1); bright=bright*(1-q)+lum(bright)*np.float32([.50,.52,.60])*q; bright=paint(bright,door*.55)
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
    b,_=grey(b,[((752,700),(160,176)),((1572,520),(72,110))])
    glass=np.maximum(np.maximum(poly(P.shape,F([(268,186),(420,122),(590,78),(762,90),(640,160),(500,214)]),4),poly(P.shape,F([(716,212),(800,150),(868,116),(1000,98),(1108,98),(1146,268),(990,262),(792,258)]),3)),poly(P.shape,F([(1146,106),(1200,104),(1300,146),(1380,200),(1446,268),(1440,292),(1300,282),(1176,270)]),3))
    soft=g(lum(b),20)*np.float32([1,.95,.9]); lid=poly(P.shape,F([(118,203),(262,190),(420,226),(330,262),(300,258),(110,216)]),5); ink=b*(1-glass)+soft*glass; ink=ink*(1-lid)+g(b,9)*lid*.8
    dim=(1-.8*poly(P.shape,F([(296,186),(350,170),(480,205),(420,250),(318,250)]),9))*(1-.72*poly(P.shape,F([(1630,350),(1700,350),(1700,560),(1640,560)]),10))*(1-glass*.88)*(1-.5*poly(P.shape,F([(84,310),(180,345),(168,408),(84,368)]),2))
    red=poly(P.shape,F([(200,332),(284,286),(330,290),(548,344),(500,388),(300,404),(214,386)]),2); red2=poly(P.shape,F([(74,290),(90,300),(88,335),(74,330)]),2); lamp=np.maximum(red,red2)
    key=curve(ink,1.42,1.06)*dim*(1-lamp*.72)*m+soft_light(e,b,m,glass)*.55*(1-lamp)
    wh=np.zeros(P.shape[:2],np.float32)
    for (cx,cy),ax in(((752,700),(168,182)),((1572,520),(76,114))): cv2.ellipse(wh,(int((cx-X0)*S),int((cy-Y0)*S)),(int(ax[0]*S),int(ax[1]*S)),0,0,360,1,-1)
    plate=poly(P.shape,F([(78,300),(186,340),(172,414),(78,372)]),2); body=(1-g(wh[...,None],4))*(1-np.clip(glass+lamp+plate,0,1))*m
    key=paint(key,body*.34)+floor(m,X,Y,900,760,900,290,430,975,.105)*sm(-100,330,X)*(1-sm(1440,1720,X))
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
    bright=paint(bright,body*.3)
    wheels=[]; W3=key*1.15
    for c,rx,ry in WH:
        c0,r0=c,(rx,ry); c=((c[0]-X0)*S,(c[1]-Y0)*S); rx*=S; ry*=S; spun,a=ell(W3,c,rx,ry,.20); wheels.append((c0,*r0,W3*a,spun*a)); key=key*(1-a); rim=rim*(1-a); bright=bright*(1-a)
    return dict(key=key,rim=rim,lamps=lamps,brake=brake,bright=bright,m=m,photo=P,led=e),wheels
