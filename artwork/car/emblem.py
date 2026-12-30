
import sys; sys.path.insert(0,'/home/claude/car'); from car import *; import car, os
clean(); S=car.S; setup(48); os.makedirs('/home/claude/car/o',exist_ok=True)
chrome=mat('c',(.62,.63,.66),1,.16); 
# original mark: an open, angular C made from one folded ribbon
P=[(1.02,.62),(.34,.98),(-.52,.98),(-1.06,.36),(-1.06,-.36),(-.52,-.98),(.34,-.98),(1.02,-.62)]
W=.150
def off_poly(P,w):
    out=[]
    for i,p in enumerate(P):
        p=Vector(p); 
        if 0<i<len(P)-1:
            a=(p-Vector(P[i-1])).normalized(); b=(Vector(P[i+1])-p).normalized(); n=(Vector((-a.y,a.x))+Vector((-b.y,b.x))).normalized(); k=w/max(.3,n.dot(Vector((-a.y,a.x))))
        else:
            d=(Vector(P[1])-Vector(P[0])).normalized() if i==0 else (Vector(P[-1])-Vector(P[-2])).normalized(); n=Vector((-d.y,d.x)); k=w
        out.append(p+n*k)
    return out
A=off_poly(P,W); B=off_poly(P,-W); C=[Vector(p) for p in P]
bm=bmesh.new(); r=[]
for a,b,c in zip(A,B,C):
    r.append([bm.verts.new((a.x,a.y,-.12)),bm.verts.new((a.x,a.y,.03)),bm.verts.new((c.x,c.y,.13)),bm.verts.new((b.x,b.y,.03)),bm.verts.new((b.x,b.y,-.12))])
for i in range(len(r)-1):
    for j in range(4): bm.faces.new((r[i][j],r[i][j+1],r[i+1][j+1],r[i+1][j]))
for e in(r[0],r[-1]): bm.faces.new(e)
bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:]); me=bpy.data.meshes.new('e'); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new('e',me); S.collection.objects.link(o); me.materials.append(chrome)
b=o.modifiers.new('b','BEVEL'); b.width=.012; b.segments=3; b.limit_method='ANGLE'
N=30
for i in range(N):
    p=f'/home/claude/car/o/e_{i:03d}.png'
    if os.path.exists(p): continue
    for q in list(bpy.data.objects):
        if q.type in('LIGHT','CAMERA'): bpy.data.objects.remove(q)
    t=i/(N-1); c=cam((.5-1.0*t,-.5,7.6),(0,0,0),44,960,540); c.rotation_euler=(math.atan(.5/7.6),math.atan((.5-1.0*t)/7.6),0)
    x=-4.6+9.2*t; area('red',(x,1.2,2.6),(x*.25,0,0),.7,5,260,(1,.02,.012)); area('w',(x-1.6,2.4,3.4),(0,0,0),.25,5,70*min(1,t*1.6)); area('edge',(0,-3.6,1.2),(0,0,0),6,.25,26*t)
    shoot(p); print('emblem',i,flush=True)
