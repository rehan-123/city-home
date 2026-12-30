cd /home/claude/vfx && python3 scene.py >/dev/null && python3 scene.py -36 2.2 .5 .75 >/dev/null && cp zz.png z1.png && python3 scene.py -142 2.4 .62 .72 >/dev/null && cp zz.png z2.png && python3 -c "
import cv2
cv2.imwrite('z.png',cv2.vconcat([cv2.resize(cv2.imread('sc.png'),(1920,1080),interpolation=cv2.INTER_AREA),cv2.hconcat([cv2.resize(cv2.imread(f),(960,540),interpolation=cv2.INTER_AREA) for f in('z1.png','z2.png')])]))"
