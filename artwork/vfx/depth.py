import onnxruntime as ort,cv2,numpy as np,time
o=ort.SessionOptions(); o.enable_cpu_mem_arena=False; o.intra_op_num_threads=2
S=ort.InferenceSession('vitb.onnx',o,providers=['CPUExecutionProvider']); n=S.get_inputs()[0].name; print(S.get_inputs()[0].shape)
P='/home/claude/photo/'
# (enhanced photo, its x4 origin offset to the cut-out, cut-out size)
J={'front':(120,130,1540,1030),'rear':(80,80,1740,930)}
def run(im,w):
    h=int(round(im.shape[0]*w/im.shape[1]/14))*14; x=cv2.resize(im,(w,h),interpolation=cv2.INTER_AREA)[...,::-1].astype(np.float32)/255; x=(x-[.485,.456,.406])/[.229,.224,.225]
    return S.run(None,{n:x.transpose(2,0,1)[None].astype(np.float32)})[0].squeeze()
for k,(dx,dy,w,h) in J.items():
    im=cv2.imread(P+k+'_ai.png')[dy*4:(dy+h)*4,dx*4:(dx+w)*4]; im=cv2.resize(im,(w,h),interpolation=cv2.INTER_AREA)
    acc=0
    for s in(518,770,1022):
        t=time.time(); d=run(im,s); f=run(im[:,::-1],s)[:,::-1]; d=(d+f)/2; d=cv2.resize(d,(w,h),interpolation=cv2.INTER_CUBIC); print(k,s,round(time.time()-t,1),d.min(),d.max(),flush=True); np.save(f'{k}_{s}.npy',d)
