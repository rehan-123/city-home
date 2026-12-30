
exec(open('/home/claude/car/views.py').read()); M=build(); S=car.S; setup(56); os.makedirs('/home/claude/car/o',exist_ok=True)
def go(v,ks,name,w=1280,h=720):
    p=f'/home/claude/car/o/{name}.png'
    if os.path.exists(p): return
    off(); view(v,w,h)
    for k in ks: light(k,v)
    shoot(p); print('done',name,flush=True)
for k in('key','rim','lamps'): go('f',(k,),'f_'+k)
for k in('key','rim','lamps','brake'): go('r',(k,),'r_'+k)
S.cycles.samples=40
for i in range(12): go('f',('sw%d'%i,),'f_sw%02d'%i,640,360)
# camera move for the start-up film
S.cycles.samples=20; N=42
a0=(7.5,-.35,.60); l0=(1.7,0,.60); a1,l1,f1=FRONT
for i in range(N):
    t=i/(N-1); t=t*t*t*(t*(6*t-15)+10)
    r0,r1=math.hypot(a0[0],a0[1]),math.hypot(a1[0],a1[1]); g0,g1=math.atan2(a0[1],a0[0]),math.atan2(a1[1],a1[0]); r=r0+(r1-r0)*t; g=g0+(g1-g0)*t
    loc=(r*math.cos(g),r*math.sin(g),a0[2]+(a1[2]-a0[2])*t); lk=tuple(p+(q-p)*t for p,q in zip(l0,l1))
    for nm,ks in(('mL',('lamps',)),('mK',('key','rim'))):
        p=f'/home/claude/car/o/{nm}_{i:03d}.png'
        if os.path.exists(p): continue
        off(); cam(loc,lk,84+(f1-84)*t,960,540)
        for k in ks: light(k,'f')
        shoot(p)
    print('move',i,flush=True)
