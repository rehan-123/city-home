"""Joins the masters into one film the stereo's decoder can cut around in: every clip starts on a key picture, and no picture waits for a later one."""
import subprocess,os
SH=['intro','park','fly','drive','back','turn']; A='/home/claude/city/assets/'
n=[int(subprocess.check_output(f'ffprobe -v error -count_packets -select_streams v -show_entries stream=nb_read_packets -of csv=p=0 m/{s}.mkv'.split()).decode().strip().strip(',')) for s in SH]; at=[sum(n[:i]) for i in range(6)]
open('list.txt','w').write(''.join(f"file 'm/{s}.mkv'\n" for s in SH)); key=','.join(f'{(a-.5)/30 if a else 0:.5f}' for a in at)
subprocess.check_call(['ffmpeg','-y','-loglevel','error','-f','concat','-i','list.txt','-an','-vf','scale=out_color_matrix=bt601:out_range=tv,format=yuv420p','-c:v','libx264','-profile:v','main','-level','3.1','-preset','slow','-crf','18','-maxrate','10M','-bufsize','8M','-force_key_frames',key,
 '-x264-params','bframes=0:ref=2:keyint=2000:min-keyint=1:scenecut=0:open-gop=0:aq-mode=3:colorprim=smpte170m:transfer=smpte170m:colormatrix=smpte170m','-r','30','-movflags','+faststart',A+'reel.mp4'])
open(A+'reel.txt','w').write(''.join(f'{s} {a} {k}\n' for s,a,k in zip(SH,at,n))); print(open(A+'reel.txt').read(),os.path.getsize(A+'reel.mp4')//1024,'KB')
f=subprocess.check_output(['ffprobe','-v','error','-select_streams','v','-show_entries','frame=pict_type,key_frame','-of','csv=p=0',A+'reel.mp4']).decode().split(); k=[i for i,l in enumerate(f) if l.startswith('1')]; print('pictures',len(f),'key pictures at',k,'B pictures',sum('B' in l for l in f)); assert k==at and len(f)==sum(n)
