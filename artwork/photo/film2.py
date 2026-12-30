"""Start-up film with Rehan's own car: 1280x720, 24 fps, 5.5 s. The last frame is exactly what City Home draws."""
import cv2,numpy as np,sys,os,subprocess
from export import *
from PIL import Image,ImageDraw,ImageFont
W_,H_,FPS,N,K=1280,720,24,132,3; O='/home/claude/car/o/'
RED=np.float32([0x30,0x2c,0xff])/255
def sf(a,b,x): t=min(1,max(0,(x-a)/(b-a))); return t*t*(3-2*t)
def u8(a): return np.clip(a*255+.5,0,255).astype(np.uint8)
d,o=front(); L={k:u8(fade(place(d[k],o,FS,FX,FY,FB,K),K)) for k in('key','lamps','bright')}
rm=fade(place(d['rim'],o,FS,FX,FY,FB,K),K); L['rim']=u8(rm*RED); del d,rm
im=Image.new('L',(W_,H_),0); q=ImageDraw.Draw(im); f=ImageFont.truetype('/home/claude/city/assets/light.ttf',92); ws=[q.textlength(c,font=f) for c in 'CITY']; x=(W_-sum(ws)-174)/2
for c,w in zip('CITY',ws): q.text((x,26),c,font=f,fill=242); x+=w+58
word=cv2.cvtColor(np.array(im),cv2.COLOR_GRAY2BGR); R8=(0x2e,0x23,0xe5)
gl=np.zeros((H_,W_,3),np.uint8); cv2.line(gl,(400,360),(880,360),R8,2,cv2.LINE_AA); gl=cv2.add(gl,cv2.resize(cv2.convertScaleAbs(cv2.GaussianBlur(cv2.resize(gl,(W_//4,H_//4),interpolation=cv2.INTER_AREA),(0,0),7),alpha=6),(W_,H_)))
gx=(np.arange(W_)-640)/240.; rng=np.random.default_rng(1); grain=[rng.integers(0,3,(H_,W_,1),np.uint8).repeat(3,2) for _ in range(4)]
dim=lambda a,k:a if k>=.999 else cv2.convertScaleAbs(a,alpha=k)
yy,xx=np.mgrid[0:H_,0:W_].astype(np.float32)
def view(i):
    """One move: from the headlamp out to the car's place on the home screen. Returns scale and offset in screen pixels."""
    t=min(1,max(0,(i-48)/60)); t=t*t*t*(t*(6*t-15)+10); w=400*(1280/400)**t; k=(w-400)/880
    cx=(1-k)*505+k*400; cy=(1-k)*292+k*232; s=1280/w; return s,640-cx*s,360-cy*s
def warp(a,v,z=1): s,x,y=v; h=1/K; b=a; q=s*h; return cv2.warpAffine(b,np.float32([[q,0,x],[0,q,y]]),(W_,H_),flags=cv2.INTER_AREA if q<.7 else cv2.INTER_LINEAR)
PY={k:cv2.resize(v,(1200,675),interpolation=cv2.INTER_AREA) for k,v in L.items()}
def layer(n,v):
    if v[0]<1.45: s,x,y=v; q=s/1.5; return cv2.warpAffine(PY[n],np.float32([[q,0,x],[0,q,y]]),(W_,H_),flags=cv2.INTER_LINEAR)
    return warp(L[n],v)
def frame(i):
    f=np.zeros((H_,W_,3),np.uint8)
    if i<20:
        w=sf(2,13,i)*1.05+.001; a=(np.clip(1-np.abs(gx)/w,0,1)**.8*255*sf(1,6,i)*(1-sf(11,19,i))).astype(np.uint8); f=cv2.multiply(gl,cv2.merge([np.tile(a,(H_,1))]*3),scale=1/255)
    if 11<=i<48: f=cv2.add(f,dim(cv2.resize(cv2.imread(O+'e_%03d.png'%min(29,i-11)),(W_,H_),interpolation=cv2.INTER_CUBIC),sf(11,15,i)*(1-sf(39,47,i))))
    if i>=46:
        v=view(i); on={46:.5,47:1,48:.25,49:.2,50:.9}.get(i,1); f=cv2.add(f,dim(layer('lamps',v),on))
        k=sf(62,96,i)
        if k>0: f=cv2.add(f,dim(layer('key',v),k))
        p=(i-54)/34.
        if 0<p<1:                                       # a strip of light runs over the paint, nose to tail
            s,x,y=v; X=(xx-x)/s/800; Y=(yy-y)/s/450; b=np.exp(-((X+.35*Y-(1.22-p*1.15))/.12)**2)*(sf(0,.15,p)*(1-sf(.85,1,p))*255); f=cv2.add(f,cv2.multiply(layer('bright',v),cv2.merge([b.astype(np.uint8)]*3),scale=1/255))
        g={83:.45,84:.6,85:.08,86:.05,87:.5}.get(i,sf(86,93,i) if i>87 else 0)
        if g>0: f=cv2.add(f,dim(layer('rim',v),g))
    t=sf(98,109,i)*(1-sf(121,130,i))
    if t>0: f=cv2.add(f,dim(word,t)); w=int(150*sf(99,114,i)); cv2.line(f,(640-w,150),(640+w,150),tuple(int(c*t) for c in R8),2,cv2.LINE_AA)
    return f
if __name__=='__main__':
    if len(sys.argv)>1:
        s=[cv2.resize(frame(int(i)),(640,360),interpolation=cv2.INTER_AREA) for i in sys.argv[1:]]
        while len(s)%3: s.append(np.zeros_like(s[0]))
        cv2.imwrite('film.jpg',cv2.vconcat([cv2.hconcat(s[a:a+3]) for a in range(0,len(s),3)]),[1,90])
        a=frame(131); c='/home/claude/city/car/'; h=np.zeros((H_,W_,3),np.float32); r=lambda n:cv2.imread(c+n+'.jpg').astype(np.float32); h[128:578,240:1040]=r('f_key')+r('f_rim')*RED+r('f_lamps'); print('last frame vs home, mean difference',np.abs(np.clip(h,0,255)-a).mean().round(2)); sys.exit()
    B='/home/claude/photo/boot/'; os.makedirs(B+'part0',exist_ok=True); os.makedirs(B+'part1',exist_ok=True)
    p=subprocess.Popen(f'ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgb24 -s {W_}x{H_} -r {FPS} -i - -an -c:v libx264 -profile:v main -level 3.1 -preset slow -crf 20 -x264-params aq-mode=3:keyint=24 -pix_fmt yuv420p -movflags +faststart intro.mp4'.split(),stdin=subprocess.PIPE)
    for i in range(N):
        a=frame(i); a=cv2.add(a,grain[i%4]) if 6<i<N-3 else a; p.stdin.write(cv2.cvtColor(a,cv2.COLOR_BGR2RGB).tobytes()); cv2.imwrite(B+'part0/%04d.jpg'%i,a,[1,88])
    cv2.imwrite(B+'part1/0000.jpg',a,[1,88]); p.stdin.close(); p.wait()
