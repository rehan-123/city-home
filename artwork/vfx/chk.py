from join import *
LM={'front':dict(rw=(95,465),fw=(511,777),hR=(147,232),hF=(256,307),gapT=(275,256),gapC=(222,330),gapM=(217,400),gapB=(215,515),edgeT=(436,356),edgeM=(408,545),edgeB=(396,692),tip=(161,196),rimT=(502,645),rimB=(524,912),rrT=(100,372),rrB=(98,556)),
    'rear':dict(rw=(777,704),fw=(1583,523),hR=(887,310),hF=(1256,326),gapT=(1187,272),gapC=(1213,361),gapM=(1216,440),gapB=(1205,606),edgeT=(1500,316),edgeM=(1503,452),edgeB=(1481,554),tip=(718,212),rimT=(1590,447),rimB=(1578,599),rrT=(782,585),rrB=(772,826))}
if __name__=='__main__':
    o=cars()
    for n in LM['front']: a,b=at(o['front']['P'],LM['front'][n],3),at(o['rear']['P'],LM['rear'][n],3); print(f'{n:6s} front {a.round(2)}  rear {b.round(2)}  diff {(a-b).round(2)}')
