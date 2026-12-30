import cv2,numpy as np,sys,os,glob
def comp(p,t=(.19,.17,1),l=1):
    a=cv2.imread(p+'_k.png').astype(np.float32)/255
    if os.path.exists(p+'_l.png'):
        b=cv2.imread(p+'_l.png').astype(np.float32)/255; b=np.minimum(1,b+cv2.GaussianBlur(b,(0,0),b.shape[0]*.045)*.5); a=a+b*np.float32(t)*l
    return np.clip(a,0,1)
if __name__=='__main__':
    n=sys.argv[2:]; W=int(sys.argv[1]); r=[(comp(x)*255).astype(np.uint8) for x in n]; h=max(i.shape[0] for i in r)
    while len(r)%W: r.append(np.zeros_like(r[0]))
    cv2.imwrite('sheet.png',cv2.vconcat([cv2.hconcat(r[i:i+W]) for i in range(0,len(r),W)]))
