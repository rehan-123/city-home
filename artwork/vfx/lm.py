import cv2,numpy as np
P='/home/claude/photo/'
L={'front':dict(hR=(147,232),hF=(255,307),gapT=(262,262),gapM=(222,400),gapB=(214,520),edgeT=(430,350),edgeM=(410,545),edgeB=(395,690),wFf=(436,272),wFr=(286,262),wRf=(262,246),wRr=(152,192),fw=(520,775),rw=(98,470)),
   'rear':dict(hR=(887,310),hF=(1256,326),gapT=(1180,280),gapM=(1216,410),gapB=(1202,600),edgeT=(1500,318),edgeM=(1502,450),edgeB=(1466,578),wFf=(1440,292),wFr=(1200,275),wRf=(1145,270),wRr=(718,212),fw=(1578,520),rw=(765,705))}
if __name__=='__main__':
    o=[]
    for k,(x0,y0,w,h),(dx,dy) in(('front',(40,120,560,760),(120,130)),('rear',(640,120,1040,620),(80,80))):
        im=cv2.imread(P+k+'_ai.png')[(y0+dy)*4:(y0+dy+h)*4,(x0+dx)*4:(x0+dx+w)*4]; s=2 if k=='front' else 1.1; im=cv2.resize(im,(int(w*s),int(h*s)),interpolation=cv2.INTER_AREA); im=np.clip((im/255.)**.6*255,0,255).astype(np.uint8)
        for n,(x,y) in L[k].items(): p=(int((x-x0)*s),int((y-y0)*s)); cv2.circle(im,p,5,(0,255,255),1); cv2.putText(im,n,(p[0]+7,p[1]-4),0,.5,(0,255,0),1)
        o.append(im)
    h=max(i.shape[0] for i in o); cv2.imwrite('lm.jpg',cv2.hconcat([cv2.copyMakeBorder(i,0,h-i.shape[0],0,0,cv2.BORDER_CONSTANT) for i in o]),[1,90])
