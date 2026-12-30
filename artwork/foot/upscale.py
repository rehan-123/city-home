"""Doubles the size of every useful frame of the two clips with Real-ESRGAN's general model: rebuilt at four times, then averaged down to two for clean edges."""
import openvino as ov,cv2,numpy as np,time,sys,os
c=ov.Core(); k=c.compile_model(c.read_model('/tmp/c.onnx'),'CPU',{'INFERENCE_PRECISION_HINT':'bf16','PERFORMANCE_HINT':'LATENCY','INFERENCE_NUM_THREADS':2})
def up(a):
    h,w=a.shape[:2]; o=np.zeros((h*2,w*2,3),np.uint8); m=a.max(2)>5
    if m.sum()<40: return cv2.resize(a,(w*2,h*2),interpolation=cv2.INTER_CUBIC)
    y,x=np.where(m); y0,y1,x0,x1=max(0,y.min()-12)//8*8,min(h,(y.max()+20)//8*8),max(0,x.min()-12)//8*8,min(w,(x.max()+20)//8*8); q=a[y0:y1,x0:x1]
    r=k((q[...,::-1].transpose(2,0,1)[None]/255).astype(np.float32))[0][0].transpose(1,2,0)[...,::-1]; r=cv2.resize(np.ascontiguousarray(r),None,fx=.5,fy=.5,interpolation=cv2.INTER_AREA); o[y0*2:y1*2,x0*2:x1*2]=np.clip(r*255+np.random.default_rng(1).random(r.shape,np.float32),0,255).astype(np.uint8); return o
if __name__=='__main__':
    t=time.time(); n=0
    for d,ids in(('on',list(range(74,121))+list(range(121,216))+list(range(36,74))+list(range(216,241))+list(range(1,36))),('off',range(1,181))):
        for i in ids:
            f=f'sr_{d}/{i:03d}.jpg'
            if not os.path.exists(f): cv2.imwrite(f+'.t.jpg',up(cv2.imread(f'/home/claude/ref/{d}/{i:03d}.png')),[1,98,cv2.IMWRITE_JPEG_SAMPLING_FACTOR,cv2.IMWRITE_JPEG_SAMPLING_FACTOR_444]); os.replace(f+'.t.jpg',f); n+=1
            if n%60==0: print(d,i,round(time.time()-t),flush=True)
    print('done',round(time.time()-t),flush=True)
