"""Звуки робота: чистый синтез. python3 tools/sounds_mech.py -> ogg и sounds.json. Приёмы взяты из sounds_nox.py."""
import os,re,json,sys;ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src=open(ROOT+'/tools/sounds_nox.py').read();import numpy as np,subprocess
head=src[:src.index('S={}')];exec(head[:head.index('R=44100')]+'R=44100\n'+head[head.index('rg='):])
exec(src[src.index('def loop('):src.index('for k in',src.index('def crackle('))])
O=ROOT+'/mechforge/src/main/resources/assets/mechforge/sounds/mech/';os.makedirs(O,exist_ok=True);W='/tmp/snd_mech/';os.makedirs(W,exist_ok=True)
rg=np.random.default_rng(21);N=lambda t:rg.normal(size=len(t));S={}
def ring(t,parts,decay=80): return sum(res(N(t)*np.exp(-t*decay),f,q)*g for f,q,g in parts)
def thud(t,a,b,c,d): return np.sin(ph(curve(t,(0,a),(.12,b),(1,c))))*np.exp(-t*d)
def servo(t,a,b,c,g=.5): f=curve(t,(0,a),(.4,b),(1,c));return lp(np.tanh(1.3*(saw(f)*.35+np.sin(ph(f*2.01))*.4+np.sin(ph(f*3.02))*.12)),3600)*env(t,.05,.12)*g
for k in(1,2,3): # тяжёлая ступня: удар, лязг пластин, осыпь
    t=T(.75);S[f'step{k}']=np.tanh(1.8*(1.6*thud(t,rg.uniform(120,150),46,30,8)+ring(t,((rg.uniform(170,230),14,6),(rg.uniform(480,560),26,4),(rg.uniform(900,1150),40,2.2)),60)+lp(N(t),900)*np.exp(-t*20)*1.2+bp(N(t),900,3600)*np.exp(-((t-.16)/.09)**2)*.16))
for k in(1,2,3): t=T(rg.uniform(.35,.55));a=rg.uniform(170,260);S[f'servo{k}']=servo(t,a,a*rg.uniform(1.3,1.9),a*rg.uniform(.8,1.2),.8)+grind(t,.08,.8)*env(t,.05,.1)
t=T(.8);S['jump']=echo(np.tanh(1.6*(servo(t,120,520,300,1.1)+bp(N(t),500,5200)*np.exp(-((t-.1)/.1)**2)*.9+1.2*thud(t,90,60,34,7))),.07,.2,3,.3)
t=T(1.9);S['land']=echo(np.tanh(2.1*(2*thud(t,150,50,24,3.4)+ring(t,((140,14,9),(330,22,6),(710,34,3)),40)+lp(N(t),1300)*np.exp(-t*7)*1.5+bp(N(t),700,3600)*curve(t,(0,.1),(.12,.55),(1,0))*.55)),.13,.28,4,.6)
for k in(1,2): t=T(.55);S[f'swing{k}']=bp(N(t),180,1500)*np.exp(-((t-.24)/.11)**2)*1.5+servo(t,150,410,170,.75)
for k in(1,2): t=T(.5);c=curve(t,(0,900),(.45,3400),(1,1200));S[f'slash{k}']=(res(N(t),2300,3)*.0+bp(N(t),1100,6500)*np.exp(-((t-.23)/.07)**2)*1.3+np.sin(ph(c))*np.exp(-((t-.24)/.09)**2)*.22+servo(t,190,480,230,.4))
for k in(1,2,3): t=T(1.);S[f'hit{k}']=echo(np.tanh(2.2*(1.9*thud(t,190,58,34,9)+ring(t,((rg.uniform(210,270),24,8),(rg.uniform(610,740),46,6),(rg.uniform(1300,1600),70,3.4),(2650,80,1.6)),45)+lp(N(t),2600)*np.exp(-t*26)*1.3)),.08,.24,3,.4)
for k in(1,2): t=T(.8);S[f'cut{k}']=echo(ring(t,((rg.uniform(1250,1450),130,5),(rg.uniform(2500,2900),160,5),(4100,150,3),(610,60,3)),50)+bp(N(t),2200,8000)*np.exp(-t*16)*.9+.8*thud(t,140,70,50,16),.06,.2,3,.3)
S['drill']=loop([(96,.5,6,.6),(192,.34,9,.5),(384,.16,7,1),(768,.09,11,1.4)],[(1500,1.1,.55),(4200,.8,.3)],1.5,1.7,lambda x:.7+.3*np.sin(2*np.pi*24*x))
for k in(1,2,3): t=T(.5);S[f'grind{k}']=lp(grind(t,.9,rg.uniform(.7,1.1))*env(t,.02,.2)+bp(N(t),300,4200)*(.4+.6*(slow(len(t),50)>-.1))*env(t,.02,.22)*.9+thud(t,110,60,44,9)*.6,6500)
t=T(1.1);S['dock']=echo(np.tanh(1.9*(1.4*thud(t,130,56,36,10)+ring(t,((260,40,8),(690,70,6),(1240,90,3)),55)+bp(N(t),1500,7000)*curve(t,(0,0),(.12,.0),(.2,.5),(1,0))*.6)),.09,.25,3,.4)
for k in(1,2,3): t=T(.5);S[f'weld{k}']=(crackle(t,430)*1.3+saw(np.full(len(t),100.))*.12*(slow(len(t),40)>-.3))*env(t,.01,.12)
t=T(1.7);f=curve(t,(0,46),(.35,150),(.7,330),(1,440));S['boot']=np.tanh(1.3*(saw(f)*.28+np.sin(ph(f*2))*.4))*env(t,.2,.5)+sum(np.sin(ph(np.full(len(t),h)))*np.clip((t-a)/.01,0,1)*np.exp(-(t-a).clip(0)*7)*.42 for h,a in((523.,.75),(784.,.92),(1046.,1.09)))
t=T(1.5);f=curve(t,(0,420),(.5,170),(1,40));S['sleep']=np.tanh(1.2*(saw(f)*.25+np.sin(ph(f*2))*.4))*env(t,.03,.7)+bp(N(t),1500,6000)*curve(t,(0,0),(.5,.05),(.6,.35),(1,0))*.5
t=T(2.4);S['break']=echo(np.tanh(2.1*(1.8*thud(t,170,48,26,3)+ring(t,((190,16,8),(430,30,6),(980,50,4)),30)+crackle(t,260)*np.exp(-t*1.6)*1.3+saw(curve(t,(0,620),(.5,150),(1,36)))*np.exp(-t*1.7)*.4+lp(N(t),1500)*np.exp(-t*5))),.14,.32,4,.7)
for k in(1,2): t=T(.55);S[f'repair{k}']=ring(t,((rg.uniform(1500,1750),120,6),(rg.uniform(3000,3400),130,3),(720,60,3)),60)+crackle(t,240)*np.exp(-t*8)*.6
t=T(1.2);S['hatch']=bp(N(t),1200,6000)*curve(t,(0,1),(.18,.5),(.5,.1),(1,0))+servo(t,110,240,150,.9)+thud(t,130,60,45,14)
t=T(1.15);S['lift']=servo(t,95,210,130,1.1)+grind(t,.12,.7)*env(t,.1,.2)+ring(t,((420,50,3),(980,60,1.5)),70)*.5
t=T(1.1);S['seal']=1.5*thud(t,140,60,34,9)+ring(t,((230,50,7),(590,60,6),(1010,70,3)),80)+bp(N(t),2000,7000)*curve(t,(0,0),(.12,0),(.2,.6),(1,0))*.7+.28*np.sin(ph(np.where(t>.66,1318.,988.)))*((t>.52)&(t<.8))
t=T(2.3);S['voice_dragon']=echo(np.tanh(2*(growl(t,120,58,1.1)+screech(t,((0,300),(.15,980),(.5,1250),(1,200)),.42)+grind(t,.3,.8)))*env(t,.05,.7),.12,.36)
t=T(2.4);f=curve(t,(0,104),(.08,110),(.85,110),(1,98))*(1+.004*np.sin(2*np.pi*5*t));S['voice_knight']=echo(lp(np.tanh(1.8*sum(saw(f*k)*g for k,g in((1,.5),(1.4983,.38),(2,.3),(2.996,.14)))),2600)*env(t,.09,.6)+.4*thud(t,90,60,50,5),.16,.36)
t=T(2.);S['voice_cyclops']=echo(sum(np.sin(ph(np.full(len(t),h)))*np.clip((t-a)/.006,0,1)*np.exp(-(t-a).clip(0)*4.2)*g for h,a,g in((740.,0,.7),(1480.,0,.2),(554.,.5,.6),(1108.,.5,.16)))+servo(t,80,130,70,.35),.24,.45,5,1.)
# ---- этап 2: луч, лазер, электрошок, крылья, хвост
t=T(1.0);f=curve(t,(0,54),(.5,190),(.85,760),(1,1500));S['beam_charge']=lp((np.tanh(1.5*(saw(f)+.7*np.sin(ph(f*2.01))))*curve(t,(0,.1),(.8,.7),(1,1))+bp(N(t),700,5200)*curve(t,(0,0),(.7,.4),(1,1.3))+grind(t,.4,1.1)*curve(t,(0,.2),(1,1)))*(.6+.4*np.sin(ph(curve(t,(0,8),(1,54))))),7000)*np.clip(t/.04,0,1)
t=T(2.);S['beam_fire']=echo(np.tanh(2.2*(1.7*thud(t,190,60,28,2.2)+hp(N(t),1500)*np.exp(-t*26)*1.1+lp(N(t),1400)*np.exp(-t*4)*1.3+screech(t,((0,2300),(.1,820),(.5,300),(1,110)),.5)*np.exp(-t*2.8))),.13,.33);S['beam_fire']=lp(S['beam_fire'],4600,1)
S['beam']=loop([(44,1,3,.8),(66,.8,4,.6),(88,.6,6.5,.6),(132,.45,6.5,.6),(264,.25,5,1),(528,.12,9,1.4)],[(850,2.,1.1),(3900,.8,.4)],2.,1.3,lambda x:.8+.35*np.sin(2*np.pi*13*x))
t=T(1.3);f=curve(t,(0,840),(.4,240),(1,46));S['beam_fade']=lp(np.tanh(1.5*(saw(f)+np.sin(ph(f*1.5))))*env(t,.01,.8)+bp(N(t),2400,7600)*curve(t,(0,.2),(.25,.9),(1,0)),6200)
t=T(1.1);f=curve(t,(0,3400),(.06,1500),(.3,980),(1,880));S['laser_fire']=echo(np.tanh(1.7*(np.sin(ph(f)+1.6*np.sin(ph(f*1.5)))*.7+saw(f*.25)*.35)*np.exp(-t*2.6)+hp(N(t),3000)*np.exp(-t*40)+.9*thud(t,150,70,44,10)),.08,.26,3,.4)
S['laser']=loop([(220,.6,7,.8),(330,.4,5,.6),(880,.3,11,1.2),(1320,.16,13,1.6),(110,.4,3,.4)],[(4200,.9,.5),(1400,1.1,.35)],2.,1.1,lambda x:.7+.3*np.sin(2*np.pi*27*x))
t=T(1.2);f=curve(t,(0,100),(.25,480),(1,860));S['surge']=echo(np.tanh(1.8*(saw(f)*.5+np.sin(ph(f*1.5))*.5+growl(t,70,120,.4)))*env(t,.03,.65)+1.2*thud(t,170,80,40,5)+bp(N(t),900,6000)*np.exp(-((t-.25)/.13)**2)*.7,.1,.3,3,.4)
for k in(1,2,3): # порода трескается: несколько сухих сколов подряд
    t=T(.7);y=np.zeros(len(t));at=0
    for i in range(rg.integers(5,9)):
        d=T(.16);b=(bp(N(d),180,2600)*1.4+res(N(d),rg.uniform(240,900),9)*6)*np.exp(-d*rg.uniform(25,60))*rg.uniform(.4,1);i0=int(at*R);y[i0:i0+len(b)]+=b[:len(y)-i0];at+=rg.uniform(.01,.09)
    S[f'shatter{k}']=np.tanh(1.6*y)*env(t,.001,.3)+.8*thud(t,110,60,40,14)
t=T(1.25);f=curve(t,(0,58),(.5,230),(.85,860),(1,1400));S['shock_charge']=np.tanh(1.5*(saw(f)*.6+np.sin(ph(f*3.01))*.35))*curve(t,(0,.15),(1,.9))*(.6+.4*np.sign(np.sin(ph(curve(t,(0,12),(1,66))))))+crackle(t,240)*curve(t,(0,.2),(1,1.6))
t=T(2.4);S['shock']=echo(np.tanh(2.3*(1.7*thud(t,230,64,26,2)+hp(N(t),1200)*np.exp(-t*20)*1.5+crackle(t,420)*np.exp(-t*1.5)*1.9+saw(curve(t,(0,1400),(.12,120),(1,58)))*np.exp(-t*2.6)*.8+lp(N(t),1200)*np.exp(-t*4))),.14,.34);S['shock']=lp(S['shock'],7000,1)
S['field']=loop([(50,.8,3,.7),(100,.7,6,.5),(200,.4,9,.4),(300,.25,5,.8),(700,.12,7,2)],[(2300,1.5,1.),(800,1.4,.45)],2.,.8,lambda x:.22+1.1*np.clip(crackle(x,90,3),0,1))
t=T(.9);S['sting']=echo(np.tanh(2*(crackle(t,560)*np.exp(-t*6)*1.8+saw(np.full(len(t),150.))*(.5+.5*np.sign(slow(len(t),60)))*np.exp(-t*8)*.8+hp(N(t),2500)*np.exp(-t*45)+1.1*thud(t,170,70,44,11))),.07,.24,3,.3)
for k in(1,2): t=T(.8);S[f'tail{k}']=bp(N(t),110,1100)*np.exp(-((t-.36)/.13)**2)*2+grind(t,.22,.7)*env(t,.04,.4)+servo(t,90,260,120,.7)*.8
t=T(1.2);S['wings_open']=echo(servo(t,130,420,240,.8)+bp(N(t),160,1500)*np.exp(-((t-.42)/.2)**2)*1.5+sum(np.where(t>a,1,0)*res(N(t)*np.exp(-(t-a).clip(0)*90)*(t>a),f,40)*5 for a,f in((.1,700),(.19,860),(.28,1010),(.37,1190),(.5,520)))+.8*np.sin(ph(np.full(len(t),62.)))*np.exp(-((t-.52)/.08)**2),.08,.22,3,.3)
t=T(1.0);S['wings_close']=servo(t,330,190,110,.8)+bp(N(t),160,1100)*np.exp(-((t-.25)/.16)**2)+sum(res(N(t)*np.exp(-(t-a).clip(0)*90)*(t>a),f,40)*5 for a,f in((.2,1100),(.3,900),(.4,720),(.52,430)))
for k in(1,2): t=T(.85);S[f'flap{k}']=lp(bp(N(t),90,900)*np.exp(-((t-.22)/.12)**2)*2.4+bp(N(t),500,2600)*np.exp(-((t-.5)/.12)**2)*.35+.5*thud(t,95,60,40,9)+servo(t,120,210,130,.22),3800)
S['wind']=loop([(70,.10,1,1)],[(480,1.3,1.),(1400,.5,.35)],3.,1.,lambda x:.7+.3*np.sin(2*np.pi*x/3*2)*np.sin(2*np.pi*x))
t=T(1.5);S['boost']=echo(np.tanh(1.9*(1.4*thud(t,140,58,30,3.2)+bp(N(t),200,2600)*np.exp(-((t-.12)/.1)**2)*1.6+lp(N(t),1500)*np.exp(-t*3.2)*.8+saw(curve(t,(0,90),(.15,420),(1,120)))*np.exp(-t*3.6)*.35)),.12,.28,3,.4)
# ---- этап 3: чип притянулся, деталь прокачана
t=T(.5);S['chip']=sum(np.sin(ph(np.full(len(t),h)))*np.clip((t-a)/.004,0,1)*np.exp(-(t-a).clip(0)*13)*g for h,a,g in((988.,0,.5),(1480.,.07,.6),(2960.,.07,.18)))+bp(N(t),2200,7000)*np.exp(-((t-.05)/.03)**2)*.5
t=T(1.9);f=curve(t,(0,70),(.35,260),(.5,700),(1,720));S['upgrade']=echo(np.tanh(1.7*((saw(f)*.4+np.sin(ph(f*1.5))*.4)*curve(t,(0,.2),(.4,1),(.5,.25),(1,0))+crackle(t,300)*curve(t,(0,.4),(.45,1.2),(.6,.2),(1,0))+sum(res(N(t)*np.exp(-(t-a).clip(0)*70)*(t>a),fr,50)*6 for a,fr in((.10,520),(.42,690),(.84,410)))+1.5*np.where(t>.84,np.sin(ph(np.full(len(t),58.)))*np.exp(-(t-.84).clip(0)*8),0)))+sum(np.sin(ph(np.full(len(t),h)))*np.clip((t-a)/.01,0,1)*np.exp(-(t-a).clip(0)*4)*.4 for h,a in((587.,.86),(880.,.94),(1174.,1.02))),.1,.26,3,.4)
# ---- этап 4: вызов, отсчёт, сигнал к бою, итог дуэли
bell=lambda t,h,a,k,g:np.sin(ph(np.full(len(t),h)))*np.clip((t-a)/.004,0,1)*np.exp(-(t-a).clip(0)*k)*g
horn=lambda t,h,a,b:lp(np.tanh(1.6*sum(saw(np.full(len(t),h*q))*w for q,w in((1,.6),(1.004,.5),(2.003,.25)))),2400)*np.clip((t-a)/.05,0,1)*np.clip((b-t)/.12,0,1)
t=T(1.3);S['duel_call']=echo(np.tanh(1.5*(horn(t,146.8,0,.34)+horn(t,220.,.38,1.05)))*.8+1.0*thud(t,120,60,40,9)+ring(t,((520,50,3),(1260,80,1.6)),50),.11,.28,3,.4)
t=T(.7);S['duel_tick']=echo(np.tanh(2*(1.6*thud(t,210,82,48,9)+ring(t,((430,60,6),(870,90,4),(1740,120,2)),60)))+bell(t,587.,0,9,.35),.09,.24,3,.4)
t=T(2.2);S['duel_go']=echo(np.tanh(1.8*(1.7*thud(t,190,60,30,3.4)+horn(t,146.8,0,1.3)*.8+horn(t,220.,.02,1.3)*.6+horn(t,293.7,.04,1.3)*.55+ring(t,((310,40,7),(640,60,5),(1320,90,3)),30)+bp(N(t),900,6000)*np.exp(-t*6)*.8)),.13,.3,4,.6)
t=T(2.8);S['duel_win']=echo(np.tanh(1.6*sum(horn(t,h,a,b)*g for h,a,b,g in((220.,0,.22,.7),(293.7,.24,.46,.7),(370.,.48,.70,.7),(440.,.72,1.9,.8),(293.7,.72,1.9,.5),(146.8,.72,1.9,.6))))+1.4*np.where(t>.72,np.sin(ph(np.full(len(t),62.)))*np.exp(-(t-.72).clip(0)*6),0)+sum(bell(t,h,a,4,.25) for h,a in((880.,.74),(1174.,.84),(1480.,.94))),.12,.28,4,.5)
# ---- 2.0, этап 1: ядра и приёмы. Новое только в конец: выше общий генератор случайных чисел
NEW=set(S)
t=T(1.5);S['ready']=echo(sum(bell(t,h,a,3.2,g) for h,a,g in((440.,0,.5),(660.,.10,.5),(880.,.20,.6),(1320.,.30,.5)))+.7*thud(t,120,70,50,8)+saw(curve(t,(0,110),(.3,440),(1,440)))*env(t,.05,1.)*.12,.1,.28,3,.5)
t=T(1.2);S['hook']=np.tanh(1.8*(1.5*thud(t,200,70,40,11)+hp(N(t),1800)*np.exp(-t*30)*.8+sum(res(N(t)*np.exp(-(t-a).clip(0)*70)*(t>a),f,45)*4 for a,f in((.08+.055*i,rg.uniform(1100,2100)) for i in range(17)))))
t=T(2.6);S['quake']=echo(np.tanh(2.2*(1.9*thud(t,120,42,22,1.8)+lp(N(t),700)*curve(t,(0,1),(.4,.8),(1,0))*2.2+bp(N(t),300,3200)*(slow(len(t),26)>.1)*np.exp(-t*1.7)*1.1+sum(res(N(t)*np.exp(-(t-a).clip(0)*22)*(t>a),f,12)*3 for a,f in((.06+.07*i,rg.uniform(160,520)) for i in range(15))))),.12,.25,4,.6)
t=T(1.5);S['siege']=echo(servo(t,90,230,70,1.2)*(t<.5)+sum(np.where(t>a,1,0)*(1.8*np.sin(ph(np.full(len(t),58.)))*np.exp(-(t-a).clip(0)*9)+res(N(t)*np.exp(-(t-a).clip(0)*50)*(t>a),340,26)*6) for a in(.38,.46,.55,.62)),.09,.24,3,.4)
t=T(1.4);f=curve(t,(0,900),(.3,300),(1,1500));S['phantom']=echo(bp(N(t),500,6000)*curve(t,(0,.1),(.3,1),(1,0))*.7+np.sin(ph(f)+2*np.sin(ph(f*.5)))*env(t,.2,.9)*.35+.5*thud(t,100,60,40,6),.13,.36,4,.6)
t=T(1.6);f=curve(t,(0,90),(.25,360),(1,300));S['guard']=echo(np.tanh(1.5*(saw(f)*.3+np.sin(ph(f*1.5))*.5+np.sin(ph(f*2.003))*.3))*env(t,.05,1.)+1.1*thud(t,150,70,45,7)+bp(N(t),1500,7000)*np.exp(-((t-.18)/.1)**2)*.7,.1,.3,3,.5)
t=T(1.0);S['rocket']=np.tanh(2*(lp(N(t),2600)*curve(t,(0,1),(.12,.8),(1,0))*1.6+bp(N(t),900,5200)*np.exp(-t*4)*.9+1.1*thud(t,170,80,60,14)))*env(t,.004,.6)
t=T(2.0);S['boom']=echo(np.tanh(2.6*(2*thud(t,170,52,24,3)+lp(N(t),1700)*np.exp(-t*5)*2+hp(N(t),1800)*np.exp(-t*34)+bp(N(t),200,1200)*np.exp(-t*2.4)*.7)),.13,.3,4,.6)
t=T(4.0);f=curve(t,(0,1900),(.25,240),(.3,70),(1,44));S['orbit']=echo(np.tanh(2*(np.sin(ph(curve(t,(0,300),(.25,1600),(1,1600))))*curve(t,(0,.1),(.24,.6),(.26,0),(1,0))+(saw(f)*.6+lp(N(t),1800)*1.5+1.4*np.sin(ph(np.full(len(t),46.))))*curve(t,(0,0),(.24,.0),(.27,1),(.75,.8),(1,0)))),.14,.3,4,.6)
t=T(2.2);S['meteor']=echo(np.tanh(2.5*(2.1*thud(t,140,44,20,2.2)+lp(N(t),1100)*np.exp(-t*3)*2+bp(N(t),500,4200)*(slow(len(t),40)>0)*np.exp(-t*2.6)+crackle(t,200)*np.exp(-t*2)*.8)),.14,.3,4,.6)
t=T(2.4);S['ice']=echo(sum(res(N(t)*np.exp(-(t-a).clip(0)*16)*(t>a),f,120)*7 for a,f in((.02+.045*i,rg.uniform(900,4200)) for i in range(26)))+bp(N(t),2600,9000)*np.exp(-t*3)*.9+1.5*thud(t,180,64,36,3.6)+hp(N(t),4000)*np.exp(-t*22),.11,.34,4,.5)
t=T(3.0);S['thunder']=echo(np.tanh(2.6*(hp(N(t),900)*np.exp(-t*24)*1.8+crackle(t,520)*np.exp(-t*5)*1.4+lp(N(t),420)*(.5+.5*slow(len(t),9).clip(-1,1))*np.exp(-t*1.2)*3.4+1.5*thud(t,110,48,24,2))),.17,.36,5,.8)
t=T(5.2);f=curve(t,(0,38),(.5,52),(.96,150),(1,150));S['hole']=lp(np.tanh(1.7*(saw(f)*.45+np.sin(ph(f*1.5))*.5+np.sin(ph(f*.5))*.6+bp(N(t),120,1400)*curve(t,(0,.1),(.6,.7),(1,1.4))))*(.72+.28*np.sin(ph(curve(t,(0,3),(1,13))))),3600)*curve(t,(0,0),(.1,.8),(.97,1),(1,0))
# ---- 2.0, этап 2: деталь оторвало, железо упало
NEW=set(S)
t=T(1.7);f=curve(t,(0,900),(.18,310),(.4,150),(1,60));S['tear']=echo(np.tanh(2.3*(1.7*thud(t,180,60,34,6)+(saw(f)*.5+np.sin(ph(f*2.76))*.5)*(slow(len(t),46)>-.2)*np.exp(-t*3.4)+ring(t,((330,60,6),(790,80,5),(1720,110,3)),26)+hp(N(t),1600)*np.exp(-t*20)*1.1+crackle(t,300)*curve(t,(0,.2),(.3,1),(1,0)))),.1,.28,4,.5)
t=T(1.1);S['clank']=echo(np.tanh(1.9*(1.3*thud(t,160,64,42,12)+ring(t,((240,40,7),(560,90,6),(1180,130,4),(2350,140,2)),50)+bp(N(t),900,4200)*np.exp(-t*24)*.8)),.07,.2,3,.3)
# ---- 2.0, этап 3: ворон, пушки, клешни, паук
NEW=set(S)
t=T(1.5);f=curve(t,(0,430),(.08,620),(.3,540),(.42,330),(.5,600),(.8,470),(1,250))*(1+.05*np.sin(2*np.pi*38*t));S['voice_raven']=echo(np.tanh(2.2*(saw(f)*.6+saw(f*.502)*.4+bp(N(t),900,3800)*.45))*curve(t,(0,0),(.05,1),(.33,.9),(.42,.02),(.5,1),(.8,.7),(1,0))*(.7+.3*np.sign(np.sin(2*np.pi*31*t)))+.3*servo(t,110,190,90),.12,.32,4,.5)
t=T(.75);f=curve(t,(0,120),(.7,680),(1,1250));S['inhale']=(np.tanh(1.4*(saw(f)*.4+np.sin(ph(f*1.503))*.5))*.7+bp(N(t),500,4200)*.8)*curve(t,(0,.05),(.85,1),(1,.2))
t=T(2.1);f=curve(t,(0,700),(.06,1650),(.3,1420),(.7,980),(1,300))*(1+.035*np.sin(2*np.pi*27*t));S['scream']=lp(echo(np.tanh(2.4*(saw(f)*.5+saw(f*1.26)*.3+saw(f*.5)*.45+bp(N(t),700,5200)*.8))*curve(t,(0,0),(.03,1),(.4,.85),(.62,.25),(1,0))*(.72+.28*np.sin(2*np.pi*43*t))+1.7*thud(t,150,55,30,3.4),.13,.34,4,.6),6200,1)
t=T(.85);f=curve(t,(0,1500),(.08,420),(.3,170),(1,80));S['cannon']=echo(np.tanh(2.2*(1.6*thud(t,210,66,36,8)+(saw(f)*.4+np.sin(ph(f*1.5))*.5)*np.exp(-t*9)+lp(N(t),2600)*np.exp(-t*18)*1.2+ring(t,((410,40,4),(930,70,2.4)),45))),.08,.24,3,.4)
t=T(.8);S['splash']=echo(np.tanh(2*(bp(N(t),700,5200)*np.exp(-t*12)*1.2+crackle(t,380)*np.exp(-t*6)*1.2+np.sin(ph(curve(t,(0,900),(.2,240),(1,90))))*np.exp(-t*9)*.7+.9*thud(t,160,70,44,12))),.07,.22,3,.3)
t=T(.55);S['snap']=np.tanh(2.1*(ring(t,((rg.uniform(760,840),60,6),(1650,110,5),(3100,140,2.4)),70)+bp(N(t),1800,7000)*np.exp(-t*42)+1.0*thud(t,190,80,50,16)+.8*np.where(t>.05,1,0)*res(N(t)*np.exp(-(t-.05).clip(0)*90)*(t>.05),1180,50)*5))
NEW=set(S)-NEW # python3 tools/sounds_mech.py new - пишет только их
REACH=dict(re.findall(r'add\("(\w+)", (\d+)\)',open(ROOT+'/mechforge/src/main/java/com/proxydeniqa/mechforge/MechSounds.java').read()));D={}
for n in('chip','duel_call','duel_tick','duel_go','duel_win'): S.pop(n,None) # убраны в 0.5.5; строки выше не удалять: собьётся случайность у остальных
for n,y in S.items():
    if sys.argv[1:]==['new'] and n not in NEW: continue
    k=int(.02*R)
    if n not in('drill','beam','laser','field','wind'): y=hp(y,32);y[-k:]*=np.linspace(1,0,k)
    if n[:3] in('cut','rep','sla','sea','doc','sti','win'): y=np.tanh(3.2*y/np.abs(y).max())
    y=y/np.abs(y).max()*.89;wavfile.write(W+n+'.wav',R,(y*32767).astype(np.int16))
    subprocess.run(['ffmpeg','-v','error','-y','-i',W+n+'.wav','-ac','1','-c:a','libvorbis','-q:a','4','-map_metadata','-1',O+n+'.ogg'],check=True)
    print(f"{n:14} {len(y)/R:.2f}s rms {np.sqrt((y**2).mean()):.2f}",end=' | ')
for n,r in REACH.items():
    files=[n] if n in S else [n+k for k in '123' if n+k in S];assert files,n
    D[n]={'subtitle':'subtitles.mechforge.'+n,'sounds':[{'name':'mechforge:mech/'+x,'attenuation_distance':int(r)} for x in files]}
json.dump(D,open(ROOT+'/mechforge/src/main/resources/assets/mechforge/sounds.json','w'),indent=2);print('\n',len(D),'событий')
