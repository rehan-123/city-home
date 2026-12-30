"""Splits each photo into materials: paint, glass, trim, lamps. The paint is re-shaded in the renderer; the rest keeps the photo."""
import sys; sys.path.insert(0,'/home/claude/photo')
import layers3 as L,numpy as np,cv2
from layers3 import poly,g,lum,sm
S2=2
def tophat(l,r):
    k=cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(r,r)); c=cv2.morphologyEx(l,cv2.MORPH_CLOSE,k); return c-l,c
def one(k):
    b={'front':(0,0,1540,1030),'rear':(0,0,1740,930)}[k]
    if k=='front': d=L.front(b,S2)
    else: d,_=L.rear(b,S2)
    P=d['photo']; m=d['m'][...,0]; sh=P.shape; Q=lambda *p,bl=1.2:poly(sh,list(p),bl)[...,0]
    U=lambda *a:np.clip(np.maximum.reduce(a),0,1)
    ell=lambda x,y,a,b_,bl=2:(lambda w:cv2.GaussianBlur(w,(0,0),bl*S2))(cv2.ellipse(np.zeros(sh[:2],np.float32),(int(x*S2),int(y*S2)),(int(a*S2),int(b_*S2)),0,0,360,1,-1))
    if k=='front':
        ws=Q((452,104),(600,92),(790,92),(880,108),(1005,186),(1112,290),(1062,306),(900,302),(780,322),(640,322),(545,312),(500,230)); sg=Q((146,198),(160,170),(205,120),(262,88),(330,80),(362,84),(405,128),(436,190),(448,262),(440,330),(420,300),(330,250),(278,262),(210,225))
        wiper=Q((640,312),(780,318),(900,298),(1062,300),(1112,288),(1104,300),(1060,322),(900,312),(760,330),(640,328))
        head=U(Q((634,498),(770,526),(960,564),(1014,582),(1068,686),(1040,690),(900,664),(735,614),(688,572)),Q((1378,468),(1412,500),(1414,600),(1396,614),(1384,540)))
        gr=Q((1000,580),(1110,582),(1250,574),(1340,548),(1392,500),(1396,612),(1372,664),(1290,716),(1196,744),(1120,716),(1066,688)); plate=Q((1160,788),(1388,726),(1394,802),(1160,870)); fog=Q((800,788),(930,806),(1062,836),(1040,868),(1000,896),(860,908),(772,898)); intake=Q((1146,846),(1160,872),(1392,804),(1404,770),(1428,836),(1418,850),(1290,902),(1112,944),(1108,900)); lip=Q((770,902),(1010,908),(1116,950),(1010,950),(800,926))*0
        wheels=U(ell(532,775,118,216),ell(100,478,48,126)); arch=Q((436,560),(500,545),(560,565),(610,640),(640,760),(655,930),(600,980),(430,860),(412,770),(425,640)); under=Q((60,560),(130,500),(400,700),(415,770),(440,900),(560,1000),(520,1030),(40,1030)); sill=Q((130,492),(395,698),(412,752),(300,650),(140,528)); hnd=U(Q((128,216),(165,220),(164,250),(130,246)),Q((230,286),(278,298),(276,330),(234,318))); mirU=Q((286,300),(330,318),(430,318),(432,334),(330,330),(290,318))
        glass=U(ws,sg); trim=U(gr,plate,fog,intake,wheels,arch,under,sill,wiper,mirU); sil=Q((1060,225),(1098,250),(1096,270),(1050,240)); trim=U(trim,sil); em=d['lamps']; brake=None
        kill=U(Q((1404,425),(1404,492),(1428,524),(1450,575),(1540,575),(1540,425)),Q((1090,0),(1540,0),(1540,430),(1395,440),(1240,320)))
    else:
        rg=Q((262,186),(420,120),(590,74),(764,86),(700,132),(640,166),(500,218),(380,204)); w1=Q((712,212),(800,146),(868,110),(1000,92),(1108,92),(1150,270),(990,268),(792,264)); pil=Q((1106,92),(1146,100),(1182,274),(1146,272)); w2=Q((1142,100),(1200,100),(1300,142),(1380,196),(1448,266),(1444,296),(1300,286),(1174,274))
        head=U(Q((198,330),(284,284),(330,288),(550,342),(502,390),(300,406),(212,388)),Q((74,288),(90,298),(88,338),(74,332))); plate=Q((80,304),(184,340),(172,412),(80,372)); strip=Q((76,270),(150,302),(280,318),(276,330),(150,318),(76,286)); rec=Q((186,318),(270,322),(206,336),(208,392),(180,420),(176,400),(188,342))
        wheels=U(ell(752,700,166,180),ell(1572,520,76,114)); arch=U(Q((640,560),(720,515),(800,505),(880,540),(930,620),(940,700),(900,712),(880,800),(620,860),(600,700)),Q((1512,440),(1560,408),(1610,412),(1646,460),(1650,540),(1630,600),(1500,600))); hnd=U(Q((826,296),(944,296),(946,322),(900,336),(830,320)),Q((1210,312),(1300,312),(1300,342),(1250,350),(1212,334))); bad=U(Q((96,236),(130,244),(128,284),(98,276)),Q((198,266),(268,266),(266,290),(198,290)),Q((184,414),(244,424),(242,442),(184,434))); sill=Q((920,700),(1480,556),(1500,590),(940,706))
        mir=Q((1462,232),(1500,228),(1536,250),(1534,290),(1480,296),(1462,280)); flap=Q((524,754),(612,656),(606,700),(580,792)); refl=Q((276,686),(400,690),(412,714),(290,706))
        glass=U(rg,w1,w2,pil); trim=U(plate,strip,rec,wheels,arch,sill,flap,refl*.6); em=d['lamps']; brake=d['brake']; kill=Q((0,0),(330,0),(330,60),(150,190),(84,206),(72,215),(40,300),(0,300)); mirU=mir*.0; fin=Q((626,38),(662,36),(712,58),(632,72)); trim=U(trim,fin*.0)
        hnd=U(hnd,bad)
    m=m*(1-kill); led=d['led'][...,0]; full=np.clip(P.max(2),0,1)
    # chrome letters, badges and handles: whatever is brighter than the paint around it
    l=lum(d['key'])[...,0]; base=cv2.GaussianBlur(cv2.medianBlur((np.clip(l,0,1)*255).astype(np.uint8),61).astype(np.float32)/255,(0,0),6); chrome=hnd*sm(1.35,2.3,(full+.02)/(cv2.GaussianBlur(cv2.medianBlur((full*255).astype(np.uint8),61).astype(np.float32)/255,(0,0),6)+.03))
    if k=='front': chrome=U(chrome,gr*sm(.10,.34,full)*(1-sm(.30,.6,(P[...,2]-P[...,1]))))
    head=np.clip(head,0,1); non=U(glass,trim,head,chrome); paint=np.clip(1-non,0,1)
    # panel gaps: thin lines much darker than what surrounds them
    f8=cv2.GaussianBlur(full,(0,0),.7); t,c=tophat(f8,17); gap=sm(.34,.72,t/(c+.03))*sm(.03,.08,c)*(1-sm(.10,.22,f8)); det=1-.86*gap*paint
    # a little of the photo's own large shading, without its highlights
    q=np.minimum(full,cv2.erode(cv2.GaussianBlur(full,(0,0),5),np.ones((41,41)))+.05); shd=cv2.GaussianBlur(q,(0,0),14); wt=cv2.GaussianBlur(paint,(0,0),14)+.02
    return dict(col=np.clip(d['key'],0,1),m=m,paint=paint,det=det,glass=glass,chrome=chrome,head=head,em=np.clip(em,0,4),brake=None if brake is None else np.clip(brake,0,4),wheel=wheels,arch=arch,full=full)
if __name__=='__main__':
    o=[]
    for k in('front','rear'):
        r=one(k); np.savez(f'mat_{k}.npz',**{a:(b.astype(np.float16)) for a,b in r.items() if b is not None}); z=lambda a:cv2.resize((np.clip(a,0,1)*255).astype(np.uint8),(1000,590)); c3=lambda a:cv2.cvtColor(z(a),cv2.COLOR_GRAY2BGR)
        o+= [cv2.hconcat([z(cv2.merge([r['glass'],r['paint']*r['det'],np.maximum(r['chrome'],r['head'])])*r['m'][...,None]),c3(r['det']*r['m'])])]
    cv2.imwrite('mat.jpg',cv2.vconcat(o),[1,90])
