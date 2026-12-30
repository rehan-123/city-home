from anim import *
c=Car(); o=[]
for az in(-12,12,40,75,110,142,165,180,-165):
    im=c.draw(az,8,7.6,(0,.76,.36),1150,960,540,(.5,.52),light(sweep=.4)); im=(im*255).astype(np.uint8); cv2.putText(im,str(az),(10,30),0,1,(200,200,200)); o.append(cv2.resize(im,(640,360),interpolation=cv2.INTER_AREA))
cv2.imwrite('z.jpg',cv2.vconcat([cv2.hconcat(o[i:i+3]) for i in(0,3,6)]))
