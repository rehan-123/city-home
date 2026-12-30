"""Every moving shot of the car. Poses are shared, so each clip starts exactly where another one ends."""
from scene import *
import subprocess,json,os
sys.path.insert(0,'/home/claude/photo')
W,H,FPS=1280,720,30                                # clips are timed in 24ths of a second and drawn at 30, which a 60 Hz screen shows evenly
def sf(a,b,x): t=min(1,max(0,(x-a)/(b-a))); return t*t*(3-2*t)
def sm5(t): t=min(1,max(0,t)); return t*t*t*(t*(6*t-15)+10)
lerp=lambda a,b,t:a+(b-a)*t
# az, el, distance, target, focal, centre x, centre y
FRONT=dict(az=-34.,el=7.5,d=7.6,t=(0,.55,.36),f=1310.,cx=.434,cy=.492); REAR=dict(az=-142.,el=9.,d=7.6,t=(0,.55,.36),f=1262.,cx=.541,cy=.488)
def mix(a,b,k): return {q:(tuple(lerp(x,y,k) for x,y in zip(a[q],b[q])) if q=='t' else lerp(a[q],b[q],k)) for q in a}
fadey=None
def finish(im,vig=1):
    """Lets the floor fall away under the dock."""
    global fadey
    if fadey is None: y=np.arange(H,dtype=np.float32); fadey=(1-np.clip((y-545)/70,0,1)**1.2)[:,None,None]
    return im*(fadey if vig else 1)
def shoot(c,p,L,vig=1,**k): return finish(c.draw(p['az'],p['el'],p['d'],p['t'],p['f'],W,H,(p['cx'],p['cy']),L,**k),vig)
rng=np.random.default_rng(1); G=[rng.integers(0,3,(H,W,1),np.uint8).repeat(3,2) for _ in range(4)]
class Out:
    def __init__(s,n,crf=20): s.p=subprocess.Popen(f'ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgb24 -s {W}x{H} -r {FPS} -i - -an -c:v libx264 -profile:v main -level 3.1 -preset slow -crf {crf} -x264-params aq-mode=3:keyint=24 -pix_fmt yuv420p -movflags +faststart {n}'.split(),stdin=subprocess.PIPE); s.i=0
    def add(s,im,grain=1): a=np.clip(im*255+.5,0,255).astype(np.uint8); a=cv2.add(a,G[s.i%4]) if grain else a; s.p.stdin.write(cv2.cvtColor(a,cv2.COLOR_BGR2RGB).tobytes()); s.i+=1; return a
    def end(s): s.p.stdin.close(); s.p.wait()

# ---- the shots ---------------------------------------------------------------------------------------------------
GO=24./96                                          # metres of road per frame: slower than life on purpose, so nothing flickers at the edge of the eye
def band(i,n,k=1.): u=(i/n)%1; return dict(sweep=4.6-9.2*u,sw=k,sweep2=4.6-9.2*((u+.5)%1))
def park(c,i,n=288):
    """Standing still: a slow drift round the front corner while two studio lights glide over the paint. Ends exactly where it began."""
    u=i/n; w=.5-.5*np.cos(2*np.pi*u); p=dict(FRONT,az=FRONT['az']-11*w,el=FRONT['el']-1.8*w,f=FRONT['f']*(1-.105*w),cx=FRONT['cx']+.004*w); a=(u*2)%1; e=sf(0,.12,a)*(1-sf(.88,1,a)); return shoot(c,p,light(sweep=3.6-7.2*a,sw=.85*e,sweep2=2.6-7.2*a))
def still(c): return shoot(c,FRONT,light(sw=0))
def rest(c,**k): return shoot(c,REAR,light(sw=0,**k))
def roll(i): return -(i*.13)%(2*np.pi/5)
def drive(c,i,n=96,k=1.):
    """On the road: a calm fixed view from behind, wheels turning, street light sliding along the side."""
    return shoot(c,REAR,light(**band(i,96,.6*k)),spin=roll(i),blur=.85*k,road=i*GO,roadk=k)
def swing(k):
    """Round the side between the two views, easing back so the car never reaches the text on either side."""
    p=mix(FRONT,REAR,k); p['f']*=1-.19*max(0,np.sin(np.pi*k))**1.2; return p
def fly(c,i,n=56):
    """From the parked view round to the driving view as the car pulls away."""
    k=sm5(i/n); g=sf(.25,1,i/n); return shoot(c,swing(k),light(**band(i-n,96,.6*g)),spin=roll(i-n),blur=.85*g,road=(i-n)*GO,roadk=g)
def back(c,i,n=56): return shoot(c,swing(1-sm5(i/n)),light(sweep=3.6-7.2*i/n,sw=.6*np.sin(np.pi*i/n)))
def tpose(u): w=np.sin(np.pi*u)**.7; return dict(FRONT,az=FRONT['az']-360*ease(u),el=FRONT['el']+2.*w,t=(0,lerp(.55,.76,min(1,w*1.6)),.36))
_fit=None
def fit(c,m=121):
    """For every moment of the turn, the zoom and position that keep the whole car between the two columns."""
    global _fit
    if _fit is None:
        P=np.concatenate([b['P'][b['ok']>0][::9] for b in c.b.values()]); f,x=[],[]
        for u in np.linspace(0,1,m):
            p=tpose(u); C=orbit(p['az'],p['el'],p['d'],p['t']); R=look(C,p['t']); q=(P-C)@np.asarray(R).T; q=q[:,0]/q[:,2]; lo,hi=np.percentile(q,.02),np.percentile(q,99.98); z=min(FRONT['f']*1.04,584/(hi-lo)); f.append(z); x.append((631-(lo+hi)/2*z)/W)
        g=lambda v,e:cv2.GaussianBlur(np.pad(np.float32(v),(30,30),constant_values=e)[None],(0,0),4)[0][30:-30]; f,x=g(f,FRONT['f']),g(x,FRONT['cx']); w=np.array([sf(0,.10,u)*(1-sf(.90,1,u)) for u in np.linspace(0,1,m)]); _fit=(np.linspace(0,1,m),FRONT['f']*(1-w)+f*w,FRONT['cx']*(1-w)+x*w)
    return _fit
def turn(c,i,n=200):
    """One full walk round the car."""
    u=min(1,i/n); e=sf(0,.14,u)*(1-sf(.86,1,u)); a=(u*4)%1; U,F,X=fit(c); p=dict(tpose(u),f=float(np.interp(u,U,F)),cx=float(np.interp(u,U,X))); return shoot(c,p,light(sweep=3.6-7.2*a,sw=.6*e*sf(0,.12,a)*(1-sf(.88,1,a)),sweep2=2.6-7.2*a))
def ease(u,a=.22):
    """Gentle start and stop, constant speed between."""
    v=1/(1-a); f=lambda x:v*(x/2-a/(2*np.pi)*np.sin(np.pi*x/a)) if x<a else v*(x-a/2); return f(u) if u<=.5 else 1-f(1-u)

_f4=None
def intro(c,i,n=156):
    """Grille, boot lettering and tail lamp from the photos; a line of light along the side; then the lamps wake and the camera swings to the home screen's exact view."""
    global _f4
    if i<60:
        if _f4 is None: d=os.getcwd(); os.chdir('/home/claude/photo'); import film4 as _f4; os.chdir(d)
        f=_f4; f0=lambda *q:f.frame(*q)
        if i<34: return f0(i*41/34).astype(np.float32)/255
        j=(i-34)*29/26; t=j/29.; w=440+36*t; g=lambda n:f.shot(f.B,f.B0,292+12*t,300,w,n); on={11:.6,12:.9,13:.15,14:.1,15:.7}.get(int(j),f.sf(15,19,j) if j>15 else 0); x=f.mul(g('bright'),f.strip(-.25+1.5*f.sf(1,20,j),.15,-.25)); x=f.cv2.add(x,f.dim(g('key'),.62*f.sf(1,12,j)))
        if on>0: x=f.cv2.add(x,f.dim(g('brake'),on*.95))
        return f.dim(f.mul(x,f.vig),f.sf(-1,4,j)*(1-f.sf(25,30,j))).astype(np.float32)/255
    if i<92:                                             # the side, drawn only by a travelling light
        u=(i-60)/31; e=sf(0,.16,u)*(1-sf(.84,1,u)); L=light(key=.16,wall=.10,sweep=-3.3+6.6*u,sw=1.25,sweep2=-4.6+6.6*u,lamp=.25)
        return shoot(c,dict(az=-104+12*u,el=3.2,d=7.6,t=(lerp(-.55,.45,u),.55,.30),f=2250.,cx=.5,cy=.5),L,vig=0)*e
    j=i-92; m=n-1-92; u=j/m; on={0:0,1:0,2:.45,3:1,4:.2,5:.12,6:.8}.get(int(j),1.); k=sm5((u-.12)/.80); lit=sf(.10,.62,u); a=(u-.22)/.66; e=sf(0,.15,a)*(1-sf(.8,1,a)) if 0<a<1 else 0
    p=mix(dict(az=-3.,el=2.2,d=7.6,t=(0,.76,.30),f=2150.,cx=.5,cy=.50),FRONT,k); im=shoot(c,p,light(key=lit,wall=lit,lamp=.9*on,sweep=3.6-7.2*a,sw=.9*e,sweep2=2.6-7.2*a),vig=0,refl=1)
    im=im*(1-(1-(finish(np.ones((H,W,1),np.float32))))*sf(.5,1,u)); t=sf(.42,.56,u)*(1-sf(.80,.95,u))
    if t>0 and _f4 is not None: im=np.minimum(1,im+_f4.word.astype(np.float32)/255*t); q=np.zeros((H,W,3),np.uint8); w=int(150*sf(.42,.62,u)); w and cv2.line(q,(640-w,150),(640+w,150),(0x2e,0x23,0xe5),2,cv2.LINE_AA); im=np.minimum(1,im+q/255.*t)
    return im.astype(np.float32)
SHOTS=[('intro',156),('park',288),('fly',56),('drive',96),('back',56),('turn',200)]
def sheet(name,ids,out,cols=3):
    c=Car(); o=[]
    for i in ids: im=(np.clip(globals()[name](c,i),0,1)*255).astype(np.uint8); o.append(cv2.resize(im,(640,360),interpolation=cv2.INTER_AREA))
    while len(o)%cols: o.append(o[0]*0)
    cv2.imwrite(out,cv2.vconcat([cv2.hconcat(o[i:i+cols]) for i in range(0,len(o),cols)]),[1,90])
