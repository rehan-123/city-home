"""Start-up film: 1280x720, 24 fps, 5.5 s. Ends on the exact frame City Home opens with."""
import cv2,numpy as np,sys,os,subprocess
sys.path.insert(0,'/home/claude/city'); import pack
from PIL import Image,ImageDraw,ImageFont
W,H,FPS,N=1280,720,24,132; O='/home/claude/car/o/'
def sm(a,b,x): t=min(1,max(0,(x-a)/(b-a))); return t*t*(3-2*t)
def rd(n): return cv2.imread(O+n+'.png')
def full(a): return cv2.resize(a,(W,H),interpolation=cv2.INTER_CUBIC) if a.shape[1]!=W else a
def dim(a,k): return a if k>=.999 else cv2.convertScaleAbs(a,alpha=k)
def tint(g,bgr): return cv2.merge([cv2.convertScaleAbs(c,alpha=t/255) for c,t in zip(cv2.split(g),bgr)])
RED=(0x2e,0x23,0xe5)
# the parked car exactly as the home screen draws it
m8=cv2.cvtColor((pack.mask(W,H,True)[...,0]*255).astype(np.uint8),cv2.COLOR_GRAY2BGR)
def msk(a): return cv2.multiply(a,m8,scale=1/255)
key,rim,lamp=rd('f_key'),tint(rd('f_rim'),RED),rd('f_lamps')
# wordmark drawn once
im=Image.new('L',(W,H),0); d=ImageDraw.Draw(im); f=ImageFont.truetype('/home/claude/city/assets/light.ttf',92)
ws=[d.textlength(c,font=f) for c in 'CITY']; gap=58; x=(W-sum(ws)-gap*3)/2
for c,w in zip('CITY',ws): d.text((x,52),c,font=f,fill=242); x+=w+gap
word=cv2.cvtColor(np.array(im),cv2.COLOR_GRAY2BGR)
rng=np.random.default_rng(1); grain=[rng.integers(0,3,(H,W,1),np.uint8).repeat(3,2) for _ in range(4)]
def box(a,k):
    """Moves the full-frame car into the place it has on the home screen."""
    if k<=0: return a
    s=1+(717/W-1)*k; return cv2.warpAffine(a,np.float32([[s,0,215*k],[0,s,186*k]]),(W,H),flags=cv2.INTER_AREA if s<.9 else cv2.INTER_LINEAR)
glint=np.zeros((H,W,3),np.uint8); cv2.line(glint,(400,360),(880,360),RED,2,cv2.LINE_AA); glint=cv2.add(glint,cv2.convertScaleAbs(cv2.GaussianBlur(cv2.resize(glint,(W//4,H//4),interpolation=cv2.INTER_AREA),(0,0),7),alpha=6).repeat(4,0).repeat(4,1))
gx=(np.arange(W)-640)/240.
def frame(i):
    f=np.zeros((H,W,3),np.uint8)
    if i<20:                                             # a red line of light opens in the dark
        w=sm(2,13,i)*1.05+.001; a=(np.clip(1-np.abs(gx)/w,0,1)**.8*255*sm(1,6,i)*(1-sm(11,19,i))).astype(np.uint8)
        f=cv2.multiply(glint,cv2.merge([np.tile(a,(H,1))]*3),scale=1/255)
    if 11<=i<48: f=cv2.add(f,dim(full(rd('e_%03d'%min(29,i-11))),sm(11,15,i)*(1-sm(39,47,i))))
    if i>=44:
        j=min(41,max(0,i-46)); k=sm(80,108,i); v=sm(66,80,i); on=(0 if i<47 else 1 if i<49 else .25 if i<51 else 1)
        body=sm(58,92,i)
        if i<96:
            a=dim(full(rd('mL_%03d'%j)),on*sm(44,48,i)); b=dim(full(rd('mK_%03d'%j)),body*.92); mv=cv2.add(a,b)
        else: mv=None
        e=sm(82,94,i)
        if e>0:
            p=cv2.add(cv2.add(key,dim(rim,.9)),lamp)
            mv=p if mv is None else cv2.addWeighted(mv,1-e,p,e,0)
        if v>0: q=msk(mv); mv=q if v>=1 else cv2.addWeighted(mv,1-v,q,v,0)
        f=cv2.add(f,box(mv,k))
    t=sm(98,109,i)*(1-sm(121,130,i))
    if t>0:
        f=cv2.add(f,dim(word,t)); w=int(150*sm(99,114,i)); cv2.line(f,(640-w,176),(640+w,176),tuple(int(c*t) for c in RED),2,cv2.LINE_AA)
    return f
def out(i): return cv2.add(frame(i),grain[i%4]) if 6<i<N-3 else frame(i)
if __name__=='__main__':
    if len(sys.argv)>1:
        s=[cv2.resize(frame(int(i)),(640,360),interpolation=cv2.INTER_AREA) for i in sys.argv[1:]]
        while len(s)%3: s.append(np.zeros_like(s[0]))
        cv2.imwrite('/home/claude/car/film.jpg',cv2.vconcat([cv2.hconcat(s[a:a+3]) for a in range(0,len(s),3)]),[1,90]); sys.exit()
    os.makedirs('/home/claude/car/boot/part0',exist_ok=True); os.makedirs('/home/claude/car/boot/part1',exist_ok=True)
    p=subprocess.Popen(f'ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgb24 -s {W}x{H} -r {FPS} -i - -an -c:v libx264 -profile:v main -level 3.1 -preset slow -crf 20 -x264-params aq-mode=3:keyint=24 -pix_fmt yuv420p -movflags +faststart /home/claude/car/intro.mp4'.split(),stdin=subprocess.PIPE)
    for i in range(N):
        a=out(i); p.stdin.write(cv2.cvtColor(a,cv2.COLOR_BGR2RGB).tobytes()); cv2.imwrite('/home/claude/car/boot/part0/%04d.jpg'%i,a,[1,88])
    cv2.imwrite('/home/claude/car/boot/part1/0000.jpg',a,[1,88]); p.stdin.close(); p.wait()
