from eng import *
from eng import _f
from scipy.interpolate import LinearNDInterpolator
sl=ctypes.CDLL('/home/claude/vfx/s.so'); GZ=-.305; YC=.76; ARCH=.366
class Car:
    def __init__(s):
        M=np.load('model.npz'); s.b={}
        for k in('rear','front'):
            t=np.load(f'mat_{k}.npz'); P,n,face=M[k+'_P'].copy(),M[k+'_n'].copy(),M[k+'_face']; h,w=P.shape[:2]; A=t['m'].astype(np.float32)
            c,_=cv2.findContours((A>.5).astype(np.uint8),cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); c=max(c,key=cv2.contourArea); fill=cv2.drawContours(np.zeros(A.shape,np.uint8),[c],-1,255,-1); A=np.maximum(A,cv2.erode(fill,np.ones((7,7))).astype(np.float32)/255); a1=cv2.resize(A,(w,h),interpolation=cv2.INTER_AREA)
            r=lambda z:cv2.resize(z.astype(np.float32),(w,h),interpolation=cv2.INTER_AREA)
            if k=='rear': yy=P[...,1]; P[...,1]=np.where(yy>.15,.15+(yy-.15)*.78,yy)
            ok=a1>.5; pm=(r(t['paint'])>.5)&ok; n0=n.copy()
            for cx in((1.3,-1.3) if k=='rear' else (1.3,)): s.arch(P,pm,cx,k)
            x,y,z=P[...,0],P[...,1],P[...,2]
            jump=np.zeros((h,w),np.float32); jump[1:-1,1:-1]=np.maximum(np.abs(P[1:-1,2:]-P[1:-1,:-2]).max(2),np.abs(P[2:,1:-1]-P[:-2,1:-1]).max(2)); edge=cv2.distanceTransform(ok.astype(np.uint8),cv2.DIST_L2,5); jj=cv2.GaussianBlur(cv2.dilate(jump,np.ones((3,3))),(0,0),3.5); ok&=~((jj>.034)&(edge<20)); ok&=edge>2.2
            wheel=(np.hypot(x+1.3,z)<.318)|(np.hypot(x-1.3,z)<.318); wheel&=(y<.35); arch=r(t['arch'])>.5; tw=r(t['wheel'])>.5
            near=(y<.42)&(z<.5); ra=np.minimum(np.hypot(x+1.3,z),np.hypot(x-1.3,z)); ok&=~(tw|(arch&wheel)); ok&=~((z<-.155)&(np.abs(x)<1.72)&(y<.5)); ok&=z>-.27
            if k=='front': ok&=~((x<-.70)&(y<.40)); ok&=x>-.95; ok&=~((y<.10)&(z<.40)&(x<1.32)); mir=np.zeros((h,w),np.uint8); cv2.fillPoly(mir,[np.int32([(280,262),(322,240),(384,237),(432,258),(438,300),(436,334),(330,334),(282,322)])],1); s.mir=mir>0; ok&=~s.mir
            ok0=ok.copy(); ok=cv2.GaussianBlur(ok.astype(np.float32),(0,0),8.5)>.5; ok&=(a1>.4)&(edge>1.5); n_,l_,st_,_=cv2.connectedComponentsWithStats(ok.astype(np.uint8)); ok&=np.isin(l_,[i for i in range(1,n_) if st_[i,4]>900]); ok&=~(near&(ra<ARCH))
            if k=='rear': fin=np.zeros((h,w),np.uint8); cv2.fillPoly(fin,[np.int32([(612,30),(735,30),(735,74),(612,82)])],1); ok&=fin==0
            # paint normals: smooth, so light flows; keep a little of the crease detail
            p1=r(t['paint']); g1=r(t['glass']); hn=cv2.dilate(r(t['chrome']),np.ones((15,15))); wm=(p1*a1*(1-np.clip(hn*2,0,.97)))[...,None]+1e-3; mix=np.clip((edge-4)/26,0,1)[...,None]*.27+.55; nb=cv2.GaussianBlur(n*wm,(0,0),15)/cv2.GaussianBlur(wm,(0,0),15)[...,None]; nc=cv2.GaussianBlur(n*wm,(0,0),4)/cv2.GaussianBlur(wm,(0,0),4)[...,None]; ns=nb*mix+nc*(1-mix)
            gm=(g1*a1)[...,None]+1e-3; gb=cv2.GaussianBlur(n*gm,(0,0),42)/cv2.GaussianBlur(gm,(0,0),42)[...,None]; n=n*(1-p1-g1)[...,None]+ns*p1[...,None]+gb*g1[...,None]; n/=np.linalg.norm(n,axis=2,keepdims=True)+1e-9; n=s.side(k,P,n,p1*(1-np.clip(hn*2,0,1))*ok,g1*ok,p1,g1)
            nu=cv2.GaussianBlur(n0,(0,0),11); nu/=np.linalg.norm(nu,axis=2,keepdims=True)+1e-9; n=np.dstack([n,nu])
            wt=np.clip(face,.02,1)**4*np.clip(edge/30,.02,1)**2; 
            if k=='front': wt=wt*np.where((y<.12)&(x<1.50)&(z<.52),.10,1)*np.where(x<-.2,.3,1)
            else: wt=wt*np.where(x>1.72,.05,1)
            wt=cv2.GaussianBlur(wt.astype(np.float32),(0,0),3); q8=lambda z:np.clip(z.astype(np.float32)*255+.5,0,255).astype(np.uint8); em=t['em'].astype(np.float32)/4; br=(t['brake'].astype(np.float32)/4 if 'brake' in t.files else np.zeros_like(em)); A=cv2.GaussianBlur(cv2.erode(A,np.ones((3,3))),(0,0),1)
            det=t['det'].astype(np.float32)
            if k=='front': det=np.maximum(det,cv2.resize(((y<.12)&(x<1.75)).astype(np.float32),(det.shape[1],det.shape[0])))
            else:
                q=np.zeros(det.shape,np.uint8); cv2.fillPoly(q,[np.int32([(1455,286),(1570,270),(1600,330),(1500,350),(1455,330)])*2,np.int32([(600,30),(800,30),(800,90),(600,90)])*2],1); det=np.maximum(det,q.astype(np.float32))
            cc=t['col'].astype(np.float32); dk=np.clip(t['arch'].astype(np.float32),0,1)[...,None]; cc=cc*(1-dk)+cc.mean(2,keepdims=True)*.35*dk; T=np.dstack([q8(cc),q8(t['paint']),q8(det),q8(t['glass']),q8(t['chrome']),q8(t['head']),q8(em),q8(br),q8(A)])
            s.ark=getattr(s,'ark',{}); s.ark[k]=r(t['arch']).astype(np.float32)
            s.b[k]=dict(P=P.astype(np.float32).copy(),n=n.astype(np.float32).copy(),ok=ok.astype(np.uint8),okf=(ok&~((y>.16)&(x<-.55)&(z>.45))&(x>-1.98)).astype(np.uint8),wt=wt,T=np.ascontiguousarray(T))
            if k=='rear': s.wheel(P,t)
            else: s.mirror(s.b[k]['T'])
        s.arches(); s.back(); s.roof(None); s.flip(); 
        for k in('mir','skin'): m=s.b[k]; P,n=m['P'].copy(),m['n'].copy(); P[...,1]=2*YC-P[...,1]; n[...,1]*=-1; n[...,4]*=-1; s.b[k+'2']=dict(m,P=P,n=n)
        s.lean(.205)
    def lean(s,k):
        """Side glass and pillars lean in towards the roof, which a single photo's depth flattens."""
        for n,b in s.b.items():
            P=b['P']; q=np.clip((P[...,2]-.66)/.40,0,1.15); q=np.where(q<.2,q*q/.4,q-.1); d=k*q; o=P.copy(); o[...,1]=YC+(P[...,1]-YC)*(1-d); b['P']=np.ascontiguousarray(o)
            m=b['n']; w=np.clip(np.abs(m[...,1:2])*1.2-.2,0,1)*((P[...,2:3]>.68)&(P[...,2:3]<1.09)); m=m.copy(); m[...,2:3]+=.30*w; b['n']=np.ascontiguousarray(m)
    def arch(s,P,pm,cx,k):
        """Pulls the painted edge of the wheel arch onto a true circle round the tyre."""
        x,y,z=P[...,0]-cx,P[...,1],P[...,2]; R=np.hypot(x,z); th=np.degrees(np.arctan2(z,x)); sel=pm&(y<.3)&(R<.62)&(z>-.24)&(R>.28); b=np.arange(-60,241,3); th2=np.where(th<-90,th+360,th); lip=np.full(len(b),np.nan)
        for i,q in enumerate(b):
            m=sel&(np.abs(th2-q)<2.5)
            if m.sum()>25: lip[i]=np.percentile(R[m],3)
        g=~np.isnan(lip); lip=np.interp(b,b[g],lip[g]); lip=np.clip(cv2.GaussianBlur(lip[None].astype(np.float32),(0,0),3)[0],.33,.50); L=np.interp(th2,b,lip).astype(np.float32); d=(L-(ARCH-.004))*np.clip(1-(R-L)/.26,0,1)*((y<.32)&(z<.62)&(R>L-.03)); f=np.where(R>1e-3,(R-d)/np.maximum(R,1e-3),1); P[...,0]=cx+x*f; P[...,2]=z*f
        print(k,'arch',cx,'lip was',lip.min().round(2),'to',lip.max().round(2))
    def side(s,k,P,n,wp,wg,p1,g1):
        xs,zs=np.arange(-2.15,1.75,.005,dtype=np.float32),np.arange(-.26,1.12,.005,dtype=np.float32)
        if k=='front' : 
            if not hasattr(s,'sd'): return n
        X=((P[...,0]-xs[0])/.005).astype(np.float32); Z=((P[...,2]-zs[0])/.005).astype(np.float32)
        if k=='rear':
            sel=(P[...,1]<.20)&(n[...,1]<-.35); acc=[]
            for w in(wp,wg):
                m=sel&(w>.5); H=np.zeros((len(zs),len(xs),4),np.float32); i=np.clip(Z[m].astype(int),0,len(zs)-1); j=np.clip(X[m].astype(int),0,len(xs)-1); v=np.concatenate([n[m],np.ones((m.sum(),1),np.float32)],1)
                for c in range(4): np.add.at(H[...,c],(i,j),v[:,c])
                H[...,:3]/=np.maximum(H[...,3:],1e-3); W=(H[...,3:]>0).astype(np.float32); sx,sz=(46,3.4) if w is wp else (70,16); A=cv2.GaussianBlur(H[...,:3]*W,(0,0),sigmaX=sx,sigmaY=sz); B=cv2.GaussianBlur(W[...,0],(0,0),sigmaX=sx,sigmaY=sz)[...,None]; acc.append((A/np.maximum(B,1e-4),B[...,0]))
            s.sd=acc
            m=sel&(wp>.5); H=np.zeros((len(zs),len(xs),2),np.float32); i=np.clip(Z[m].astype(int),0,len(zs)-1); j=np.clip(X[m].astype(int),0,len(xs)-1); np.add.at(H[...,0],(i,j),P[...,1][m]); np.add.at(H[...,1],(i,j),1); H[...,0]/=np.maximum(H[...,1],1); W=(H[...,1]>0).astype(np.float32); A=cv2.GaussianBlur(H[...,0]*W,(0,0),sigmaX=20,sigmaY=6); B=cv2.GaussianBlur(W,(0,0),sigmaX=20,sigmaY=6); far=cv2.GaussianBlur(H[...,0]*W,(0,0),60)/np.maximum(cv2.GaussianBlur(W,(0,0),60),1e-6); s.skin(xs,zs,np.where(B>.02,A/np.maximum(B,1e-6),far),acc[0][0])
        for (f,B),mk,keep in((s.sd[0],p1,.16),(s.sd[1],g1,.0)):
            q=cv2.remap(f,X,Z,cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE); q/=np.linalg.norm(q,axis=2,keepdims=True)+1e-6; w=mk*np.clip((-n[...,1]-.45)/.35,0,1)*np.clip((.22-P[...,1])/.10,0,1)*np.clip((1.62-P[...,0])/.35,0,1)*np.clip((P[...,0]+2.0)/.25,0,1); w=cv2.GaussianBlur(w.astype(np.float32),(0,0),5)[...,None]*(1-keep); n=n*(1-w)+q*w
        return n/(np.linalg.norm(n,axis=2,keepdims=True)+1e-9)
    def skin(s,xs,zs,Yy,nn):
        """Panel metal right up to the round arch edge, under the photo's own surface."""
        X,Z=np.meshgrid(xs,zs); ra=np.minimum(np.hypot(X-1.3,Z),np.hypot(X+1.3,Z)); ok=(ra>ARCH)&(ra<.60)&(Z>np.where(np.abs(X)<1.3,-.085,-.10))&(Z<.50)&(X<1.72)&(X>-1.75); lip=np.clip((ARCH+.030-ra)/.030,0,1); P=np.dstack([X,Yy+.004-.012*lip,Z]).astype(np.float32); n=nn/(np.linalg.norm(nn,axis=2,keepdims=True)+1e-6); h,w=X.shape
        t=np.zeros((h*2,w*2,15),np.uint8); t[...,3]=255; t[...,4]=255; t[...,14]=255; t[...,:3]=(6,5,28); s.b['skin']=dict(P=P,n=np.dstack([n,n]).astype(np.float32),ok=ok.astype(np.uint8),okf=ok.astype(np.uint8),wt=np.full((h,w),1e-4,np.float32),T=t,step=2)
    def arches(s):
        """Outside the round arch edge there is only painted metal, so shadowy leftovers from the photo give way to the panel under them."""
        for k in('front','rear'):
            b=s.b[k]; P=b['P']; d=cv2.GaussianBlur(cv2.dilate(s.ark[k],np.ones((9,9))),(0,0),1.5); ra=np.minimum(np.hypot(P[...,0]-1.3,P[...,2]),np.hypot(P[...,0]+1.3,P[...,2])); b['wt']=b['wt']*np.where((d>.25)&(ra>ARCH-.01)&(ra<.60)&(P[...,1]<.42)&(P[...,2]<.50),1e-5,1).astype(np.float32)
        f=s.b['front']; P=f['P']; f['ok'][(P[...,1]>YC+.36)&(P[...,2]<.10)&(P[...,0]>1.6)]=0; f['wt']=f['wt']*(1-.9995*np.clip((P[...,1]-YC-.46)/.05,0,1)*(P[...,2]<.47)*(P[...,0]>1.5)).astype(np.float32); f['okf']=f['ok']
    def back(s):
        """Number plate and badge straightened from the photo onto flat plates, and one clean sheet of rear glass."""
        T=s.b['rear']['T']; quads=dict(plate=((203.7,617.5),(368.8,677.9),(332.9,815.8),(168.3,733.3),(-2.038,.755,.513),.50,.12),badge=((205,481),(246,485),(237,570),(203,561),(-2.040,.762,.672),.118,.092))
        for n,(a,b_,c_,d_,(x0,y0,z0),w,h) in quads.items():
            W,H=int(w*1400)//2*2,int(h*1400)//2*2; M=cv2.getPerspectiveTransform(np.float32([(0,0),(W,0),(W,H),(0,H)]),np.float32([a,b_,c_,d_])); t=np.dstack([cv2.warpPerspective(T[...,i:i+3],M,(W,H),flags=cv2.INTER_CUBIC|cv2.WARP_INVERSE_MAP) for i in range(0,15,3)])
            if n=='plate':
                q=cv2.perspectiveTransform(np.float32([[(329.5,661),(385,665),(380,775),(358,724)]]),np.linalg.inv(M))[0]; m=cv2.GaussianBlur(cv2.fillConvexPoly(np.zeros((H,W),np.float32),np.int32(q),1),(0,0),1.2)[...,None]; bg=np.percentile(t[...,:3].reshape(-1,3),70,axis=0); t[...,:3]=(t[...,:3]*(1-m)+bg*m).astype(np.uint8); t[...,3:14]=0; t[...,4]=255
            else: t[...,3:14]=0; t[...,4]=255; t[...,6]=np.clip(t[...,:3].max(2).astype(float)*1.4,0,255)
            e=np.zeros((H,W),np.float32); rr=6 if n=='plate' else 30; cv2.rectangle(e,(rr,1),(W-1-rr,H-2),1,-1); cv2.rectangle(e,(1,rr),(W-2,H-1-rr),1,-1); [cv2.circle(e,(x,y),rr-1,1,-1) for x in(rr,W-1-rr) for y in(rr,H-1-rr)]; t[...,14]=(cv2.GaussianBlur(e,(0,0),.8)*255).astype(np.uint8)
            V,U=np.mgrid[0:H//2,0:W//2].astype(np.float32); P=np.dstack([np.full(U.shape,x0,np.float32),y0+w/2-(2*U+.5)/W*w,z0+h/2-(2*V+.5)/H*h]); nn=np.zeros(P.shape,np.float32); nn[...,0]=-1; nn[...,2]=.08
            s.b[n]=dict(P=np.ascontiguousarray(P,np.float32),n=np.ascontiguousarray(np.dstack([nn,nn])),ok=np.ones(U.shape,np.uint8),okf=np.zeros(U.shape,np.uint8),wt=np.full(U.shape,60,np.float32),T=np.ascontiguousarray(t))
            m=cv2.dilate(cv2.fillConvexPoly(np.zeros(T.shape[:2],np.uint8),np.int32([a,b_,c_,d_]),1),np.ones((9,9)))>0; T[m,3]=255; T[m,4]=255 if n=='badge' else 170; T[m,5:14]=0; T[m,:3]=(6,5,28)
        v=np.linspace(0,1,60,dtype=np.float32); u=np.linspace(-1,1,80,dtype=np.float32); U,V=np.meshgrid(u,v); X=-1.24-.455*V+.03*U**2; P=np.dstack([X,YC-U*(.50+.06*V),1.018-.222*V-.012*U**2]); n=np.dstack([np.full(U.shape,-.43),-.10*U,np.full(U.shape,.89)]).astype(np.float32); t=np.zeros((120,160,15),np.uint8); t[...,5]=255; t[...,4]=255; t[...,14]=255; t[...,:3]=10
        s.b['screen']=dict(P=P.astype(np.float32),n=np.ascontiguousarray(np.dstack([n,n])),ok=np.ones(U.shape,np.uint8),okf=np.zeros(U.shape,np.uint8),wt=np.full(U.shape,1e-4,np.float32),T=t)
    def roof(s,T):
        """The middle of the roof, which neither photo saw."""
        x=np.linspace(-1.28,.10,140,dtype=np.float32); v=np.linspace(0,1,120,dtype=np.float32); zr=np.interp(x,[-1.3,-1.2,-1,-.8,-.6,-.4,-.2,0,.2],[.985,1.02,1.076,1.10,1.108,1.105,1.09,1.066,1.03]); zr=cv2.GaussianBlur(zr[None].astype(np.float32),(0,0),6)[0]; X,Vv=np.meshgrid(x,v); y0=.07; Y=y0+Vv*2*(YC-y0); Z=zr[None]+.030*(1-np.abs((Y-YC)/(YC-y0))**2.4)-.014; P=np.dstack([X,Y,Z]).astype(np.float32); n=np.cross(np.dstack(np.gradient(P,axis=1)[...,i] for i in range(3)) if False else np.gradient(P,axis=1),np.gradient(P,axis=0)); n/=np.linalg.norm(n,axis=2,keepdims=True); n=np.where(n[...,2:]<0,-n,n)
        t=np.zeros((240,280,15),np.uint8); t[...,3]=255; t[...,4]=255; t[...,14]=255; t[...,:3]=(10,8,40); s.b['roof']=dict(P=P,n=np.dstack([n,n]).astype(np.float32),ok=np.ones(X.shape,np.uint8),okf=np.ones(X.shape,np.uint8),wt=np.full(X.shape,1e-4,np.float32),T=t,step=1)
    def flip(s):
        """The far side: the near side mirrored, used only beyond the middle of the car."""
        for k in('front','rear'):
            b=s.b[k]; P=b['P'].copy(); P[...,1]=2*YC-P[...,1]; n=b['n'].copy(); n[...,1]*=-1; n[...,4]*=-1; far=(P[...,1]>YC+(.10 if k=='front' else -.04)); T=b['T']
            if k=='rear':
                T=T.copy(); q=np.zeros(T.shape[:2],np.uint8); cv2.fillPoly(q,[np.int32(p)*2 for p in([(90,230),(134,240),(132,290),(92,282)],[(194,262),(272,262),(270,294),(194,294)],[(180,410),(248,420),(246,446),(180,438)])],1); T[q>0,3]=255; T[q>0,6]=0; T[q>0,4]=255; q[:]=0; cv2.fillPoly(q,[np.int32([(74,296),(192,332),(182,420),(74,378)])*2],1); T[q>0,3]=255; T[q>0,4]=255; T[q>0,5]=0; T[q>0,6]=0
            s.b[k+'2']=dict(P=np.ascontiguousarray(P),n=np.ascontiguousarray(n),ok=(b['ok']&far).astype(np.uint8),okf=(b['okf']&far).astype(np.uint8),wt=b['wt']*.004,T=T)
    def mirror(s,T):
        """The mirror shell: its own small rounded shape, wearing the paint from the front photo."""
        h,w=1030,1540; Y,X=np.mgrid[0:h,0:w].astype(np.float32); a,b=(X-357)/72,(Y-286)/45; rr=np.abs(a)**2.6+np.abs(b)**2.4; d=np.clip(1-rr,0,1)**.55; P=np.dstack([.745+.105*d-.03*a,-.165+a*.115,.715-b*.070+.012*a]); n=np.dstack([.62*d+.12,a*np.abs(a)*.9-.12,-b*np.abs(b)*.95+.12]); n/=np.linalg.norm(n,axis=2,keepdims=True)
        ok=(rr<.97)&(np.abs(X-357)<76); T2=T.copy(); m=slice(230*2,340*2),slice(270*2,440*2); c=T2[m]; low=np.clip((np.mgrid[230*2:340*2,270*2:440*2][0]/2-312)/6,0,1)[...,None]; c[...,3]=(255*(1-low[...,0])); c[...,4]=255; c[...,5:8]=0; c[...,8:14]=0; c[...,14]=255; c[...,:3]=c[...,:3]*(1-low)+12*low; T2[m]=c
        n=np.dstack([n,n]); s.b['mir']=dict(P=P.astype(np.float32),n=n.astype(np.float32),ok=ok.astype(np.uint8),wt=np.ones((h,w),np.float32),T=np.ascontiguousarray(T2))
    def wheel(s,P,t):
        """Unwraps the alloy from the photo to a flat disc, so it can really turn."""
        n=360; s.wr=.325; a=np.linspace(-s.wr,s.wr,n); X,Zz=np.meshgrid(a,-a); m=np.dstack([778+X/.2*98+Zz/.2*5,705-Zz/.2*120.5-X/.2*2]).astype(np.float32)
        f=t['full'].astype(np.float32); src=cv2.remap(cv2.GaussianBlur(f,(0,0),.8),m[...,0]*2,m[...,1]*2,cv2.INTER_LINEAR); r=np.hypot(X,Zz); th=np.arctan2(Zz,X)
        # rubber is the same all the way round
        R=np.linspace(0,s.wr,200); prof=np.array([np.percentile(src[(np.abs(r-q)<.004)&(Zz<-.05)],40) if q>.19 else 0 for q in R]); tyre=np.interp(r,R,prof); k=np.clip((r-.196)/.008,0,1); lum=src*(1-k)+np.clip(tyre,.05,.16)*k
        lum=np.clip((lum-.06)*1.5,0,1)**.95; ring=np.exp(-((r-.198)/.004)**2)*.20; lum=np.clip(lum*(1-k*.45)+ring,0,1); s.wt0=lum.astype(np.float32); s.wrr=r
        s.wy=(.035*np.clip(1-(r/.17)**2,0,1)*0+.022*np.clip((r-.03)/.15,0,1)*(r<.196)).astype(np.float32)
    def dump(s): cv2.imwrite('wheel.png',(np.clip(s.wt0,0,1)*255).astype(np.uint8))
    def wheelmesh(s,cx,cy,ang,steer,blur,far=0):
        n=s.wt0.shape[0]; M=cv2.getRotationMatrix2D((n/2-.5,n/2-.5),np.degrees(ang),1)
        if blur>0: t=sum(cv2.warpAffine(s.wt0,cv2.getRotationMatrix2D((n/2-.5,n/2-.5),np.degrees(ang+blur*(i/8-.5)),1),(n,n)) for i in range(9))/9; yo=np.zeros_like(s.wy)
        else: t=cv2.warpAffine(s.wt0,M,(n,n)); yo=cv2.warpAffine(s.wy,M,(n,n))
        a=np.linspace(-s.wr,s.wr,n,dtype=np.float32); X,Z=np.meshgrid(a,-a); c,q=np.cos(steer),np.sin(steer); lx,ly=X,(-yo if far else yo); return np.dstack([cx+c*lx-q*ly,cy+q*lx+c*ly,Z]).astype(np.float32),(s.wrr<.303).astype(np.uint8),t
    def tread(s,cx,cy,steer,wd=.19):
        a=np.linspace(0,2*np.pi,181,dtype=np.float32); y=np.linspace(0,wd,9,dtype=np.float32); A,Y=np.meshgrid(a,y); r=.303-.012*np.clip(np.abs(Y/wd-.5)*2-.75,0,1)*4*.25; X,Z=r*np.cos(A),r*np.sin(A); c,q=np.cos(steer),np.sin(steer); return np.dstack([cx+c*X-q*Y,cy+q*X+c*Y,Z]).astype(np.float32),np.ones(A.shape,np.uint8)
    def body(s,cam,W,H,L,mirror):
        R,C,f,cx,cy=cam; o={}; fr=abs(np.degrees(np.arctan2(C[1]-YC,C[0])))<78
        rear=abs(np.degrees(np.arctan2(C[1]-YC,C[0])))>95
        for k,b in s.b.items():
            if rear and k[:3]=='mir': o[k]=(np.full((H,W),3.4e38,np.float32),np.zeros((H,W,3),np.float32),np.zeros((H,W),np.float32),np.zeros((H,W),np.float32)); continue
            st=b.get('step',2); z,uv=raster(b['P'],b['okf'] if (fr and k[:4] in('rear','plat','badg','scre')) else b['ok'],cam,W,H,st,mirror,GZ); rgb=np.zeros((H,W,3),np.float32); w=np.zeros((H,W),np.float32); hh=np.zeros((H,W),np.float32); Cv=np.array([C[0],C[1],2*GZ-C[2] if mirror else C[2]],np.float32); T=b['T']; h1,w1=b['P'].shape[:2]
            sl.shade(W,H,_f(z),_f(uv),_f(Cv),T.ctypes.data_as(up),T.shape[1],T.shape[0],T.shape[2],ctypes.c_float(2),_f(b['n']),_f(b['P']),_f(b['wt']),w1,h1,_f(L),_f(rgb),_f(w),_f(hh)); o[k]=(np.where(w>1e-9,z,3.4e38).astype(np.float32),rgb,w,hh)
        ks=[k for k in o if k[:3]!='mir']; near=np.minimum.reduce([o[k][0] for k in ks]); q=0; col=0; hh=0
        for k in ks: z,c,w,h_=o[k]; a=w*np.exp(-np.clip(z-near-.12,0,9)*25)*(z<1e9); q=q+a; col=col+c*a[...,None]; hh=hh+h_*a
        ok=(near<1e9)&(q>1e-12); q=np.maximum(q,1e-12); col=col/q[...,None]; hh=hh/q; near=np.where(ok,near,3.4e38); 
        for k in('mir','mir2'): zm,cm,wm,hm=o[k]; g=(zm<near)&(wm>.4); near=np.where(g,zm,near); col=np.where(g[...,None],cm,col); hh=np.where(g,hm,hh); ok=ok|g
        return near,col,hh,ok
    def draw(s,az,el,dist,tgt,foc,W,H,cxy=(.5,.5),L=None,spin=0,blur=0,steer=0,floor=1,ss=2,refl=1,road=None,roadk=0):
        L=np.array(L,np.float32); a=(az+180)%360-180; e=min(1,max(0,(min(a,180-a) if a>0 else -min(-a,180+a))/36+.5)); L[9]=e*e*(3-2*e); W2,H2=W*ss,H*ss; C=orbit(az,el,dist,tgt).astype(np.float32); R=look(C,tgt); cam=(R,C,foc*ss,cxy[0]*W2,cxy[1]*H2)
        def full(cam,W,H,mir):
            z,col,hh,ok=s.body(cam,W,H,L,mir); z=np.where(ok,z,3e38).astype(np.float32); top=.62*float(L[2])+.12
            left=cam[1][1]>YC
            for cx,cy,st,far in((1.3,0.,steer,0),(-1.3,0.,0,0),(1.3,1.50,steer,1),(-1.3,1.50,0,1)):
                vis=far==left
                if vis: # the dark inner lining of the arch
                    n=41; u=np.linspace(-ARCH-.03,ARCH+.03,n,dtype=np.float32); X,Z=np.meshgrid(u,-u); y0=1.39 if far else .11; a,uv=raster(np.dstack([X+cx,np.full(X.shape,y0,np.float32),Z]).astype(np.float32),((np.hypot(X,Z)<ARCH+.03)&(Z>-.13)).astype(np.uint8),cam,W,H,1,mir,GZ); q=a<z; z[q]=a[q]; col[q]=.004; hh[q]=-.1
                P,k=s.tread(cx,cy-(.19 if far else 0),st); a,uv=raster(P,k,cam,W,H,1,mir,GZ); q=a<z; z[q]=a[q]; col[q]=.016; hh[q]=-.1
                if vis:
                    P,k,t=s.wheelmesh(cx,cy+(.004 if far else -.004),spin,st,blur,far); a,uv=raster(P,k,cam,W,H,2,mir,GZ); q=a<z; c=cv2.remap(t,uv,None,cv2.INTER_LINEAR); z[q]=a[q]; hh[q]=-.1; col[q]=(c[q]*(.35+.9*top))[:,None]*np.float32([1.03,1,.97])
            return z,col,hh
        z,col,hh=full(cam,W2,H2,False); ok=z<1e38; out=np.zeros((H2,W2,3),np.float32)
        if floor>0:
            # studio floor: soft pool of light, contact shadow, and the car's own reflection
            ys,xs=np.mgrid[0:H:1,0:W:1].astype(np.float32); d=np.dstack([(xs-cxy[0]*W)/foc,(ys-cxy[1]*H)/foc,np.ones_like(xs)])@R; t=np.where(d[...,2]<-1e-3,(GZ-C[2])/np.minimum(d[...,2],-1e-3),0); X,Y=C[0]+d[...,0]*t,C[1]+d[...,1]*t; on=(t>0)
            dx=np.maximum(np.abs(X)-1.75,0); dy=np.maximum(np.abs(Y-.76)-.62,0); ds=np.hypot(dx,dy); sh=1-.93*np.exp(-(ds/.30)**1.3); pool=np.exp(-((X/3.6)**2+((Y+.1)/2.5)**2)); fl=(.012*np.exp(-((X/5.)**2+((Y-.5)/4.5)**2))+.085*pool*float(L[2]))*sh*on
            fl3=fl[...,None]*np.float32([1.05,1,.97])
            if roadk>0:
                # lane marks slide past, softened the way a camera would see them
                foot=np.clip(t,1,60)/foc*1.3; e=.10+foot*2; u=np.mod(X+road,6.); dash=np.clip((u-1.6)/.45,0,1)*np.clip((4.2-u)/.45,0,1); lane=lambda y0:np.exp(-(np.abs(Y-y0)/(.055+foot))**4)*np.minimum(1,.055/(.055+foot)*2.2); near=np.exp(-(X/7.5)**2)*sh*on*np.clip((xs*1280/W-300)/110,0,1)*np.clip((945-xs*1280/W)/80,0,1); fl3=fl3+(lane(-1.12)*dash*.44*near*roadk)[...,None]
            if refl>0:
                zc,rc,rh=full((R,C,foc,cxy[0]*W,cxy[1]*H),W,H,True); m=(zc<1e38).astype(np.float32); a=(m*np.exp(-np.clip(rh-GZ,0,3)/.42))[...,None]; rr=rc*a; rr=cv2.GaussianBlur(rr,(0,0),1.6*W/1280+.3); r2=cv2.GaussianBlur(rr,(0,0),7*W/1280); hb=np.clip((rh-GZ)/.8,0,1)[...,None]; hb=cv2.GaussianBlur(hb.astype(np.float32),(0,0),6)[...,None]; fl3=fl3+(rr*(1-hb)+r2*hb)*.30*refl*on[...,None]
            out=cv2.resize(fl3*floor,(W2,H2),interpolation=cv2.INTER_LINEAR)
        out=np.where(ok[...,None],col,out).astype(np.float32); out=cv2.resize(out,(W,H),interpolation=cv2.INTER_AREA)
        hot=np.clip(out-.78,0,3); b=cv2.GaussianBlur(cv2.resize(hot,(W//4,H//4),interpolation=cv2.INTER_AREA),(0,0),3.2*W/1280)*.55+cv2.GaussianBlur(cv2.resize(hot,(W//4,H//4),interpolation=cv2.INTER_AREA),(0,0),13*W/1280)*.55; out=out+cv2.resize(b,(W,H),interpolation=cv2.INTER_LINEAR)
        return np.where(out<.7,out,.7+.3*np.tanh((out-.7)/.3))
BASE=[0,0,1.,1.,.9,0,1.,-1.6,9,0]
def light(**k):
    L=list(BASE); n=dict(sweep=0,sw=1,key=2,wall=3,lamp=4,brake=5,paint=6,wallaz=7,sweep2=8)
    for a,b in k.items(): L[n[a]]=b
    return L
if __name__=='__main__':
    import time; c=Car(); c.dump(); out=[]; tg=(0,.55,.36)
    if len(sys.argv)>1:
        az,fx,cx,cy=map(float,sys.argv[1:5]); im=c.draw(az,8,7.6,tg,1500*1.18*fx,1280,720,(cx,cy),light(),spin=.3); cv2.imwrite('zz.png',(im*255).astype(np.uint8)); sys.exit()
    for az in(-32,-60,-90,-142):
        im=c.draw(az,8,7.6,tg,1500*1.18,1280,720,(.5,.55),light(),steer=.0,spin=.3); out.append((im*255).astype(np.uint8))
    cv2.imwrite('sc.png',cv2.vconcat([cv2.hconcat(out[:2]),cv2.hconcat(out[2:])]))
