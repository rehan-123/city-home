import numpy as np,cv2,ctypes,sys
sys.path.insert(0,'/home/claude/photo'); lib=ctypes.CDLL('/home/claude/vfx/r.so'); fp=ctypes.POINTER(ctypes.c_float); up=ctypes.POINTER(ctypes.c_ubyte)
_f=lambda a:a.ctypes.data_as(fp)
def look(pos,tgt,roll=0):
    z=np.array(tgt,float)-pos; z/=np.linalg.norm(z); x=np.cross(z,[0,0,1.]); x/=np.linalg.norm(x); y=np.cross(z,x); return np.stack([x,y,z]).astype(np.float32)
def orbit(az,el,dist,tgt): a,e=np.radians(az),np.radians(el); return np.array([tgt[0]+dist*np.cos(e)*np.cos(a),tgt[1]+dist*np.cos(e)*np.sin(a),tgt[2]+dist*np.sin(e)])
def raster(P,ok,cam,W,H,step=2,mirror=False,gz=-.305):
    R,C,f,cx,cy=cam; z=np.empty((H,W),np.float32); uv=np.zeros((H,W,2),np.float32); P=np.ascontiguousarray(P,np.float32); ok=np.ascontiguousarray(ok,np.uint8); R=np.ascontiguousarray(R,np.float32); C=np.ascontiguousarray(C,np.float32)
    F=ctypes.c_float; lib.raster(_f(P),ok.ctypes.data_as(up),P.shape[1],P.shape[0],step,_f(R),_f(C),F(f),F(cx),F(cy),W,H,_f(z),_f(uv),int(mirror),F(gz)); return z,uv
