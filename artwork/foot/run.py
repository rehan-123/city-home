"""Renders every clip to a lossless master."""
from clips import *
import time
from look import paint8
os.makedirs('m',exist_ok=True)
class Fix:                                              # the same six dither patterns, over and over, so loops stay loops
    def __init__(s,k): s.k=k
    def random(s,shape,t): s.n=getattr(s,'n',0)+1; return NO[s.k*2+s.n%2]
NO=np.random.default_rng(1).random((12,H,W),np.float32); RG=[Fix(k) for k in range(6)]

for n,N in [s for s in SHOTS if len(sys.argv)<2 or s[0] in sys.argv[1:]]:
    t=time.time(); p=subprocess.Popen(f'ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgb24 -s {W}x{H} -r {FPS} -i - -c:v ffv1 -pix_fmt bgr0 m/{n}_.mkv'.split(),stdin=subprocess.PIPE)
    for i in range(N):
        a=paint8(globals()[n](i),RG[i%6]); p.stdin.write(cv2.cvtColor(a,cv2.COLOR_BGR2RGB).tobytes())
    p.stdin.close(); p.wait(); os.replace(f'm/{n}_.mkv',f'm/{n}.mkv'); print(n,N,round(time.time()-t),flush=True)
