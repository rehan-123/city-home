"""Start-up film from Rehan's own photos: 1280x720, 24 fps, 6 s. Three shots, no drawn logos: the badge and lettering are the ones on his car.
Grille in the dark -> boot lettering and tail lamp -> headlamp, and one pull-back to the home screen's exact frame."""
import cv2,numpy as np,sys,os,subprocess
import layers2 as L
from export3 import place,fade,FS,FX,FY,FB
from PIL import Image,ImageDraw,ImageFont
W_,H_,FPS,N,K=1280,720,24,144,4
RED=np.float32([0x30,0x2c,0xff])/255
def sf(a,b,x): t=min(1,max(0,(x-a)/(b-a))); return t*t*(3-2*t)
def u8(a): return np.clip(a*255+.5,0,255).astype(np.uint8)
dim=lambda a,k:a if k>=.999 else cv2.convertScaleAbs(a,alpha=max(0,k))
# shot 1 and 2: straight from the enhanced photos at full detail
A0=(985,455,1465,785); d=L.front(A0,4); A={k:u8(d[k]) for k in('key','bright')}; A['rim']=u8(d['rim']*RED); A['lamps']=u8(d['lamps']); del d
B0=(40,170,620,520); d,_=L.rear(B0,4); B={k:u8(d[k]) for k in('key','bright','lamps','brake')}; B['rim']=u8(d['rim']*RED); del d
# shot 3: the whole car on the home screen's frame
d=L.front(s=2); C={k:u8(fade(place(d[k],-300,-110,2,FS,FX,FY,FB,K),K)) for k in('key','lamps','bright')}; C['rim']=u8(fade(place(d['rim'],-300,-110,2,FS,FX,FY,FB,K),K)*RED); del d
C2={k:cv2.resize(v,(1200,675),interpolation=cv2.INTER_AREA) for k,v in C.items()}
im=Image.new('L',(W_,H_),0); q=ImageDraw.Draw(im); f=ImageFont.truetype('/home/claude/city/assets/light.ttf',92); ws=[q.textlength(c,font=f) for c in 'CITY']; x=(W_-sum(ws)-174)/2
for c,w in zip('CITY',ws): q.text((x,26),c,font=f,fill=242); x+=w+58
word=cv2.cvtColor(np.array(im),cv2.COLOR_GRAY2BGR); R8=(0x2e,0x23,0xe5); rng=np.random.default_rng(1); grain=[rng.integers(0,3,(H_,W_,1),np.uint8).repeat(3,2) for _ in range(4)]
yy,xx=np.mgrid[0:H_,0:W_].astype(np.float32); vig=(np.clip(1.12-(((xx-640)/900)**2+((yy-360)/560)**2)*.75,0,1)*255).astype(np.uint8); vig=cv2.merge([vig]*3)
def strip(c,w,lean): return cv2.merge([(np.exp(-(((xx/W_)+lean*(yy/H_)-c)/w)**2)*255).astype(np.uint8)]*3)
def shot(D,box,cx,cy,w,n):
    """view of width w (photo pixels) centred on cx,cy"""
    s=1280/w; h=s/4; return cv2.warpAffine(D[n],np.float32([[h,0,640-(cx-box[0])*s],[0,h,360-(cy-box[1])*s]]),(W_,H_),flags=cv2.INTER_AREA if h<.7 else cv2.INTER_CUBIC)
mul=lambda a,b:cv2.multiply(a,b,scale=1/255)
def view(i):
    t=min(1,max(0,(i-78)/44)); t=t*t*t*(t*(6*t-15)+10); w=380*(1280/380)**t; k=(w-380)/900; cx=(1-k)*500+k*400; cy=(1-k)*285+k*232; s=1280/w; return s,640-cx*s,360-cy*s
def lay(n,v):
    s,x,y=v; D,k=(C2,1.5) if s<1.45 else (C,K); q=s/k; return cv2.warpAffine(D[n],np.float32([[q,0,x],[0,q,y]]),(W_,H_),flags=cv2.INTER_AREA if q<.7 else cv2.INTER_LINEAR)
def frame(i):
    f=np.zeros((H_,W_,3),np.uint8)
    if i<42:                                            # the grille, found by a strip of light
        t=i/41.; w=430-44*t; g=lambda n:shot(A,A0,1232+8*t,622,w,n); e=1-sf(37,42,i)
        f=mul(g('bright'),strip(-.35+1.75*sf(2,30,i),.17,.30)); f=cv2.add(dim(f,1.0),dim(g('key'),.62*sf(14,32,i))); f=cv2.add(f,dim(g('rim'),.7*sf(18,34,i))); f=dim(mul(f,vig),e*sf(1,6,i))
    elif i<72:                                          # the boot: lettering, then the lamp comes alive
        j=i-42; t=j/29.; w=440+36*t; g=lambda n:shot(B,B0,292+12*t,300,w,n); on={11:.6,12:.9,13:.15,14:.1,15:.7}.get(j,sf(15,19,j) if j>15 else 0)
        f=mul(g('bright'),strip(-.25+1.5*sf(1,20,j),.15,-.25)); f=cv2.add(f,dim(g('key'),.40*sf(0,9,j))); f=cv2.add(f,dim(g('rim'),.45*sf(3,12,j)))
        if on>0: f=cv2.add(f,dim(g('brake'),on*.95))
        f=dim(mul(f,vig),sf(-1,4,j)*(1-sf(25,30,j)))
    else:                                               # headlamp, then one pull-back to the home screen
        v=view(i); on={72:.5,73:1,74:.25,75:.2,76:.9}.get(i,1); f=dim(lay('lamps',v),on); k=sf(80,108,i)
        if k>0: f=cv2.add(f,dim(lay('key',v),k))
        p=(i-78)/28.
        if 0<p<1: s,x,y=v; X=(xx-x)/s/800; Y=(yy-y)/s/450; b=np.exp(-((X+.35*Y-(1.22-p*1.15))/.12)**2)*(sf(0,.15,p)*(1-sf(.85,1,p))*255); f=cv2.add(f,mul(lay('bright',v),cv2.merge([b.astype(np.uint8)]*3)))
        g={99:.45,100:.6,101:.08,102:.05,103:.5}.get(i,sf(102,109,i) if i>103 else 0)
        if g>0: f=cv2.add(f,dim(lay('rim',v),g))
        t=sf(112,122,i)*(1-sf(133,142,i))
        if t>0: f=cv2.add(f,dim(word,t)); w=int(150*sf(113,126,i)); cv2.line(f,(640-w,150),(640+w,150),tuple(int(c*t) for c in R8),2,cv2.LINE_AA)
    return f
if __name__=='__main__':
    if len(sys.argv)>1:
        s=[cv2.resize(frame(int(i)),(640,360),interpolation=cv2.INTER_AREA) for i in sys.argv[1:]]
        while len(s)%3: s.append(np.zeros_like(s[0]))
        cv2.imwrite('film.jpg',cv2.vconcat([cv2.hconcat(s[a:a+3]) for a in range(0,len(s),3)]),[1,90])
        a=frame(N-1); c='/home/claude/city/car/'; h=np.zeros((H_,W_,3),np.float32); r=lambda n:cv2.imread(c+n+'.jpg').astype(np.float32); h[128:578,240:1040]=r('f_key')+r('f_rim')*RED+r('f_lamps'); print('last frame vs home, mean difference',np.abs(np.clip(h,0,255)-a).mean().round(2)); sys.exit()
    P='/home/claude/photo/boot/'; os.makedirs(P+'part0',exist_ok=True); os.makedirs(P+'part1',exist_ok=True)
    p=subprocess.Popen(f'ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgb24 -s {W_}x{H_} -r {FPS} -i - -an -c:v libx264 -profile:v main -level 3.1 -preset slow -crf 19 -x264-params aq-mode=3:keyint=24 -pix_fmt yuv420p -movflags +faststart intro.mp4'.split(),stdin=subprocess.PIPE)
    for i in range(N):
        a=frame(i); a=cv2.add(a,grain[i%4]) if 3<i<N-3 else a; p.stdin.write(cv2.cvtColor(a,cv2.COLOR_BGR2RGB).tobytes()); cv2.imwrite(P+'part0/%04d.jpg'%i,a,[1,88])
    cv2.imwrite(P+'part1/0000.jpg',a,[1,88]); p.stdin.close(); p.wait()
