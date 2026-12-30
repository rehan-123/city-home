"""Joins the masters into one film the stereo's decoder can cut around in, then packs it for the player: every clip starts on a key picture and no picture waits for a later one."""
import subprocess,os,struct,re
SH=['intro','park','leave','drive','wake','dive','bye']; A='/home/claude/city/assets/'
n=[int(subprocess.check_output(f'ffprobe -v error -count_packets -select_streams v -show_entries stream=nb_read_packets -of csv=p=0 m/{s}.mkv'.split()).decode().strip().strip(',')) for s in SH]; at=[sum(n[:i]) for i in range(7)]
open('list.txt','w').write(''.join(f"file 'm/{s}.mkv'\n" for s in SH)); key=','.join(f'{(a-.5)/30 if a else 0:.5f}' for a in at)
subprocess.check_call(['ffmpeg','-y','-loglevel','error','-f','concat','-i','list.txt','-an','-vf','scale=out_color_matrix=bt601:out_range=tv:flags=accurate_rnd+full_chroma_int+lanczos,format=yuv420p','-c:v','libx264','-profile:v','high','-level','4.0','-preset','slow','-crf','13','-maxrate','18M','-bufsize','12M','-force_key_frames',key,
 '-x264-params','bframes=0:ref=2:keyint=2000:min-keyint=1:scenecut=0:open-gop=0:aq-mode=3:aq-strength=1.1:deblock=-1,-1:chroma-qp-offset=-3:colorprim=smpte170m:transfer=smpte170m:colormatrix=smpte170m','-r','30','-movflags','+faststart','reel.mp4'])
open(A+'reel.txt','w').write(''.join(f'{s} {a} {k}\n' for s,a,k in zip(SH,at,n)))
f=subprocess.check_output(['ffprobe','-v','error','-select_streams','v','-show_entries','frame=pict_type,key_frame','-of','csv=p=0','reel.mp4']).decode().split(); k=[i for i,l in enumerate(f) if l.startswith('1')]; print('pictures',len(f),'key pictures at',k,'B pictures',sum('B' in l for l in f)); assert k==at and len(f)==sum(n)
subprocess.check_call(['ffmpeg','-y','-loglevel','error','-i','reel.mp4','-c','copy','-bsf:v','h264_mp4toannexb','x.h264']); d=open('x.h264','rb').read()
pos=[m.start() for m in re.finditer(b'\x00\x00\x01',d)]; pos=[p-1 if p and d[p-1]==0 else p for p in pos]; sps=pps=None; pic=[]
for i,p in enumerate(pos):
    b=d[p:pos[i+1] if i+1<len(pos) else len(d)]; t=b[b.index(b'\x01')+1]&31
    if t==7: sps=sps or b
    elif t==8: pps=pps or b
    elif t in(1,5): pic.append(b)
assert len(pic)==sum(n); w=struct.pack('>6i',0x5245454c,1280,720,len(pic),len(sps),len(pps))+sps+pps+struct.pack(f'>{len(pic)}i',*map(len,pic))+b''.join(pic); open(A+'reel.bin','wb').write(w)
print(len(w)//1024,'KB, biggest picture',max(map(len,pic))//1024,'KB, average',round(sum(map(len,pic))*8*30/len(pic)/1e6,1),'Mbit/s')
