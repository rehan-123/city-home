import bpy, bmesh, math, sys, mathutils
from mathutils import Vector
from mathutils.bvhtree import BVHTree
import numpy as np
S=bpy.context.scene
def clean():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    global S; S=bpy.context.scene
def sm(a,b,x): 
    t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def interp(x,pts):
    # monotone-ish cubic through points
    xs=np.array([p[0] for p in pts]); ys=np.array([p[1] for p in pts])
    d=np.diff(ys)/np.diff(xs); m=np.zeros(len(xs)); m[1:-1]=np.where(d[:-1]*d[1:]>0,2*d[:-1]*d[1:]/(d[:-1]+d[1:]+1e-9),0); m[0]=d[0]; m[-1]=d[-1]
    i=np.clip(np.searchsorted(xs,x)-1,0,len(xs)-2); h=xs[i+1]-xs[i]; t=np.clip((x-xs[i])/h,0,1)
    return (2*t**3-3*t**2+1)*ys[i]+(t**3-2*t**2+t)*h*m[i]+(-2*t**3+3*t**2)*ys[i+1]+(t**3-t**2)*h*m[i+1]
RX,FX=-2.32,2.34   # rear, front
def body_pt(x,u):
    """u 0..1 : sill centre -> side -> top centre, one half"""
    # end rounding factor (soft nose / tail)
    ef=np.clip((FX-x)/0.26,0,1); er=np.clip((x-RX)/0.17,0,1)
    rf=math.sqrt(max(0,1-(1-ef)**2)); rr=math.sqrt(max(0,1-(1-er)**2)); e=min(rf,rr)
    W=0.885*(1-0.16*sm(1.15,2.26,x)**1.3*1.0-0.13*sm(-1.2,-2.22,x)**1.4)
    W*= (0.86+0.14*e)
    zt=interp(x,[(-2.32,0.985),(-2.12,1.03),(-1.6,1.025),(-0.9,0.985),(0.2,0.945),(0.98,0.925),(1.55,0.865),(2.0,0.775),(2.34,0.665)])
    zb=0.150+0.07*sm(1.75,2.34,x)+0.12*sm(-1.7,-2.32,x)
    zc=0.56+0.0*sm(1.2,2.2,x)
    zt=zc+(zt-zc)*(0.70+0.30*e); zb=zc-(zc-zb)*(0.74+0.26*e)
    a=(u-0.5)*math.pi   # -90..90
    n_top=3.3; n_bot=6.0; c=max(0,math.cos(a)); s=math.sin(a)
    if s>=0:
        y=W*c**(2/n_top)*1.0; z=zc+(zt-zc)*abs(s)**(2/2.6)
    else:
        y=W*c**(2/n_bot); z=zc-(zc-zb)*abs(s)**(2/3.2)
    # shoulder tuck, character crease and lower scallop
    zsh=interp(x,[(-2.3,0.885),(-1.0,0.850),(0.5,0.810),(1.6,0.745),(2.3,0.655)])
    k=y/W if W>0 else 0
    if k>0.5:
        y+=0.020*math.exp(-((z-zsh)/0.040)**2)*e
        y-=0.026*math.exp(-((z-(zsh-0.18))/0.12)**2)*e
        y+=0.022*math.exp(-((z-0.27)/0.035)**2)*e
    # flared arches
    for wx in (-1.36,1.42):
        r=math.hypot(x-wx,z-0.335); y+=0.016*math.exp(-((r-0.40)/0.11)**2)*(1 if k>0.4 else 0)
    # hood sculpt
    if x>0.9 and z>zc+0.1: z+=0.012*math.exp(-((y-0.46)/0.10)**2)*sm(0.95,1.3,x)*(1-sm(1.9,2.2,x))
    return x,y,z
def loft(name,fn,xs,us,mat,bulge=0):
    bm=bmesh.new(); g=[]
    for x in xs:
        r=[]
        for u in us:
            p=fn(x,u); r.append(bm.verts.new(p))
        g.append(r)
    for i in range(len(g)-1):
        for j in range(len(us)-1):
            try: bm.faces.new((g[i][j],g[i+1][j],g[i+1][j+1],g[i][j+1]))
            except: pass
    if bulge:
        for k,sg in((0,-1),(-1,1)):
            base=[v.co.copy() for v in g[k]]; cz=sum(p.z for p in base)/len(base); prev=g[k]
            for q in(.94,.85,.72,.55,.35,.15,.02):
                row=[bm.verts.new((p.x+sg*bulge*(1-q*q),p.y*q,cz+(p.z-cz)*q)) for p in base]
                for j in range(len(us)-1): bm.faces.new((prev[j],row[j],row[j+1],prev[j+1]))
                prev=row
    # mirror
    geo=bmesh.ops.duplicate(bm,geom=bm.verts[:]+bm.edges[:]+bm.faces[:])
    vs=[v for v in geo['geom'] if isinstance(v,bmesh.types.BMVert)]
    for v in vs: v.co.y=-v.co.y
    bmesh.ops.reverse_faces(bm,faces=[f for f in geo['geom'] if isinstance(f,bmesh.types.BMFace)])
    bmesh.ops.remove_doubles(bm,verts=bm.verts[:],dist=0.0006)
    bmesh.ops.holes_fill(bm,edges=[e for e in bm.edges if e.is_boundary],sides=0)
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:])
    me=bpy.data.meshes.new(name); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new(name,me); S.collection.objects.link(o)
    for p in me.polygons: p.use_smooth=True
    if mat: me.materials.append(mat)
    return o
def mat(name,col,metal=0,rough=.3,coat=0,emit=None,es=0,trans=0):
    m=bpy.data.materials.new(name); m.use_nodes=True; b=m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value=(*col,1); b.inputs['Metallic'].default_value=metal; b.inputs['Roughness'].default_value=rough
    b.inputs['Coat Weight'].default_value=coat; b.inputs['Coat Roughness'].default_value=.04
    if name=='glass': b.inputs['Specular IOR Level'].default_value=.02; b.inputs['Coat Weight'].default_value=0; b.inputs['Roughness'].default_value=.16; b.inputs['IOR'].default_value=1.12
    if emit: b.inputs['Emission Color'].default_value=(*emit,1); b.inputs['Emission Strength'].default_value=es
    return m
def cabin_pt(x,u):
    """greenhouse: x along the base, u 0..1 belt -> roof centre"""
    a=u*math.pi/2; zb=interp(x,[(-1.95,1.005),(-1.0,0.965),(0.3,0.925),(1.22,0.885)])
    zr=interp(x,[(-1.95,1.018),(-1.62,1.105),(-1.15,1.268),(-0.62,1.375),(-0.12,1.400),(0.28,1.352),(0.78,1.135),(1.22,0.905)])
    Wb=0.785*(1-0.17*sm(0.35,1.22,x)-0.22*sm(-0.9,-1.95,x)); c=math.cos(a); s=math.sin(a)
    lean=0.27*(zr-zb)/0.45
    y=(Wb-lean*s**1.3*0.62)*c**(2/3.4); z=zb+(zr-zb)*s**(2/2.7)
    return x,y,z
def wheel(cx,side,M):
    R=0.338; y0=side*0.775; hw=0.108; ri=0.272
    bm=bmesh.new(); prof=[(ri-.012,-hw+.012),(ri+.012,-hw),(R-.022,-hw),(R-.004,-hw+.018),(R,-hw+.04),(R,hw-.04),(R-.004,hw-.018),(R-.022,hw),(ri+.012,hw),(ri-.012,hw-.012)]
    def rev(pf,m,n=120,sm=True):
        bm=bmesh.new(); g=[]
        for k in range(n):
            a=2*math.pi*k/n; g.append([bm.verts.new((cx+q*math.cos(a),y0+side*yy,R+q*math.sin(a))) for q,yy in pf])
        for k in range(n):
            for q in range(len(pf)-1): bm.faces.new((g[k][q],g[(k+1)%n][q],g[(k+1)%n][q+1],g[k][q+1]))
        bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:]); me=bpy.data.meshes.new('w'); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new('w',me); S.collection.objects.link(o); me.materials.append(m)
        for p in me.polygons:p.use_smooth=sm
        return o
    rev(prof,M['tyre']); rev([(ri-.012,.092),(ri+.006,.100),(ri+.006,.092),(ri-.018,.070),(ri-.022,-.05)],M['rim']); rev([(0.0005,-.02),(ri-.01,-.02)],M['dark'])
    rev([(0.0005,.070),(.030,.069),(.045,.058),(.047,.02)],M['rim'],48)
    rev([(.055,-.005),(.150,-.005)],M['disc'],90)
    for k in range(5):
        for d in(-1,1):
            a0=k*2*math.pi/5+math.pi/2; bm=bmesh.new(); L=[]
            for t in np.linspace(0,1,9):
                q=.040+(ri-.052)*t; a=a0+d*(.10+.17*t); wd=.0165-.006*t+.007*max(0,t-.8)*5*.6; yy=.060+.030*t
                L.append((q,a,wd,yy))
            rows=[]
            for q,a,wd,yy in L:
                ca,sa=math.cos(a),math.sin(a); P=lambda o,y:bm.verts.new((cx+q*ca-o*sa,y0+side*y,R+q*sa+o*ca))
                rows.append([P(-wd,yy-.03),P(-wd*.75,yy),P(wd*.75,yy),P(wd,yy-.03)])
            for m in range(8):
                for n in range(3): bm.faces.new((rows[m][n],rows[m+1][n],rows[m+1][n+1],rows[m][n+1]))
            bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:]); me=bpy.data.meshes.new('sp'); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new('sp',me); S.collection.objects.link(o); me.materials.append(M['rim'])
def decal(name,tree,outline,axis,off,mat,div=28,thick=0.0):
    """Project a filled shape, given in (y,z), along x on to the body; axis +1 = front, -1 = rear."""
    ys=[p[0] for p in outline]; zs=[p[1] for p in outline]
    # scanline grid fill
    from mathutils.geometry import intersect_line_line_2d
    bm=bmesh.new(); rows=[]; n=div
    z0,z1=min(zs),max(zs)
    for i in range(n+1):
        z=z0+(z1-z0)*(i/n)*0.9998+1e-5; xsn=[]
        for k in range(len(outline)):
            (ya,za),(yb,zb)=outline[k],outline[(k+1)%len(outline)]
            if (za<=z<zb) or (zb<=z<za): xsn.append(ya+(yb-ya)*(z-za)/(zb-za))
        if len(xsn)<2: rows.append(None); continue
        a,b=min(xsn),max(xsn); r=[]
        for j in range(n*2+1):
            y=a+(b-a)*j/(n*2); hit=tree.ray_cast(Vector((axis*4,y,z)),Vector((-axis,0,0)))
            if hit[0] is None: r.append(None)
            else: r.append(bm.verts.new(hit[0]+hit[1]*off*(1 if hit[1].dot(Vector((axis,0,0)))>0 else -1)))
        rows.append(r)
    for i in range(n):
        if not rows[i] or not rows[i+1]: continue
        for j in range(n*2):
            q=[rows[i][j],rows[i][j+1],rows[i+1][j+1],rows[i+1][j]]
            if all(q) and len(set(q))==4:
                try: bm.faces.new(q)
                except: pass
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:]); me=bpy.data.meshes.new(name); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new(name,me); S.collection.objects.link(o); me.materials.append(mat)
    for p in me.polygons:p.use_smooth=True
    return o
def flank(name,tree,pts,w,off,mat,sides=(-1,1)):
    """Thin line drawn on the car's sides; pts in (x,z)."""
    P=[Vector((a,b)) for a,b in pts]; D=[P[0]]
    for a,b in zip(P,P[1:]):
        n=max(1,int((b-a).length/.012)); D+=[a+(b-a)*k/n for k in range(1,n+1)]
    for sd in sides:
        bm=bmesh.new(); prev=None
        for i,p in enumerate(D):
            t=(D[min(i+1,len(D)-1)]-D[max(i-1,0)]).normalized(); nn=Vector((-t.y,t.x))*w/2; row=[]
            for q in(p-nn,p+nn):
                h=tree.ray_cast(Vector((q.x,sd*3,q.y)),Vector((0,-sd,0))); row.append(bm.verts.new(h[0]+Vector((0,sd*off,0))) if h[0] else None)
            if prev and all(row) and all(prev): bm.faces.new((prev[0],row[0],row[1],prev[1]))
            prev=row
        bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:]); me=bpy.data.meshes.new(name); bm.to_mesh(me); bm.free(); o=bpy.data.objects.new(name,me); S.collection.objects.link(o); me.materials.append(mat)
def mir(pts): return [(-y,z) for y,z in pts][::-1]
def build():
    clean(); M=dict(body=mat('body',(.030,.033,.038),.75,.28,1),glass=mat('glass',(.004,.005,.006),.0,.05,1),tyre=mat('tyre',(.006,.006,.006),0,.75),dark=mat('dark',(.004,.004,.005),.2,.5),
      rim=mat('rim',(.20,.21,.23),1,.24),gloss=mat('gloss',(.003,.003,.004),0,.12,1),disc=mat('disc',(.10,.10,.11),1,.35),chrome=mat('chrome',(.5,.52,.55),1,.12),
      head=mat('head',(.02,.02,.02),0,.2,0,(1,.97,.93),0),drl=mat('drl',(.02,.02,.02),0,.2,0,(1,.98,.95),0),tail=mat('tail',(.05,.002,.002),0,.18,1,(1,.012,.008),0),tail2=mat('tail2',(.06,.003,.003),0,.12,1,(1,.012,.008),0),plate=mat('plate',(.05,.052,.056),0,.45),lens=mat('lens',(.010,.011,.013),0,.06,1))
    xs=np.concatenate([RX+0.30*(1-np.cos(np.linspace(0,math.pi/2,26)))*1.0,np.linspace(RX+0.31,FX-0.35,190),FX-0.34*(1-np.sin(np.linspace(0,math.pi/2,28)))])
    b=loft('body',body_pt,xs,np.linspace(0,1,121),M['body'],.085)
    for wx in(-1.36,1.42):
        bpy.ops.mesh.primitive_cylinder_add(radius=0.374,depth=2.4,vertices=160,location=(wx,0,0.345),rotation=(math.pi/2,0,0)); c=bpy.context.object; c.hide_render=True; c.hide_viewport=True
        m=b.modifiers.new('a','BOOLEAN'); m.object=c; m.operation='DIFFERENCE'; m.solver='EXACT'
    dg=bpy.context.evaluated_depsgraph_get(); tree=BVHTree.FromObject(b,dg)
    cab=loft('cabin',cabin_pt,np.linspace(-1.95,1.22,150),np.linspace(0,1,70),M['glass'])
    # painted roof skin and pillars
    roof=loft('roof',lambda x,u:(lambda p:(p[0],p[1]*1.004,p[2]+0.006))(cabin_pt(x,0.50+u*0.5)),np.linspace(-1.12,0.31,90),np.linspace(0,1,40),M['body'])
    for (x0,x1,w) in((0.30,1.17,0.030),(-1.90,-1.10,0.055)):
        def pil(x,u,x0=x0,x1=x1,w=w):
            t=(x-x0)/(x1-x0); uu=(0.50*(1-t) if x0>0 else 0.50*t); 
            uu=max(0.0,min(1,uu+(u-.5)*(0.10 if x0>0 else 0.22))); p=cabin_pt(x,uu); return (p[0],p[1]*1.006,p[2]+0.004)
        loft('pillar',pil,np.linspace(x0,x1,40),np.linspace(0,1,8),M['body'])
    for wx in(-1.36,1.42):
        for sd in(-1,1): wheel(wx,sd,M)
    # under-body block so arches read as dark
    bpy.ops.mesh.primitive_cube_add(size=1,location=(0,0,.40)); q=bpy.context.object; q.scale=(3.9,1.28,.40); q.data.materials.append(M['dark'])
    # ---- front: slim lamps, dark lower mask ----
    lamp=[(.36,.612),(.52,.632),(.70,.672),(.775,.708),(.785,.680),(.70,.632),(.52,.592),(.37,.580)]
    for p in(lamp,mir(lamp)): decal('lens',tree,p,1,.004,M['lens'])
    d1=[(.375,.606),(.52,.624),(.70,.663),(.770,.697),(.770,.690),(.70,.656),(.52,.617),(.375,.599)]
    for p in(d1,mir(d1)): decal('drl',tree,p,1,.008,M['drl'])
    for yc,zc in((.545,.605),(.635,.624)):
        pr=[(yc+.030*math.cos(a),zc+.010*math.sin(a)) for a in np.linspace(0,2*math.pi,20,endpoint=False)]
        for p in(pr,mir(pr)): decal('proj',tree,p,1,.0075,M['head'],10)
    bar=[(-.36,.602),(.36,.602),(.36,.592),(-.36,.592)]; decal('bar',tree,bar,1,.007,M['chrome'],6)
    up=[(-.35,.588),(.35,.588),(.335,.560),(-.335,.560)]; decal('up',tree,up,1,.004,M['gloss'],8)
    mask=[(-.56,.455),(.56,.455),(.64,.300),(-.64,.300)]; decal('mask',tree,mask,1,.004,M['gloss'])
    for k in range(5):
        z=.318+.027*k; wv=.60-.016*k; decal('sl',tree,[(-wv,z),(wv,z),(wv,z+.004),(-wv,z+.004)],1,.012,M['rim'],3)
    side=[(.66,.47),(.735,.50),(.755,.36),(.69,.33)]
    for p in(side,mir(side)): decal('duct',tree,p,1,.004,M['gloss'])
    # rear
    tl=[(-.775,.870),(-.60,.846),(-.25,.834),(.25,.834),(.60,.846),(.775,.870),(.785,.800),(.60,.780),(.25,.788),(-.25,.788),(-.60,.780),(-.785,.800)]
    decal('tlens',tree,tl,-1,.003,M['lens'],24)
    t1=[(-.765,.862),(-.60,.838),(-.25,.826),(.25,.826),(.60,.838),(.765,.862),(.766,.852),(.60,.828),(.25,.816),(-.25,.816),(-.60,.828),(-.766,.852)]
    decal('tail',tree,t1,-1,.007,M['tail'],24)
    p=[(.44,.808),(.60,.815),(.765,.836),(.772,.808),(.60,.789),(.45,.794)]
    for q in(p,mir(p)): decal('tl2',tree,q,-1,.0075,M['tail2'],12)
    decal('plate',tree,[(-.25,.62),(.25,.62),(.25,.51),(-.25,.51)],-1,.006,M['plate'],8)
    decal('rec',tree,[(-.34,.655),(.34,.655),(.30,.47),(-.30,.47)],-1,.003,M['gloss'],10)
    decal('bl',tree,[(-.84,.452),(.84,.452),(.84,.446),(-.84,.446)],-1,.002,M['dark'],3)
    decal('diff',tree,[(-.66,.385),(.66,.385),(.58,.235),(-.58,.235)],-1,.004,M['gloss'])
    for q in([(.40,.315),(.56,.325),(.55,.285),(.41,.278)],): 
        for z in(q,mir(q)): decal('ex',tree,z,-1,.012,M['chrome'],6)
    # flanks: doors, handles, sill, belt trim
    gap=M['dark']
    flank('d1',tree,[(1.00,.86),(1.02,.60),(.98,.30),(.90,.235)],.006,.001,gap); flank('d2',tree,[(-.05,.90),(-.07,.60),(-.07,.235)],.006,.001,gap)
    flank('d3',tree,[(-.92,.92),(-.93,.74),(-1.00,.62),(-.98,.50),(-.93,.36),(-.86,.235)],.006,.001,gap); flank('d4',tree,[(.90,.235),(-.86,.235)],.006,.001,gap)
    for hx in(.10,-.82): flank('h',tree,[(hx,.752),(hx+.16,.746)],.020,.012,M['chrome'])
    loft('trim',lambda x,u:(lambda p:(p[0],p[1]*1.006+.002,p[2]))(cabin_pt(x,.018+u*.028)),np.linspace(-1.55,1.02,90),np.linspace(0,1,4),M['chrome'])
    # mirrors
    for sd in(-1,1):
        bpy.ops.mesh.primitive_uv_sphere_add(segments=40,ring_count=20,location=(.74,sd*.955,.985)); m=bpy.context.object; m.scale=(.080,.100,.055); m.data.materials.append(M['body'])
        for p in m.data.polygons:p.use_smooth=True
        bpy.ops.mesh.primitive_cube_add(size=1,location=(.74,sd*.84,.955)); m=bpy.context.object; m.scale=(.05,.14,.020); m.data.materials.append(M['gloss'])
    # floor
    f=mat('floor',(.006,.006,.007),0,.22); bpy.ops.mesh.primitive_plane_add(size=60); bpy.context.object.data.materials.append(f); M['floor']=f
    return M
def area(name,loc,look,sx,sy,power,col=(1,1,1)):
    l=bpy.data.lights.new(name,'AREA'); l.shape='RECTANGLE'; l.size=sx; l.size_y=sy; l.energy=power; l.color=col; o=bpy.data.objects.new(name,l); o.location=loc
    o.rotation_euler=(Vector(look)-Vector(loc)).to_track_quat('-Z','Y').to_euler(); S.collection.objects.link(o); return o
def cam(loc,look,lens,w,h):
    c=bpy.data.cameras.new('c'); c.lens=lens; o=bpy.data.objects.new('c',c); o.location=loc; o.rotation_euler=(Vector(look)-Vector(loc)).to_track_quat('-Z','Y').to_euler(); S.collection.objects.link(o); S.camera=o
    S.render.resolution_x=w; S.render.resolution_y=h; S.render.resolution_percentage=100; return o
def setup(samples=48):
    S.render.engine='CYCLES'; S.cycles.device='CPU'; S.cycles.samples=samples; S.cycles.use_denoising=True; S.cycles.max_bounces=5; S.cycles.glossy_bounces=4; S.cycles.diffuse_bounces=1; S.cycles.transmission_bounces=0; S.cycles.use_adaptive_sampling=True
    S.world=bpy.data.worlds.new('w'); S.world.use_nodes=True; S.world.node_tree.nodes['Background'].inputs[0].default_value=(0,0,0,1)
    S.view_settings.view_transform='Standard'; S.render.image_settings.file_format='PNG'; S.render.threads_mode='AUTO'; S.render.use_persistent_data=True
def shoot(p): S.render.filepath=p; bpy.ops.render.render(write_still=True)
def emit(m,s): m.node_tree.nodes['Principled BSDF'].inputs['Emission Strength'].default_value=s
