import cv2,os,numpy as np
O='/home/claude/car/o';D='/home/claude/city/car'
def sm(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def mask(w,h,front):
    x=(np.arange(w)+.5)/w; y=(np.arange(h)+.5)/h; X,Y=np.meshgrid(x,y)
    if front: m=(1-sm(.93,.998,X)*sm(.70,.78,Y))*sm(.0,.13,X)*(1-sm(.855,.99,Y))
    else: m=sm(.0,.16,X)*(1-sm(.84,1,X))*(1-sm(.80,.99,Y))
    return m[...,None]
def sizes(): return [('f_key',768,432),('f_rim',768,432),('f_lamps',768,432),('r_key',704,396),('r_rim',704,396),('r_lamps',704,396),('r_brake',704,396)]+[('f_sw%02d'%i,480,270) for i in range(12)]
if __name__=='__main__':
    os.makedirs(D,exist_ok=True)
    for n,w,h in sizes():
        p=f'{O}/{n}.png'
        if os.path.exists(p):
            a=cv2.resize(cv2.imread(p),(w,h),interpolation=cv2.INTER_AREA).astype(np.float32)*mask(w,h,n[0]=='f')
            if n=='r_rim': a*=((sm(180,206,np.arange(w))*(1-sm(499,525,np.arange(w))))*.94+.06)[None,:,None]
            if n in('r_lamps','r_brake'):
                k=1.0 if n=='r_brake' else .35; b=a[::4,::4]; pass
                gl=cv2.GaussianBlur(b,(0,0),9)*2.2+cv2.GaussianBlur(b,(0,0),2.5)*.7+cv2.GaussianBlur(np.roll(b,22,0),(0,0),sigmaX=8,sigmaY=5)*1.6
                gl[...,:2]*=.55; a=a+cv2.resize(gl,(w,h),interpolation=cv2.INTER_CUBIC)*k*mask(w,h,False)
            cv2.imwrite(f'{D}/{n}.jpg',np.clip(a+np.random.rand(h,w,1)*.6,0,255).astype(np.uint8),[cv2.IMWRITE_JPEG_QUALITY,93])
