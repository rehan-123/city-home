"""Renders every shot to a lossless master, one at a time. "boot" is the start-up film again at 24 for the boot animation."""
from anim import *
import time
c=Car(); os.makedirs('m',exist_ok=True)
for n,N in [(q,dict(SHOTS,boot=156)[q]) for q in(sys.argv[1:] or [x[0] for x in SHOTS]+['boot'])]:
    r=24 if n=='boot' else FPS; M=N*r//24; fn=intro if n=='boot' else globals()[n]
    t=time.time(); p=subprocess.Popen(f'ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgb24 -s {W}x{H} -r {r} -i - -c:v ffv1 -pix_fmt bgr0 m/{n}_.mkv'.split(),stdin=subprocess.PIPE)
    for i in range(M):
        a=np.clip(fn(c,i*(N-1)/(M-1) if fn is intro else i*24/r)*255+.5,0,255).astype(np.uint8); a=cv2.add(a,G[i%4]) if not(fn is intro and i*24/r<60) else a; p.stdin.write(cv2.cvtColor(a,cv2.COLOR_BGR2RGB).tobytes())
    p.stdin.close(); p.wait(); os.replace(f'm/{n}_.mkv',f'm/{n}.mkv'); print(n,M,round(time.time()-t),flush=True)
