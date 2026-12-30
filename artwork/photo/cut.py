import onnxruntime as ort,numpy as np,cv2,time
U='/mnt/user-data/uploads/'
import sys
o=ort.SessionOptions();o.enable_cpu_mem_arena=False;o.enable_mem_pattern=False;o.intra_op_num_threads=2
I=sys.argv[1]=='isnet'
S=ort.InferenceSession('isnet-general-use.onnx' if I else 'BiRefNet-general-bb_swin_v1_tiny-epoch_232.onnx',o,providers=['CPUExecutionProvider']);n=S.get_inputs()[0].name
def run(im):
    x=cv2.resize(im,(1024,1024),interpolation=cv2.INTER_AREA)[...,::-1].astype(np.float32)/255;x=(x-.5) if I else (x-[.485,.456,.406])/[.229,.224,.225]
    o=S.run(None,{n:x.transpose(2,0,1)[None].astype(np.float32)})[0 if I else -1].squeeze();o=1/(1+np.exp(-o)) if o.min()<0 or o.max()>1 else o
    return cv2.resize(o.astype(np.float32),(im.shape[1],im.shape[0]),interpolation=cv2.INTER_CUBIC)
# crops close to the car (x0,y0,x1,y1) in full-size pixels
C={'front':('d81838bb',(120,1230,1660,2260)),'rear':('90f54307',(520,770,2010,1640)),'rear2':('dda9ecad',(280,820,2020,1750))}
for k,(f,(a,b,c,d)) in C.items():
    t=time.time();im=cv2.imread(U+f+'-image.jpg')[b:d,a:c];m=np.clip(run(im),0,1);cv2.imwrite(k+'.png',im);cv2.imwrite(k+('_i' if I else '_m')+'.png',(m*255).astype(np.uint8));print(k,im.shape,round(time.time()-t,1))
