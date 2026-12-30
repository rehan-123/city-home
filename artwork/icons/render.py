import bpy,math,sys,os
from glyphs import G,FREE,TILE,R
bpy.ops.wm.read_factory_settings(use_empty=True); S=bpy.context.scene; S.render.engine='CYCLES'; c=S.cycles; c.samples=int(os.environ.get('SPP',40)); c.use_denoising=True; c.max_bounces=5; c.glossy_bounces=4; c.diffuse_bounces=2; c.transmission_bounces=0; c.use_adaptive_sampling=True
S.view_settings.view_transform='Standard'; S.render.image_settings.file_format='PNG'; S.render.resolution_percentage=100
w=bpy.data.worlds.new('w'); S.world=w; w.use_nodes=True; w.node_tree.nodes['Background'].inputs[0].default_value=(0,0,0,1)
def mat(n,col,me,ro,em=None,coat=0):
    m=bpy.data.materials.new(n); m.use_nodes=True; b=m.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value=(*col,1); b.inputs['Metallic'].default_value=me; b.inputs['Roughness'].default_value=ro; b.inputs['Coat Weight'].default_value=coat
    if em: b.inputs['Emission Color'].default_value=(1,1,1,1); b.inputs['Emission Strength'].default_value=em
    return m
METAL=mat('metal',(.80,.81,.83),.92,.30); LED0=mat('led0',(.012,.012,.013),0,.55); LED1=mat('led1',(.02,.02,.02),0,.3,em=1.0); SLAB=mat('slab',(.010,.0105,.012),.0,.34)
BRUSH=mat('brush',(.72,.73,.75),.95,.36); BRUSH.node_tree.nodes['Principled BSDF'].inputs['Anisotropic'].default_value=.7
for q,v in((LED0,.04),(SLAB,.16)): q.node_tree.nodes['Principled BSDF'].inputs['Specular IOR Level'].default_value=v
METALD=mat('metald',(.42,.42,.43),.55,.45); SLABD=mat('slabd',(.16,.16,.17),.2,.45)       # how the LED's own light falls on the parts
def solid(g,z,h,bev,m,scale=1):
    cu=bpy.data.curves.new('g','CURVE'); cu.dimensions='2D'; cu.fill_mode='BOTH'; cu.extrude=h/2; cu.bevel_depth=bev; cu.bevel_resolution=3; cu.offset=-bev
    for p in (g.geoms if hasattr(g,'geoms') else [g]):
        if p.is_empty or p.geom_type!='Polygon' or p.area<.05: continue
        p=p.simplify(.012)
        for rg in [p.exterior,*p.interiors]:
            q=list(rg.coords)[:-1]; s=cu.splines.new('POLY'); s.points.add(len(q)-1); s.use_cyclic_u=True
            for a,(x,y) in zip(s.points,q): a.co=((x-12)*scale,(12-y)*scale,0,1)
    o=bpy.data.objects.new('g',cu); o.location=(0,0,z+h/2+bev); cu.materials.append(m); S.collection.objects.link(o); return o
cam=bpy.data.cameras.new('c'); co=bpy.data.objects.new('c',cam); S.collection.objects.link(co); S.camera=co; co.location=(0,9,60); co.rotation_euler=(math.radians(-8.55),0,0)
def area(loc,rot,sx,sy,e):
    l=bpy.data.lights.new('l','AREA'); l.shape='RECTANGLE'; l.size=sx; l.size_y=sy; l.energy=e; o=bpy.data.objects.new('l',l); o.location=loc; o.rotation_euler=[math.radians(a) for a in rot]; S.collection.objects.link(o); return o
Lg=[area((-6,34,46),(-36,-7,0),46,26,30000),area((34,8,24),(-12,55,0),8,46,9000),area((-34,-6,22),(8,-57,0),6,40,5200),area((0,-30,30),(45,0,0),40,8,1500)]
# a graded card overhead gives flat faces a soft falloff instead of one grey
bpy.ops.mesh.primitive_plane_add(size=150,location=(0,0,78)); card=bpy.context.object; m=bpy.data.materials.new('card'); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); o=t.nodes.new('ShaderNodeOutputMaterial'); e=t.nodes.new('ShaderNodeEmission'); r=t.nodes.new('ShaderNodeMapRange'); x=t.nodes.new('ShaderNodeSeparateXYZ'); y=t.nodes.new('ShaderNodeNewGeometry')
r.inputs[1].default_value=-27; r.inputs[2].default_value=14; r.inputs[3].default_value=.07; r.inputs[4].default_value=1.25; t.links.new(y.outputs['Position'],x.inputs[0]); t.links.new(x.outputs[1],r.inputs[0]); t.links.new(r.outputs[0],e.inputs[1]); t.links.new(e.outputs[0],o.inputs[0]); card.data.materials.append(m); card.visible_camera=False
tile=solid(R(-2.6,-2.6,29.2,29.2,8.2),-2.2,1.4,.42,SLAB)
def shoot(p,px): S.render.resolution_x=S.render.resolution_y=px; S.render.filepath=p; bpy.ops.render.render(write_still=True)
def go(n,on_tile,out,px):
    tile.hide_render=not on_tile; cam.lens=36*60.6/(32.4 if on_tile else 26.4); k=.80 if on_tile else 1; M,Lt=G[n]; ob=[]
    if M is not None: ob.append(solid(M,0 if on_tile else -.8,1.5*k,.34*k,METAL,k))
    if Lt is not None: ob.append(solid(Lt,0 if on_tile else -.8,1.2*k,.26*k,LED0,k))
    if on_tile:
        for q in ob: q.location.y+=.5
    if n=='disc': ob[0].data.materials[0]=BRUSH
    for l in Lg: l.hide_render=False
    card.hide_render=False; shoot(out+'_k.png',px)
    if Lt is not None:
        for l in Lg: l.hide_render=True
        card.hide_render=True; ob[-1].data.materials[0]=LED1
        if M is not None: ob[0].data.materials[0]=METALD
        tile.data.materials[0]=SLABD; shoot(out+'_l.png',px); tile.data.materials[0]=SLAB
    for q in ob: bpy.data.objects.remove(q)
if __name__=='__main__':
    a=sys.argv[1:]; F=[x for x in FREE if not a or x in a]; T=[x for x in TILE if not a or x in a]; px=int(os.environ.get('PX',176))
    for n in F: go(n,False,'o/f_'+n,px)
    for n in T: go(n,True,'o/t_'+n,px)
