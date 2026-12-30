"""Plays the film the way the launcher will: jumps between clips mid-stream, one decoder, no reset. Then checks every picture is the right one."""
import subprocess,random,numpy as np,cv2
A='/home/claude/city/assets/'; T={l.split()[0]:tuple(map(int,l.split()[1:])) for l in open(A+'reel.txt')}
import struct; d=open(A+'reel.bin','rb').read(); mg,w,h,k,a,b=struct.unpack('>6i',d[:24]); head=d[24:24+a+b]; o=24+a+b; z=struct.unpack(f'>{k}i',d[o:o+4*k]); o+=4*k; pic=[]
for x in z: pic.append(d[o:o+x]); o+=x
assert mg==0x5245454c and o==len(d); print('pictures',len(pic)); n=sum(v[1] for v in T.values()); assert len(pic)==n
seq=[]; add=lambda c,a=0,b=None:seq.extend(range(T[c][0]+a,T[c][0]+(T[c][1] if b is None else b)))
add('intro',0,60); add('wake'); add('park',0,133); add('dive',0,70); add('park',0,50); add('leave'); add('drive'); add('drive',0,37); add('wake',0,20); add('leave',0,31); add('drive',0,15); add('wake'); add('park',0,200); add('bye')
open('y.h264','wb').write(head+b''.join(pic[i] for i in seq)); r=subprocess.run('ffmpeg -y -loglevel warning -f h264 -r 30 -i y.h264 -vsync 0 -f rawvideo -pix_fmt gray -vf scale=160:90 y.raw'.split(),capture_output=True,text=True); print('decoder complaints:',r.stderr.strip()[-300:] or 'none')
subprocess.check_call(('ffmpeg -y -loglevel error -i reel.mp4 -vsync 0 -f rawvideo -pix_fmt gray -vf scale=160:90 z.raw').split()); y=np.fromfile('y.raw',np.uint8).reshape(-1,90,160).astype(int); z=np.fromfile('z.raw',np.uint8).reshape(-1,90,160).astype(int); print('played',len(y),'expected',len(seq)); print('worst difference from the right picture',max(np.abs(y[i]-z[j]).max() for i,j in enumerate(seq)))
