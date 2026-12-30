from anim import *
c=Car(); P=np.concatenate([b['P'][b['ok']>0][::7] for b in c.b.values()])
def span(p):
    C=orbit(p['az'],p['el'],p['d'],p['t']); R=look(C,p['t']); q=(P-C)@np.asarray(R).T; x=q[:,0]/q[:,2]*p['f']+p['cx']*W; y=q[:,1]/q[:,2]*p['f']+p['cy']*H; return [int(v) for v in(np.percentile(x,.02),np.percentile(x,99.98),y.min(),y.max())]
if __name__=='__main__':
    for n,q in(('FRONT',FRONT),('REAR',REAR)): print(n,span(q))
    for w in(.25,.5,.75,1): print('park',w,span(dict(FRONT,az=FRONT['az']-13*w,el=FRONT['el']-1.6*w,d=FRONT['d']-.35*w,cx=FRONT['cx']+.006*w)), 'new',span(dict(FRONT,az=FRONT['az']-11*w,el=FRONT['el']-1.8*w,f=FRONT['f']*(1-.105*w),cx=FRONT['cx']+.004*w)))
    for u in np.linspace(0,1,17):
        k=sm5(u); print('fly',round(u,2),span(mix(FRONT,REAR,k)), 'eased', span(dict(mix(FRONT,REAR,k),f=mix(FRONT,REAR,k)['f']*(1-.19*np.sin(np.pi*min(1,max(0,(FRONT['az']-mix(FRONT,REAR,k)['az'])/108)))**1.2))))
