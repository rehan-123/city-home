
import sys; sys.path.insert(0,'/home/claude/car'); from car import *; import car, time, os
FRONT=((6.9,-3.9,1.05),(0.12,0.05,.60),66); REAR=((-8.6,0,2.0),(0,0,.75),60)
def off():
    for o in list(bpy.data.objects):
        if o.type in('LIGHT','CAMERA'): bpy.data.objects.remove(o)
    for k in('drl','head','tail','tail2'): emit(M[k],0)
def light(kind,v):
    f=v=='f'
    if kind=='key':
        area('top',(-.2,.55,3.3),(0,.2,.6),7.5,.42,150); area('sh',(.2,-3.6,3.6),(0,-.5,.7),7.5,.35,120)
        area('low',(.4,-6,.75),(0,0,.45),7,.10,30); area('fr',((7.5 if f else -8.5),(1.5 if f else 0),2.6),((2 if f else -2),0,.45),4.5,.8,(55 if f else 70))
    if kind=='rim':
        s=-1 if f else 1
        area('r1',(s*5.2,2.8,2.1),(0,0,.8),.5,3.2,260); area('r2',(s*3.0,-4.2,1.5),(s*1.2,0,.6),.25,2.2,70)
    if kind=='lamps':
        if f: emit(M['drl'],4.5); emit(M['head'],7); 
        else: emit(M['tail'],2.6); emit(M['tail2'],.7)
    if kind=='brake': emit(M['tail'],5); emit(M['tail2'],5)
    if kind.startswith('sw'):
        t=int(kind[2:])/11; x=3.4-6.8*t; area('s',(x,-.6,3.1),(x*.55,-.1,.6),.55,4.2,150)
def view(v,w,h):
    a,b,l=FRONT if v=='f' else REAR; cam(a,b,l,w,h)
