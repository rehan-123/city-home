"""City icon set. Every icon is a solid metal shape plus one lit part. Drawn on a 24 x 24 grid."""
import math
from shapely.geometry import Polygon as P,Point,LineString,box,MultiPolygon
from shapely.ops import unary_union as U
from shapely import affinity as A
def C(x,y,r): return Point(x,y).buffer(r,32)
def R(x,y,w,h,r=0): r=min(r,w/2-.001,h/2-.001); return box(x+r,y+r,x+w-r,y+h-r).buffer(r,16) if r>0 else box(x,y,x+w,y+h)
def L(*p,w=2,flat=False): return LineString(p).buffer(w/2,16,cap_style=2 if flat else 1,join_style=1)
def arc(x,y,r,a,b,w=1.8,flat=False): n=40; return L(*[(x+r*math.cos(math.radians(a+(b-a)*i/n)),y+r*math.sin(math.radians(a+(b-a)*i/n))) for i in range(n+1)],w=w,flat=flat)
def ring(x,y,r,w): return C(x,y,r+w/2)-C(x,y,r-w/2)
def E(x,y,a,b,t=0): return A.rotate(A.scale(C(x,y,1),a,b),t)
def soft(s,r=.4): return s.buffer(-r,16).buffer(2*r,16).buffer(-r,16)
def poly(*p,r=.4): return soft(P(p),r)
def star(x,y,r,p=.56):
    n=60; q=[]
    for i in range(n): t=2*math.pi*i/n; c,s=math.cos(t),math.sin(t); q.append((x+r*math.copysign(abs(c)**(2/p),c),y+r*math.copysign(abs(s)**(2/p),s)))
    return P(q).buffer(.28,16)
def cut(m,l,g=.55): return m-l.buffer(g,16)
G={}
def put(n,m,l,g=.55): G[n]=(cut(m,l,g) if l is not None else m,l)
put('maps',poly((11.7,2),(11.7,16.8),(3,21.4)),poly((12.6,2),(21.2,21.4),(12.6,16.8)),.2)
h=E(6.3,18.1,3.5,2.7,-18); k=E(16,15.7,3.5,2.7,-18)
put('music',U([h,L((8.9,17.6),(8.9,7),w=2,flat=True),L((18.6,15),(18.6,5),w=2,flat=True),poly((7.9,5.7),(19.6,2.9),(19.6,7.1),(7.9,9.9),r=.3)]),k)
G['music']=(G['music'][0]|L((18.6,13.2),(18.6,5),w=2,flat=True),k-L((18.6,20),(18.6,5),w=2.6,flat=True)) if False else G['music']
put('radio',U([C(12,8.6,2.2),L((11.3,11.6),(7.9,21.6),w=1.9),L((12.7,11.6),(16.1,21.6),w=1.9),L((9.6,18),(14.4,18),w=1.7),arc(12,8.6,5,-42,42,1.8),arc(12,8.6,5,138,222,1.8)]),arc(12,8.6,8.7,-42,42,1.9)|arc(12,8.6,8.7,138,222,1.9))
hs=U([arc(12,1.6,12.6,48,132,3.6,True),R(1.4,9.2,6.2,5.6,1.5),R(16.4,9.2,6.2,5.6,1.5)]); hs=A.translate(A.rotate(A.scale(hs,.93,.93),45,origin=(12,12)),-1.2,.9)
put('phone',hs,arc(11.4,12.6,5.2,-82,-8,1.9)|arc(11.4,12.6,9.3,-82,-8,1.9))
put('sound',C(12,12,5.7)|arc(12,12,9.4,-32,45,2),arc(12,12,9.4,135,316,2)|L((12,12),(8.6,8.6),w=1.5),.5)
put('apps',U([R(2.8,2.8,8.2,8.2,1.7),R(2.8,13,8.2,8.2,1.7),R(13,13,8.2,8.2,1.7)]),R(13,2.8,8.2,8.2,1.7))
put('home',poly((12,2.4),(22,11.2),(19.4,11.2),(19.4,21),(4.6,21),(4.6,11.2),(2,11.2),r=.5),R(9.8,13.6,4.4,7.4,.5))
put('work',R(2.6,7.2,18.8,13.4,1.9)|(R(8,3.4,8,6,1.7)-R(9.9,5.3,4.2,4,.4)),R(10,11.8,4,3.8,.7)|R(2.6,13,6.4,1.3)|R(15,13,6.4,1.3),.45)
hose=L((14,12),(16.7,12),(16.7,17.2),w=1.7)|arc(18.45,17.2,1.75,0,180,1.7)|L((20.2,17.2),(20.2,9),(17.4,5.6),w=1.7)
put('fuel',R(3.8,2.8,10.6,18.4,1.5)|R(2.4,19.4,13.4,2,.6)|hose,R(6.1,5.3,6,5,.6))
pp=(R(8.2,6.2,2.5,11.8,.5)|R(8.2,6.2,8.2,7.2,3.4))-R(10.7,8.5,3.4,2.6,1.2)
put('park',R(2.4,2.4,19.2,19.2,4.2)-R(4.5,4.5,15,15,2.4),pp)
put('food',U([R(4.2,2.6,1.6,6.6,.7),R(6.9,2.6,1.6,6.6,.7),R(9.6,2.6,1.6,6.6,.7),R(4.2,7.4,7,4,1.8),R(6.6,9.6,2.2,12,1)]),poly((15,2.6),(17.8,4),(19.4,8.4),(19.4,13.6),(15,13.6),r=.5)|R(15,12,2.3,9.6,1))
put('link',R(5,1.8,14,20.4,2.8)-R(7,4.6,10,12.8,.8),poly((9.8,7.2),(15.4,11),(9.8,14.8)))
put('tune',U([L((2.8,6),(21.2,6),w=1.7),L((2.8,12),(21.2,12),w=1.7),L((2.8,18),(21.2,18),w=1.7)])-C(8,6,3.4)-C(9.4,18,3.4)|C(8,6,2.8)|C(9.4,18,2.8),C(16,12,2.9))
put('moon',(C(11.4,12.6,9.2)-C(15.6,8.8,7.9)).buffer(-.2).buffer(.2),star(17.8,6.6,4.2))
put('video',R(2.2,4.2,19.6,15.6,3.2),poly((9.6,7.8),(16.2,12),(9.6,16.2)))
put('files',R(2.6,4,9,7,1.5)|R(2.6,6.4,18.8,14,1.8),R(5.4,10.2,13.2,1.7,.8))
teeth=U([A.rotate(R(10.1,1.9,3.8,20.2,.7),a,origin=(12,12)) for a in(0,45,90,135)])
put('settings',(soft(teeth|C(12,12,7.6),.3))-C(12,12,4.6),ring(12,12,2.6,1.7))
body=R(2.4,9.6,19.2,7.8,2.3)|(poly((5.6,10.6),(8,4.8),(16,4.8),(18.4,10.6),r=.6)-poly((8.2,9.4),(9.5,6.6),(14.5,6.6),(15.8,9.4),r=.2))|R(3.8,15,3.6,5,.8)|R(16.6,15,3.6,5,.8)
put('car',body-R(9.6,13.4,4.8,1.3,.6),R(4.4,11.7,4.2,2.3,.8)|R(15.4,11.7,4.2,2.3,.8))
put('camera',(R(2.2,6,19.6,14,2.6)|poly((7.8,7),(9.6,3.4),(14.4,3.4),(16.2,7),r=.4))-C(12,13,5.2)|C(12,13,1.7),ring(12,13,3.5,1.6),.35)
put('globe',ring(12,12,9,2)|(E(12,12,4.9,9.6)-E(12,12,3.1,8))|L((12,3),(12,21),w=1.6,flat=True),R(1.6,10.9,20.8,2.2,1),.5)
cl=soft(U([C(7.6,14.2,4.8),C(12.6,11.2,6),C(17.8,14.8,4.2),R(5.6,13,13.4,6,2)]),.3); up=A.translate(A.scale(cl,.95,.95),0,-3.6)
put('wx_cloud',A.translate(cl,-.6,1.6),(C(17.6,6.6,4.2)-A.translate(cl,-.6,1.6).buffer(.7)))
put('wx_sun',U([A.rotate(L((12,1.9),(12,4.4),w=2.1),a,origin=(12,12)) for a in range(0,360,45)]),C(12,12,5.2))
put('wx_rain',up,U([L((x,18.2),(x-1.4,21.8),w=1.9) for x in(8.2,13,17.8)]))
put('wx_storm',up,poly((13.4,12.6),(8.6,18.6),(11.6,18.6),(10.4,23.4),(16,16.6),(12.9,16.6),(14.8,12.6),r=.15),.6)
put('wx_fog',up,L((4.6,18.4),(19.4,18.4),w=1.7)|L((7.4,21.8),(16.6,21.8),w=1.7))
put('term',R(2.2,3.6,19.6,16.8,2.6),L((6.4,8.8),(10,12),(6.4,15.2),w=2)|R(11.6,14,6,1.9,.7))
bars=[(3.2,8.6),(8.3,3.4),(13.4,11),(18.5,6)]
put('eq',U([R(x,t+3.4,2.9,20.8-t-3.4,.8) for x,t in bars]),U([R(x,t,2.9,2.4,.8) for x,t in bars]),.4)
put('mic',R(8.1,1.9,7.8,12.6,3.9)|L((12,18),(12,21),w=2,flat=True)|R(7.8,20,8.4,2,.9),arc(12,10.6,6.9,12,168,1.9))
put('store',poly((3.8,7.8),(20.2,7.8),(21.2,21.6),(2.8,21.6),r=.8)|arc(12,8.4,4.3,180,360,1.9),L((8.4,12.6),(12,16.2),(15.6,12.6),w=2.1))
put('gps',ring(12,12,7,2.1)|U([A.rotate(L((12,1.8),(12,4.6),w=2.1),a,origin=(12,12)) for a in(0,90,180,270)]),C(12,12,3.1))
put('chip',R(5,5,14,14,1.9)|U([A.rotate(U([R(x,2,1.8,4,.6) for x in(7.3,11.1,14.9)]),a,origin=(12,12)) for a in(0,90,180,270)]),R(8.8,8.8,6.4,6.4,.9))
sh=P([(12,1.8),(20.6,5),(20.6,11.4),(19.6,15.4),(16.8,19),(12,22),(7.2,19),(4.4,15.4),(3.4,11.4),(3.4,5)])
put('shield',soft(sh,.8),L((7.9,11.8),(11,14.9),(16.3,8.9),w=2.2))
put('plug',R(6.6,8.2,10.8,9.4,2)|L((12,17),(12,21.6),w=2.3),R(8.3,2.2,2.4,5.2,.6)|R(13.3,2.2,2.4,5.2,.6),.4)
put('wheel',U([ring(12,12,8.9,2.4),C(12,12,3.1),R(3.4,10.8,17.2,2.4),R(10.8,12,2.4,8.6)]),arc(12,12,8.9,250,290,2.4,True),.4)
put('jack',R(8,10.4,8,8,1.8)|L((12,18),(12,21.8),w=2.3),R(10.3,1.8,3.4,3.4,1.2)|R(10.3,6,3.4,3.6,.3),.4)
put('fan',U([A.rotate(E(14.6,6.2,3.5,4.7,24),a,origin=(12,12)) for a in(0,120,240)]).buffer(-.1),C(12,12,2.7),.7)
put('power',arc(12,12.8,8.2,-52,232,2.4),R(10.8,2,2.4,9.6,1.1))
put('search',ring(10,10,6.7,2.4),L((15.9,15.9),(20.7,20.7),w=3.1),.5)
put('clock',ring(12,12,9.1,2.2),L((12,6.8),(12,12.6),(16,14.8),w=2.1))
put('gallery',R(2.4,3.6,19.2,16.8,2.8)-poly((4.6,17.8),(9.6,11.2),(13,15),(15.4,12.6),(19.6,17.8),r=.2),C(16.2,8.2,2.1))
put('calc',R(4,2.2,16,19.6,2.5)-U([C(x,y,1.25) for x in(8.2,12,15.8) for y in(13,17.4)]),R(6.8,5,10.4,4,.8))
put('calendar',R(2.8,4,18.4,17,2.4)|R(6.6,2,2.2,4,.8)|R(15.2,2,2.2,4,.8),R(5.2,8.4,13.6,1.5,.6)|R(12.8,12.8,4.6,4.6,.9))
put('chat',R(2.4,3.2,19.2,13.8,3.8)|poly((6,14),(12.4,16),(6,22),r=.4),U([C(x,10.1,1.45) for x in(7.4,12,16.6)]))
put('mail',R(2.2,4.4,19.6,15.2,2.4),L((5.4,8),(12,13.2),(18.6,8),w=2))
put('download',L((3.6,15.6),(3.6,20.2),(20.4,20.2),(20.4,15.6),w=2.3),L((12,3),(12,14.4),w=2.3)|L((7.4,10.2),(12,14.8),(16.6,10.2),w=2.3))
put('person',C(11,8,4.6)|(E(11,21.8,8.8,7.8)&box(0,10,24,21.4)),C(19,5.4,2.5),.6)
put('cast',(R(2.2,3.8,19.6,16.4,2.4)-R(4.2,5.8,15.6,12.4,.8))-R(0,11,12.4,12),arc(2.8,19.8,3.6,-86,-4,1.9)|arc(2.8,19.8,7.8,-86,-4,1.9),.6)
put('prev',poly((20.6,3.6),(20.6,20.4),(7.4,12),r=.7),R(3,4.2,2.7,15.6,.9),.3)
put('next',poly((3.4,3.6),(3.4,20.4),(16.6,12),r=.7),R(18.3,4.2,2.7,15.6,.9),.3)
put('back',L((15.4,4.4),(7.8,12),(15.4,19.6),w=3),None)
put('disc',C(12,12,9.6),ring(12,12,11.1,.8),.35)
G['tile']=(None,None)
DOCK=['maps','music','radio','phone','sound','apps']
FREE=DOCK+['home','work','fuel','park','food','link','tune','moon','search','back','prev','next','disc','wx_sun','wx_cloud','wx_rain','wx_storm','wx_fog','power','files']
TILE=['tile','maps','music','radio','phone','sound','apps','link','tune','video','files','settings','car','camera','globe','wx_cloud','term','eq','mic','store','gps','chip','shield','plug','wheel','jack','fan','power','clock','gallery','calc','calendar','chat','mail','download','person']
if __name__=='__main__':
    from PIL import Image,ImageDraw
    n=[k for k in G if k!='tile']; W=10; s=150; im=Image.new('RGB',(W*s,((len(n)+W-1)//W)*s),(0,0,0)); d=ImageDraw.Draw(im)
    def dr(g,ox,oy,c):
        if g is None: return
        for p in (g.geoms if hasattr(g,'geoms') else [g]):
            if p.is_empty or p.geom_type!='Polygon': continue
            d.polygon([(ox+x*5+15,oy+y*5+8) for x,y in p.exterior.coords],fill=c)
            for h in p.interiors: d.polygon([(ox+x*5+15,oy+y*5+8) for x,y in h.coords],fill=(0,0,0))
    for i,k in enumerate(n): x,y=(i%W)*s,(i//W)*s; dr(G[k][0],x,y,(205,205,205)); dr(G[k][1],x,y,(255,44,48)); d.text((x+6,y+134),k,fill=(110,110,110))
    im.save('flat.png')
