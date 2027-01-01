import os,json,subprocess,numpy as np
from scipy.signal import butter,sosfilt,lfilter
from scipy.io import wavfile
# Synthesised suit sounds, no samples used. python3 tools/sounds_suit.py
ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)));A=ROOT+'/kairossuit/src/main/resources/assets/kairossuit/';O=A+'sounds/';W='/tmp/suit_snd/'
os.makedirs(O,exist_ok=True);os.makedirs(W,exist_ok=True);R=44100;rg=np.random.default_rng(5)
T=lambda s:np.arange(int(s*R))/R
def cv(t,*p): return np.interp(t/t[-1],[a for a,_ in p],[b for _,b in p])
def ph(f): return 2*np.pi*np.cumsum(f)/R
def saw(f): return 2*((np.cumsum(f)/R)%1)-1
def flt(x,a,k,o=2): return sosfilt(butter(o,a,k,fs=R,output='sos'),x)
lp=lambda x,a:flt(x,a,'low');hp=lambda x,a:flt(x,a,'high');bp=lambda x,a,b:flt(x,[a,b],'band')
def res(x,f,q): r=np.exp(-np.pi*f/q/R);return lfilter([1-r],[1,-2*r*np.cos(2*np.pi*f/R),r*r],x)
N=lambda t:rg.normal(size=len(t))
def env(t,a,r): return np.clip(t/a,0,1)*np.clip((t[-1]-t)/r,0,1)
dec=lambda t,k:np.exp(-t*k)
def slow(n,hz): k=int(n/R*hz)+3;return np.interp(np.linspace(0,k-1.01,n),np.arange(k),rg.uniform(-1,1,k))
def sweep(x,f): # moving low-pass
    y=np.zeros_like(x);B=512
    for i in range(0,len(x),B): pass
    a=1-np.exp(-2*np.pi*np.clip(f,30,16000)/R);s=0.;q=0.
    for i in range(len(x)): s+=a[i]*(x[i]-s);q+=a[i]*(s-q);y[i]=q
    return y
def click(t0,n,f,k=90,g=1): # metal tick at t0
    y=np.zeros(n);d=T(.09);c=sum(np.sin(2*np.pi*f*m*d)*w for m,w in((1,1),(2.76,.6),(5.4,.35)))*dec(d,k)+.5*hp(N(d),3000)*dec(d,k*3);i=int(t0*R);c=c[:max(0,n-i)];y[i:i+len(c)]+=c*g;return y
def loop(x,f=.25): # seamless
    k=int(f*R);w=np.linspace(0,1,k);y=x[k:].copy();y[-k:]=y[-k:]*np.sqrt(1-w)+x[:k]*np.sqrt(w);return y
S={}
def rattle(d,rate,lo,hi,up):
    t=T(d);y=np.zeros(len(t));x=0
    while x<d-.1:
        k=x/d if up else 1-x/d;y+=click(x,len(t),rg.uniform(lo,hi)*(.7+.8*k),rg.uniform(70,160),.12+.22*k*rg.random());x+=rg.exponential(1/(rate*(.35+1.3*k)))
    return y
t=T(2.15);f=cv(t,(0,90),(.8,420),(1,520));S['assemble']=rattle(2.15,46,1500,5200,True)*1.1+.16*lp(saw(f)+saw(f*1.006)+saw(f*1.5),1800)*env(t,.3,.12)+.22*bp(N(t),2500,8000)*cv(t,(0,.1),(.8,.8),(1,0))*(.6+.4*slow(len(t),14))
t=T(1.0);y=np.sin(ph(cv(t,(0,150),(.12,58),(1,40))))*dec(t,7)*1.1+hp(N(t),1800)*dec(t,34)*.5+.5*bp(N(t),900,6000)*np.clip(t/.08,0,1)*dec(t,5)*.7
for a,f in((0,900),(.035,1300),(.075,700)): y+=click(a,len(t),f,40,.6)
S['lock']=y+.18*np.sin(ph(np.full(len(t),1046.)))*dec(t,5)+.12*np.sin(ph(np.full(len(t),1568.)))*dec(t,6)
t=T(1.6);f=cv(t,(0,480),(1,70));S['dissolve']=rattle(1.6,44,1200,4600,False)+.16*lp(saw(f)+saw(f*1.5),1500)*env(t,.02,.8)+.22*bp(N(t),1500,7000)*cv(t,(0,.8),(1,0))
t=T(.75);f=cv(t,(0,1500),(.06,420),(.3,120),(1,60));S['pulse']=np.tanh(2.4*(np.sin(ph(f)+1.6*np.sin(ph(f*1.5))*dec(t,12))*dec(t,6)))*.9+hp(N(t),900)*dec(t,22)*.8+np.sin(ph(cv(t,(0,110),(1,38))))*dec(t,8)*.9+.25*bp(N(t),300,2500)*dec(t,5)
t=T(.85);f=cv(t,(0,170),(1,1150));S['charge']=(.35*lp(saw(f)+saw(f*1.01)+np.sin(ph(f*2)),5200)*(.6+.4*np.sin(ph(cv(t,(0,9),(1,42)))))+.25*bp(N(t),2000,9000)*(t/t[-1])**2)*env(t,.1,.03)
t=T(1.1);f=cv(t,(0,2200),(.08,300),(1,110));S['ignite']=np.tanh(2*(saw(f)*.6+np.sin(ph(f*.5)))*dec(t,4))*.7+hp(N(t),600)*dec(t,10)*.8+np.sin(ph(cv(t,(0,90),(1,32))))*dec(t,4)
t=T(2.45);n=len(t);base=np.tanh(1.6*(saw(np.full(n,110.))+saw(np.full(n,110.9))+.8*saw(np.full(n,220.7))))*.35;S['beam']=loop(lp(base,3800)*(.8+.2*np.sin(2*np.pi*20*t))+.22*bp(N(t),2200,9000)*(.7+.3*slow(n,26))+.35*np.sin(ph(np.full(n,55.)))+.10*np.sin(ph(1760*(1+.004*slow(n,20)))))
t=T(.8);y=.3*sum(np.sin(ph(np.full(len(t),f)))*np.clip((t-d)/.01,0,1)*np.exp(-np.clip(t-d,0,9)*6) for f,d in((523,0),(784,.05),(1046,.1),(1568,.15)))+.35*bp(N(t),1500,7000)*cv(t,(0,0),(.25,1),(1,0))
for i in range(9): y+=click(.03+i*.028,len(t),1800+190*i,110,.28)
S['shield_on']=y+np.sin(ph(cv(t,(0,70),(.4,130),(1,120))))*env(t,.02,.5)*.35
t=T(2.45);n=len(t);S['shield']=loop(sum(np.sin(ph(np.full(n,f)))*g*(.75+.25*np.sin(2*np.pi*m*t)) for f,g,m in((130.6,.4,1.8),(196,.3,2.7),(523.3,.10,4.1),(784.4,.07,5.3)))+.08*bp(N(t),3000,9000)*(.5+.5*slow(n,12)))
for k in(1,2):
    t=T(.7);x=N(t)*dec(t,60);S[f'block{k}']=sum(res(x,f*(1+.06*k),q)*g for f,q,g in((620,40,9),(1480,70,9),(2630,90,8),(4110,90,6)))+np.sin(ph(cv(t,(0,210-30*k),(.2,80),(1,50))))*dec(t,10)*.9+.25*np.sin(ph(np.full(len(t),1175.*k**.3)))*dec(t,7)
t=T(1.6);f=cv(t,(0,900),(.05,160),(1,40));S['release']=np.tanh(2.6*np.sin(ph(f))*dec(t,3))*.9+lp(N(t),2600)*dec(t,4)*1.1+hp(N(t),2000)*dec(t,14)*.6+.2*np.sin(ph(cv(t,(0,1568),(1,784))))*dec(t,4)
def buzz(t,g=1):
    n=len(t);y=0
    for i in range(16): f=rg.uniform(150,330)*(1+.05*slow(n,9)+.02*np.sin(2*np.pi*rg.uniform(5,9)*t));y=y+saw(f)*(.4+.6*np.clip(slow(n,3)+.4,0,1))
    y=y/8;return g*(bp(y,350,3200)*.8+.35*bp(y*N(t),3000,9000)*.6+.12*np.sin(ph(np.full(n,2349.)*(1+.01*slow(n,14)))))
t=T(1.0);S['swarm_on']=buzz(t,.9)*cv(t,(0,0),(.3,1),(1,0))+rattle(1.0,60,2200,6500,False)*.8+.4*bp(N(t),900,5000)*cv(t,(0,1),(.4,.4),(1,0))
S['swarm']=loop(buzz(T(3.0)))
t=T(3.0);n=len(t);S['thrust']=loop(lp(N(t),900)*1.0*(.85+.15*slow(n,16))+.45*bp(N(t),1200,5000)*(.8+.2*slow(n,24))+.22*lp(saw(np.full(n,82.))+saw(np.full(n,83.1)),900)+.05*np.sin(ph(np.full(n,1244.)*(1+.003*slow(n,8)))))
t=T(1.5);S['launch']=lp(N(t),3500)*cv(t,(0,1),(.15,.8),(1,0))*1.1+np.sin(ph(cv(t,(0,150),(.2,60),(1,38))))*dec(t,3)*1.0+hp(N(t),2500)*dec(t,7)*.4+.18*lp(saw(cv(t,(0,120),(.5,480),(1,620))),2500)*env(t,.05,.7)
t=T(1.9);S['boost']=hp(N(t),700)*dec(t,16)*1.2+np.sin(ph(cv(t,(0,170),(.12,52),(1,34))))*dec(t,4)*1.3+lp(N(t),1600)*np.clip((t-.03)/.05,0,1)*dec(t,2.4)*1.1+.2*bp(N(t),2000,7000)*cv(t,(0,0),(.2,1),(1,0))
t=T(1.7);S['dive']=.28*lp(saw(cv(t,(0,300),(.2,700),(1,1500)))+saw(cv(t,(0,303),(.2,706),(1,1512))),4200)*env(t,.05,.25)+.7*bp(N(t),500,4000)*cv(t,(0,.1),(1,1))*env(t,.05,.12)
t=T(2.6);y=np.sin(ph(cv(t,(0,130),(.08,46),(1,24))))*dec(t,2.6)*1.6+lp(N(t),1500)*dec(t,3.2)*1.3+hp(N(t),1500)*dec(t,18)*.8
for i in range(26): y+=click(.12+rg.exponential(.35),len(t),rg.uniform(180,700),30,.16*rg.random())
S['slam']=np.tanh(1.5*y)+.12*np.sin(ph(np.full(len(t),392.)))*dec(t,3)
t=T(.7);f=cv(t,(0,520),(.5,220),(1,90));S['empty']=.6*lp(np.sign(np.sin(ph(f))),2200)*env(t,.005,.35)*(np.sin(2*np.pi*11*t)>-.2)
t=T(.8);S['blade_on']=rattle(.8,60,2600,7000,True)*.7+.3*np.sin(ph(cv(t,(0,700),(.6,2100),(1,2093))))*env(t,.15,.35)+.25*bp(N(t),3000,9000)*cv(t,(0,0),(.6,1),(1,0))
def cutw(d,f0,f1,b): t=T(d);return bp(N(t),900,8000)*np.clip(t/.03,0,1)*dec(t,9)*1.2+.4*np.sin(ph(cv(t,(0,f0),(.25,f1),(1,f1*.6)))+1.5*np.sin(ph(cv(t,(0,f0*2.7),(1,f1)))))*dec(t,6)+b*np.sin(ph(cv(t,(0,160),(.2,60),(1,40))))*dec(t,8)
S['slash']=cutw(.55,2900,900,.4);S['slash_big']=cutw(.95,2200,420,1.1)
t=T(.5);S['dash']=bp(N(t),400,6000)*np.clip(t/.02,0,1)*dec(t,9)+.35*np.sin(ph(cv(t,(0,240),(.3,900),(1,300))))*dec(t,9)+.5*np.sin(ph(cv(t,(0,120),(1,45))))*dec(t,12)
t=T(3.1);f=cv(t,(0,70),(.3,110),(1,880));S['nova_charge']=.4*lp(saw(f)+saw(f*1.007)+saw(f*1.5),5000)*(.6+.4*np.sin(ph(cv(t,(0,4),(1,34)))))*env(t,.5,.02)+.45*bp(N(t),1200,9000)*(t/t[-1])**2.5+.5*np.sin(ph(np.full(len(t),41.)))*env(t,.6,.02)
t=T(4.6);y=np.sin(ph(cv(t,(0,150),(.05,44),(1,20))))*dec(t,1.3)*1.8+lp(N(t),1300)*dec(t,1.7)*1.5+hp(N(t),1800)*dec(t,9)*1.0+.22*sum(np.sin(ph(np.full(len(t),f)))*dec(t,1.4) for f in(261.6,392,523.3,1046.5))
S['nova']=np.tanh(1.5*y)
REACH=json.loads(json.dumps(dict(assemble=40,lock=40,dissolve=40,pulse=80,charge=48,ignite=96,beam=72,shield_on=48,shield=32,block=56,release=96,swarm_on=48,swarm=40,thrust=56,launch=80,boost=96,dive=64,slam=128,empty=32,blade_on=40,slash=64,slash_big=80,dash=48,nova_charge=128,nova=256)))
LOOPS=('beam','shield','swarm','thrust')
for n,y in S.items():
    y=np.asarray(y,float);y=hp(y,24) if n not in LOOPS else y;y=y/np.abs(y).max()*(.62 if n in LOOPS else .88)
    if n not in LOOPS: k=int(.012*R);y[-k:]*=np.linspace(1,0,k)
    wavfile.write(W+n+'.wav',R,(y*32767).astype('i2'));subprocess.run(['ffmpeg','-v','error','-y','-i',W+n+'.wav','-ac','1','-c:a','libvorbis','-q:a','4',O+n+'.ogg'],check=True)
J={n:dict(subtitle=f'subtitles.kairossuit.{n}',sounds=[dict(name=f'kairossuit:{m}',attenuation_distance=r) for m in([n] if n!='block' else ['block1','block2'])]) for n,r in REACH.items()}
json.dump(J,open(A+'sounds.json','w'),indent=2);print(len(S),'sounds')
