"""Makes the rear number plate blank: the same clean plate, with its own rim, screws' shadow gone and nothing written on it. The face is refilled with
its own shade, measured between the characters, so the light still falls across it. Used for the driving photo and for every picture of the goodbye."""
import cv2,numpy as np
PHOTO=np.float32([(80,43),(100,50.5),(111,58.5),(122,61),(202,90),(206.5,95),(217,120),(222,132),(227.6,142.5),(225.2,147),(210,217),(205.6,229.4),(44.6,152)])+np.float32([126,579])       # on the graded photo, at full size
FILM=np.float32([(311,160),(520,203),(640,251),(980,362),(1310,476),(1438,716),(1437,760),(1343,1340),(1326,1370),(158,893)])/6+np.float32([235,480])       # on picture 35 of the Power Off film
def poly2(p,c,s): x,y=(p[...,0]-c[0])/s,(p[...,1]-c[1])/s; return np.stack([np.ones_like(x),x,y,x*x,x*y,y*y],-1)
def between(im,m,k):
    """The bare face: everything inside that isn't a character, a screw or their shadows."""
    g=cv2.GaussianBlur(im.max(2),(0,0),.8*k); i=m>0; B=poly2(np.dstack(np.meshgrid(np.arange(im.shape[1]),np.arange(im.shape[0]))).astype(np.float64),(im.shape[1]/2,im.shape[0]/2),im.shape[1]/2); ok=i.copy()
    for _ in range(12):
        w=np.linalg.lstsq(B[ok],g[ok],rcond=None)[0]; d=g-B@w; ok=i&(d>-.045*np.median(g[ok]))&(d<.10*np.median(g[ok]))
    dark=(i&~ok).astype(np.uint8); return i&(cv2.dilate(dark,np.ones((int(3*k)|1,int(3*k)|1)))==0)
def fill(im,poly,good,soft,order=6,w=None):
    """Paints the face inside poly. good marks where its bare shade can be read; w gives that shade instead, when it's already known."""
    h,l=im.shape[:2]; m=np.zeros((h,l),np.uint8); cv2.fillPoly(m,[np.int32(np.round(poly*16))],255,cv2.LINE_AA,4); c,s=poly.mean(0),max(np.ptp(poly[:,0]),np.ptp(poly[:,1]))/2
    P=np.dstack(np.meshgrid(np.arange(l),np.arange(h))).astype(np.float64); B=poly2(P,c,s)[...,:order]
    if w is None: w=np.linalg.lstsq(B[good],im[good].astype(np.float64),rcond=None)[0]
    k=cv2.GaussianBlur(m.astype(np.float32)/255,(0,0),soft)[...,None]; return im*(1-k)+np.maximum(B@w,0).astype(np.float32)*k,w
def photo(o):
    x0,y0=np.int32(PHOTO.min(0))-12; x1,y1=np.int32(PHOTO.max(0))+12; c=o[y0:y1,x0:x1].astype(np.float32); p=PHOTO-(x0,y0); m=np.zeros(c.shape[:2],np.uint8); cv2.fillPoly(m,[np.int32(p)],1); m=cv2.erode(m,np.ones((7,7)))
    o=o.copy(); o[y0:y1,x0:x1]=fill(c,p,between(c,m,1.6),1.1)[0]; return o
# ---- the goodbye: 8-bit pictures from the Power Off film ----
_T=None
def _track():
    """Where the plate is in every picture, found by plate_track.py. Before picture 8 it is still in the dark, and after 103 the car has gone."""
    global _T
    if _T is None:
        import os; z=np.load(os.path.join(os.path.dirname(os.path.abspath(__file__)),'plate_track.npz')); _T={int(i):h.astype(np.float64) for i,h in zip(z['ids'],z['H'])}
    return _T
_G=None
def film(i,im,ref=None):
    """im is picture i, 0 to 1. ref reads picture 35, where the characters are found once."""
    global _G
    T=_track()
    if i not in T: return im
    x0,y0=np.int32(FILM.min(0))-14; x1,y1=np.int32(FILM.max(0))+14; n=(int(x1-x0),int(y1-y0)); off=np.float64([[1,0,x0],[0,1,y0],[0,0,1]]); flat=lambda a,h:cv2.warpPerspective(a,h@off,n,flags=cv2.INTER_AREA|cv2.WARP_INVERSE_MAP,borderMode=cv2.BORDER_REPLICATE).astype(np.float32)
    p=FILM-np.float32([x0,y0])
    if _G is None: m=np.zeros(n[::-1],np.uint8); cv2.fillPoly(m,[np.int32(p)],1); m=cv2.erode(m,np.ones((7,7))); _G=between(flat(ref,T[35]),m,1.6)
    h=T[i]; r=flat(im,h); c,s=p.mean(0),max(np.ptp(p[:,0]),np.ptp(p[:,1]))/2; P=np.dstack(np.meshgrid(np.arange(n[0]),np.arange(n[1]))).astype(np.float64); w=np.linalg.lstsq(poly2(P,c,s)[_G],r[_G].astype(np.float64),rcond=None)[0]
    q=cv2.perspectiveTransform(FILM[None],h)[0]; k=np.sqrt(cv2.contourArea(q)/cv2.contourArea(FILM)); a0,b0=np.int32(q.min(0))-6; a1,b1=np.int32(q.max(0))+7; m=np.zeros((b1-b0,a1-a0),np.uint8); cv2.fillPoly(m,[np.int32(np.round((q-(a0,b0))*16))],255,cv2.LINE_AA,4)
    X=np.dstack(np.meshgrid(np.arange(a0,a1),np.arange(b0,b1))).astype(np.float64); U=cv2.perspectiveTransform(X.reshape(1,-1,2),np.linalg.inv(h)).reshape(X.shape)-(x0,y0); v=np.maximum(poly2(U,c,s)@w,0).astype(np.float32)
    f=cv2.GaussianBlur(m.astype(np.float32)/255,(0,0),max(.7,1.1*k))[...,None]; o=im.copy(); o[b0:b1,a0:a1]=im[b0:b1,a0:a1]*(1-f)+v*f; return o
