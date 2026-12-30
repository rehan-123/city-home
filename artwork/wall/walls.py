import cv2,numpy as np
W,H=1280,720; S=2; w,h=W*S,H*S
yy,xx=np.mgrid[0:h,0:w].astype(np.float32); X=xx/S; Y=yy/S
def g(cx,cy,sx,sy): return np.exp(-((X-cx)/sx)**2-((Y-cy)/sy)**2)
def sm(a,b,v): t=np.clip((v-a)/(b-a),0,1); return t*t*(3-2*t)
def col(c): return np.float32(c[::-1])[None,None]      # rgb in, bgr out
def ramp(v,pts):
    o=np.zeros(v.shape+(3,),np.float32); ks=[p[0] for p in pts]
    for i in range(3): o[...,i]=np.interp(v,ks,[p[1][2-i] for p in pts])
    return o
def finish(a,name,base=1.0,calm=0):
    # calm behind the clock and the song, dark towards the knobs and the dock
    k=1-.38*g(120,150,330,230)-.30*g(1130,330,260,300); k*=1-.93*sm(545,700,Y); k*=1-.45*sm(470,720,np.hypot((X-600)*.62,(Y-330)*1.05)*1.0)
    
    if calm: k*=(1-calm*g(150,250,250,210))*(1-calm*g(1075,395,250,130))
    a=a*np.clip(k,0,1)[...,None]*base; a=cv2.resize(a,(W,H),interpolation=cv2.INTER_AREA)
    r=np.random.default_rng(7); n=(r.random((H,W,1))+r.random((H,W,1))-1)*1.15+r.normal(0,.55,(H,W,1)); a=np.clip(a+n,0,255)
    cv2.imwrite('/home/claude/city/walls/%s.jpg'%name,np.round(a).astype(np.uint8),[1,91,cv2.IMWRITE_JPEG_SAMPLING_FACTOR,cv2.IMWRITE_JPEG_SAMPLING_FACTOR_444]); return a
HZ=392.
def showroom():
    wall=ramp(Y,[(0,(17,19,23)),(200,(33,36,42)),(HZ,(52,56,64))])
    wall+=g(590,300,470,210)[...,None]*col((74,79,90)); wall+=g(590,360,250,90)[...,None]*col((20,21,24))
    # tall panels with thin gaps, lit from above
    u=(X-590)/213.; gap=np.abs(u-np.round(u))*213; pan=1-.34*np.exp(-(gap/1.3)**2)+.10*np.exp(-((gap-3.4)/1.6)**2); wall*=pan[...,None]
    strip=np.exp(-((Y-34)/5.)**2)*sm(700,200,np.abs(X-590)); wall+=strip[...,None]*col((60,64,70)); wall+=(np.exp(-np.clip(Y-34,0,None)/95.)*sm(760,120,np.abs(X-590)))[...,None]*col((26,28,32))
    d=np.clip(Y-HZ,0,None); fl=ramp(d,[(0,(60,64,72)),(40,(44,47,53)),(150,(27,29,33)),(330,(12,13,15))])
    mir=np.zeros_like(wall); my=np.clip((2*HZ-Y)*S,0,h-1).astype(np.float32); mir=cv2.remap(wall,xx,my,cv2.INTER_LINEAR); mir=cv2.GaussianBlur(mir,(0,0),18*S/2,sigmaY=26*S/2); fl=fl*.62+mir*(.42*np.exp(-d/130.))[...,None]
    fl+=g(590,470,420,60)[...,None]*col((26,28,32))
    m=sm(HZ-1.2,HZ+1.2,Y)[...,None]; a=wall*(1-m)+fl*m; a*=(1-.42*np.exp(-((Y-HZ)/3.2)**2))[...,None]; return a
def city():
    r=np.random.default_rng(21); hz=372.
    a=ramp(Y,[(0,(8,11,22)),(190,(17,22,40)),(hz,(44,44,62)),(hz+1,(20,22,31)),(560,(10,11,16)),(720,(5,6,8))])
    a+=(g(600,hz,620,120)*(Y<hz))[...,None]*col((52,40,34))
    # blurred towers
    lay=np.zeros((h,w),np.float32); x=-40
    while x<W+40:
        bw=r.uniform(34,96); bh=r.uniform(60,250)*(1-.35*abs(x-640)/640); cv2.rectangle(lay,(int(x*S),int((hz-bh)*S)),(int((x+bw)*S),int(hz*S)),float(r.uniform(.35,.8)),-1); x+=bw*r.uniform(.7,1.3)
    lay=cv2.GaussianBlur(lay,(0,0),7*S); a*=(1-.62*lay*(Y<hz+2))[...,None]
    pal=[(255,196,120),(255,176,96),(255,226,184),(196,220,255),(150,196,255),(255,120,84),(110,220,214)]; pw=np.array([.26,.20,.20,.14,.09,.06,.05])
    def bokeh(n,rad,ymin,ymax,gain,seed):
        q=np.random.default_rng(seed); L=np.zeros((h,w,3),np.float32)
        for _ in range(n):
            cx=q.uniform(-20,W+20); t=q.beta(2.2,1.5); cy=ymin+(ymax-ymin)*t; R=q.uniform(*rad); c=np.float32(pal[q.choice(7,p=pw)][::-1])/255*q.uniform(.35,1)*gain
            R2=int(R*S)+3; x0,y0=int(cx*S)-R2,int(cy*S)-R2; x1,y1=x0+2*R2,y0+2*R2; X0,Y0,X1,Y1=max(0,x0),max(0,y0),min(w,x1),min(h,y1)
            if X1<=X0 or Y1<=Y0: continue
            d=np.hypot(xx[Y0:Y1,X0:X1]-cx*S,yy[Y0:Y1,X0:X1]-cy*S); disc=np.clip(R*S-d,0,2.4)/2.4*(.72+.28*(d/(R*S))**3); L[Y0:Y1,X0:X1]+=disc[...,None]*c
        return L
    L=bokeh(120,(5,11),180,hz-6,120,3)+bokeh(64,(12,22),200,hz-10,92,4)+bokeh(20,(24,38),170,hz-30,52,5)
    # headlights and tail lights low along the road
    q=np.random.default_rng(9)
    for i in range(26):
        cx=q.uniform(0,W); c=(255,236,206) if q.random()<.55 else (255,70,52); L+=0; R=q.uniform(7,14); d=np.hypot(X-cx,Y-(hz-q.uniform(2,14))); L+=(np.clip(R-d,0,1.2)/1.2*(.7+.3*np.clip(d/R,0,1)**3))[...,None]*np.float32(c[::-1])/255*q.uniform(60,130)
    a+=L
    my=np.clip((2*hz-Y)*S,0,h-1).astype(np.float32); mir=cv2.remap(L+a*.35,xx,my,cv2.INTER_LINEAR); mir=cv2.GaussianBlur(mir,(0,0),6*S,sigmaY=44*S)
    rip=.78+.22*np.sin(Y*.55+np.sin(X*.013)*2)*np.exp(-(Y-hz)/160); dd=np.clip(Y-hz,0,None); a+=(mir*(1.15*np.exp(-dd/150.)*rip*(Y>hz))[...,None]); return a
def dusk():
    hz=398.; a=ramp(Y,[(0,(10,18,40)),(120,(19,36,70)),(230,(44,68,104)),(310,(98,104,124)),(365,(176,140,122)),(hz,(214,164,126))])
    a+=(g(700,hz-6,330,60)*(Y<hz))[...,None]*col((44,30,16)); r=np.random.default_rng(12)
    # long thin clouds, lit from below
    n=np.zeros((h,w),np.float32)
    for o,(sx,sy,k) in enumerate([(150,9,1.),(70,5,.6),(34,3,.35)]):
        t=cv2.GaussianBlur(r.normal(0,1,(h//2,w//2)).astype(np.float32),(0,0),sx*S/2,sigmaY=sy*S/2); t/=t.std(); n+=cv2.resize(t,(w,h),interpolation=cv2.INTER_CUBIC)*k
    c=sm(.35,1.9,n)*sm(60,210,Y)*sm(hz,hz-70,Y); a=a*(1-.40*c[...,None])+c[...,None]*ramp(Y,[(80,(36,48,80)),(260,(120,96,112)),(380,(220,150,112))])*.62
    def ridge(base,amp,seed,rough):
        q=np.random.default_rng(seed); p=np.zeros(w,np.float32); 
        for f in range(1,8): p+=np.sin(np.arange(w)/w*2*np.pi*f*rough+q.uniform(0,6.3))*q.uniform(.4,1)/f
        return base-amp*(p-p.min())/(p.max()-p.min())
    for base,amp,seed,ro,cc in ((hz+2,92,4,1.3,(74,82,106)),(hz+3,58,8,1.9,(46,52,72)),(hz+4,30,15,2.8,(24,28,40))):
        e=ridge(base,amp,seed,ro)[None,:]; m=np.clip((Y-e)*S/1.6+.5,0,1); fog=sm(0,1,(Y-e)/(hz-e+1))[...,None]*.35; a=a*(1-m[...,None])+(col(cc)*(1-fog)+col((128,112,112))*fog)*m[...,None]
    d=np.clip(Y-hz,0,None); road=ramp(d,[(0,(52,50,56)),(26,(38,39,46)),(130,(23,25,31)),(330,(9,10,13))]); road+=(np.exp(-d/70.)*np.exp(-((X-700)/360)**2))[...,None]*col((58,42,30))
    gr=r.normal(0,1,(h,w)).astype(np.float32); gr=cv2.GaussianBlur(gr,(0,0),5,sigmaY=1.2); road*=(1+.05*gr/gr.std())[...,None]
    m=sm(hz-1,hz+1.5,Y)[...,None]; return a*(1-m)+road*m
finish(showroom(),'showroom'); finish(city(),'city',1.0,.55); finish(dusk(),'dusk',1.0,.22)
