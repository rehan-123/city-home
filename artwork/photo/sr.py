import torch,cv2,numpy as np,time,sys
from spandrel import ModelLoader
torch.set_num_threads(2)
def load(p): m=ModelLoader(device='cpu').load_from_file(p); m.eval(); return m
def run(m,im,t=192,o=16):
    s=m.scale; h,w=im.shape[:2]; out=np.zeros((h*s,w*s,3),np.uint8); im=im[...,::-1]
    with torch.inference_mode():
        for y in range(0,h,t):
            for x in range(0,w,t):
                a,b,c,d=max(0,y-o),max(0,x-o),min(h,y+t+o),min(w,x+t+o); q=im[a:c,b:d]
                if q.max()<6: continue
                z=torch.from_numpy(q.copy()).permute(2,0,1)[None].float()/255; r=m(z)[0].clamp(0,1).permute(1,2,0).numpy()
                hh,ww=min(t,h-y),min(t,w-x); r=r[(y-a)*s:(y-a+hh)*s,(x-b)*s:(x-b+ww)*s]; out[y*s:(y+hh)*s,x*s:(x+ww)*s]=(r[...,::-1]*255+.5).astype(np.uint8)
    return out
if __name__=='__main__':
    f=cv2.imread('front.png')[520:720,1080:1440]; r=cv2.imread('rear2.png')[200:420,70:430]
    rows=[]
    for n in(None,'realesr-general-x4v3.pth','4xNomosWebPhoto_RealPLKSR.pth','RealESRGAN_x4plus.pth'):
        o=[]
        for q in(f,r):
            t0=time.time(); z=cv2.resize(q,None,fx=4,fy=4,interpolation=cv2.INTER_CUBIC) if n is None else run(load(n),q); print(n,q.shape,round(time.time()-t0,1),flush=True); o.append(cv2.resize(z,(900,int(z.shape[0]*900/z.shape[1])),interpolation=cv2.INTER_AREA)[:500])
        rows.append(cv2.hconcat(o))
    cv2.imwrite('sr.jpg',cv2.vconcat(rows),[1,90])
