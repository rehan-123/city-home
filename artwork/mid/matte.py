import cv2,numpy as np,onnxruntime as ort,sys
exec(open('cut.py').read().split("m=np.zeros((720,1280)")[0])
def matte(img,model,size,mean,std):
    s=ort.InferenceSession(model,providers=['CPUExecutionProvider']); a=np.clip(img*2.1+np.float32([70,66,62]),0,255)     # lift it off black so the edge can be seen
    x=cv2.resize(a[60:640,200:1080],(size,size)).astype(np.float32)[...,::-1]/255; x=((x-mean)/std).transpose(2,0,1)[None].astype(np.float32)
    y=s.run(None,{s.get_inputs()[0].name:x})[0].squeeze(); y=1/(1+np.exp(-y)) if y.min()<0 or y.max()>1.01 else y; y=(y-y.min())/(y.max()-y.min()); o=np.zeros((720,1280),np.float32); o[60:640,200:1080]=cv2.resize(y,(880,580)); return o
P='/home/claude/photo/'
for n,i in(('f',f),('r',r)):
    m=matte(i,P+'isnet-general-use.onnx',1024,.5,1.); np.save(n+'_is.npy',m); print(n,'isnet',(m>.5).sum())
    b=m
    bg=np.full((720,1280,3),(150,160,170),np.float32); L=np.clip(i*1.6,0,255); cv2.imwrite(n+'_m.png',np.hstack([(bg*(1-k[...,None])+L*k[...,None])[150:560,280:960] for k in(m,b)]).astype(np.uint8))
