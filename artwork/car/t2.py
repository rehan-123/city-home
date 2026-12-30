
exec(open('/home/claude/car/views.py').read()); M=build(); setup(32)
for v,ks in(('f',('key','rim','lamps','sw4')),('r',('key','rim','lamps'))):
    off(); view(v,960,540)
    for k in ks: light(k,v)
    shoot(f'/home/claude/car/{v}2.png')
