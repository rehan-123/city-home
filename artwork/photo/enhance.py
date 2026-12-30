"""AI-enhances the two photos (4x) and retouches small marks on the paint."""
import cv2,numpy as np,time
from sr import load,run
U='/mnt/user-data/uploads/'; m=load('realesr-general-x4v3.pth')
J={'front':('d81838bb',(0,1100,1720,2430)),'rear':('dda9ecad',(200,740,2260,1932))}
MARK={'front':[],'rear':[(637,562,15,20),(705,478,6,6),(283,473,8,8),(332,632,6,12),(150,392,5,5)]}; CO={'front':(120,1230),'rear':(280,820)}
for k,(f,(a,b,c,d)) in J.items():
    t=time.time(); im=cv2.imread(U+f+'-image.jpg')[b:d,a:c]; z=run(m,im,256,16)
    # keep a little of the photo's own grain and tone so it stays a photo
    z=cv2.addWeighted(z,.86,cv2.resize(im,(z.shape[1],z.shape[0]),interpolation=cv2.INTER_CUBIC),.14,0)
    for x,y,rx,ry in MARK[k]:
        X,Y=int((x+CO[k][0]-a)*4),int((y+CO[k][1]-b)*4); w=int(max(rx,ry)*4*2.4); s=z[Y-w:Y+w,X-w:X+w]; q=np.zeros(s.shape[:2],np.uint8); cv2.ellipse(q,(w,w),(rx*4,ry*4),0,0,360,255,-1)
        h=cv2.inpaint(cv2.resize(s,None,fx=.25,fy=.25,interpolation=cv2.INTER_AREA),cv2.resize(q,None,fx=.25,fy=.25,interpolation=cv2.INTER_NEAREST),5,cv2.INPAINT_TELEA); h=cv2.resize(h,(s.shape[1],s.shape[0]),interpolation=cv2.INTER_CUBIC); e=cv2.GaussianBlur(q,(0,0),7)[...,None]/255.; z[Y-w:Y+w,X-w:X+w]=(s*(1-e)+h*e).astype(np.uint8)
    cv2.imwrite(k+'_ai.png',z,[cv2.IMWRITE_PNG_COMPRESSION,1]); print(k,z.shape,round(time.time()-t,1))
