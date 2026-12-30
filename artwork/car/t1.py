import sys; sys.path.insert(0,'/home/claude/car'); from car import *; import car, time
M=build(); setup(32)
area('top',(0.0,0.5,3.6),(0,0,.6),6.5,.5,210); area('rim',(-5,3.0,1.9),(0,0,.8),.6,3.5,230); area('side',(0.8,-5.5,1.6),(0,0,.6),7,.22,130); area('front',(6.5,2.6,1.7),(1.8,0,.5),.35,3,90)
emit(M['drl'],5); emit(M['head'],7); emit(M['tail'],3); emit(M['tail2'],.8)
t=time.time(); c=cam((6.9,-3.9,1.05),(0.12,0.05,.60),66,960,540); shoot('/home/claude/car/f.png'); print('front',time.time()-t)
c=cam((-7.4,-2.6,1.45),(-0.1,0,.62),70,960,540); shoot('/home/claude/car/r.png'); print('rear',time.time()-t)
