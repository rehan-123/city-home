"""The driving view: Rehan's own rear photo, cleaned earlier (nobody in it), graded to match his Power Off film: deep maroon, black glass, cool highlights, live tail lamps."""
import cv2,numpy as np
from front import sf,W,H
M=np.load('/home/claude/vfx/mat_rear.npz'); G=lambda k:M[k].astype(np.float32)
def grade():
    col=G('col'); A=np.clip(G('m'),0,1); pa,gl,ch,wh,ar=[np.clip(G(k),0,1) for k in('paint','glass','chrome','wheel','arch')]
    # inside the window outlines there is only glass
    gm=(gl>.5).astype(np.uint8); gm=cv2.morphologyEx(gm,cv2.MORPH_CLOSE,np.ones((41,41),np.uint8)); cs,_=cv2.findContours(gm,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); fi=cv2.drawContours(np.zeros(gl.shape,np.uint8),[c for c in cs if cv2.contourArea(c)>40000],-1,1,-1); fi=cv2.GaussianBlur(cv2.erode(fi,np.ones((23,23))).astype(np.float32),(0,0),4); 
    wi=np.zeros(gl.shape,np.uint8)
    for p in([(728,208),(800,158),(885,118),(990,102),(1100,105),(1134,256),(790,256)],[(1166,126),(1205,126),(1300,168),(1395,222),(1428,254),(1432,276),(1192,262)]): cv2.fillPoly(wi,[np.int32(p)*2],1)
    fi=np.maximum(fi,cv2.GaussianBlur(wi.astype(np.float32),(0,0),5)); gl=np.maximum(gl,fi); pa=pa*(1-fi); ch=ch*(1-fi); wh=wh*(1-fi)
    L=col@np.float32([.10,.50,.40]); L=np.maximum(L,np.clip(G('full')-.035,0,1)*sf(.55,.95,G('wheel'))); L=np.where(gl>.3,np.minimum(L,.10),L); L=cv2.bilateralFilter(L,7,.05,5)
    def ramp(x,s): k,c=np.float32([q[0] for q in s]),np.float32([q[1] for q in s]); return np.dstack([np.interp(x,k,c[:,i]) for i in range(3)]).astype(np.float32)
    # one continuous colour ramp for the paint, taken from the front footage, so both views are the same car
    Lb=L*(.40+.60*sf(.22,.62,L)); body=ramp(Lb,[(0,(0,0,0)),(.016,(.012,.007,.031)),(.030,(.020,.011,.061)),(.045,(.032,.020,.083)),(.068,(.049,.031,.117)),(.092,(.071,.047,.147)),(.129,(.117,.083,.181)),(.171,(.175,.130,.217)),(.239,(.280,.220,.258)),(.358,(.455,.352,.350)),(.532,(.685,.545,.500)),(.769,(.898,.785,.740)),(1,(1,.97,.94))])   # measured on the front film
    gy_=np.mgrid[0:L.shape[0],0:L.shape[1]][0].astype(np.float32); glass=ramp(np.clip(.17-.00022*np.abs(gy_-230),.03,.2),[(0,(0,0,0)),(.12,(.012,.010,.010)),(.30,(.055,.045,.042)),(.60,(.22,.19,.18)),(1,(.75,.68,.64))])
    metal=ramp(L,[(0,(0,0,0)),(.15,(.05,.045,.045)),(.35,(.26,.23,.22)),(.60,(.70,.63,.60)),(1,(1,.97,.95))])
    alloy=ramp(L,[(0,(0,0,0)),(.04,(.018,.015,.016)),(.10,(.105,.092,.095)),(.20,(.30,.27,.27)),(.32,(.48,.44,.44)),(.60,(.72,.67,.66)),(1,(1,.97,.95))])
    rest=np.clip(1-pa-gl-ch-wh,0,1); other=ramp(L,[(0,(0,0,0)),(.10,(.016,.014,.016)),(.30,(.10,.09,.095)),(.65,(.34,.32,.32)),(1,(.62,.60,.60))])
    o=body*pa[...,None]+glass*gl[...,None]+metal*ch[...,None]+alloy*wh[...,None]+other*rest[...,None]; o=o*(1-.85*ar[...,None]*(1-wh[...,None]))
    # the arches go properly dark
    y,x=np.mgrid[0:L.shape[0],0:L.shape[1]].astype(np.float32)/2
    for cx,cy,rx,ry in((778,705,93,115),(1584,525,45,77)): r=np.hypot((x-cx)/rx,(y-cy)/ry); o=o*(1-.72*(sf(1.32,1.42,r)*sf(2.1,1.9,r)*(1-pa)*sf(.5,.2,gl+ch))[...,None])
    # cool rim of light along the top edges
    A=np.maximum(A,fi); cs,_=cv2.findContours((A>.5).astype(np.uint8),cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE); hull=cv2.erode(cv2.drawContours(np.zeros(A.shape,np.uint8),[max(cs,key=cv2.contourArea)],-1,1,-1),np.ones((9,9))); A=np.maximum(A,cv2.GaussianBlur(hull.astype(np.float32),(0,0),1.5))
    g=cv2.GaussianBlur(A,(0,0),5); gy=cv2.Sobel(g,cv2.CV_32F,0,1,ksize=3); rim=np.clip(gy*3.2,0,1)*A*sf(1150,700,np.mgrid[0:A.shape[0],0:A.shape[1]][0].astype(np.float32)); o=o+rim[...,None]*np.float32([.62,.46,.36])*.62
    return o,A
if __name__=='__main__':
    print({k:M[k].shape for k in M.files}); o,A=grade(); np.savez_compressed('rear_graded.npz',o=o.astype(np.float16),A=A.astype(np.float16))
    v=cv2.resize(np.clip(o*A[...,None]+G('em')*1.0,0,1),(1740,930),interpolation=cv2.INTER_AREA); c=cv2.resize(np.clip(G('col')*A[...,None],0,1),(1740,930),interpolation=cv2.INTER_AREA); cv2.imwrite('z.jpg',cv2.vconcat([(c*255).astype(np.uint8),(v*255).astype(np.uint8)]))
