import os;ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# Synthesised cyber-dragon sounds, no samples used.
import numpy as np,os,subprocess
from scipy.signal import butter,sosfilt,lfilter
from scipy.io import wavfile
R=44100;O=ROOT+'/dragonphone/src/main/resources/assets/dragonphone/sounds/nox/';os.makedirs(O,exist_ok=True);W=ROOT+'/tools/snd/';os.makedirs(W,exist_ok=True)
rg=np.random.default_rng(7)
T=lambda s:np.arange(int(s*R))/R
def curve(t,*p): return np.interp(t/t[-1],[a for a,_ in p],[b for _,b in p])
def ph(f): return 2*np.pi*np.cumsum(f)/R
def saw(f): return 2*((np.cumsum(f)/R)%1)-1
def bp(x,a,b,o=2): return sosfilt(butter(o,[a,b],'band',fs=R,output='sos'),x)
def lp(x,a,o=2): return sosfilt(butter(o,a,'low',fs=R,output='sos'),x)
def hp(x,a): return sosfilt(butter(2,a,'high',fs=R,output='sos'),x)
def slow(n,hz): # smooth random -1..1
    k=int(n/R*hz)+3;return np.interp(np.linspace(0,k-1.01,n),np.arange(k),rg.uniform(-1,1,k))
def res(x,f,q):
    r=np.exp(-np.pi*f/q/R);return lfilter([1-r],[1,-2*r*np.cos(2*np.pi*f/R),r*r],x)
def crush(x,bits,hold): 
    y=np.repeat(x[::hold],hold)[:len(x)];s=2**bits;return lp(np.round(y*s)/s,6200)
def echo(x,d,g,n=4,tail=.5):
    y=np.concatenate([x,np.zeros(int(tail*R))])
    for i in range(1,n+1):
        k=int(d*i*R)
        if k<len(y): y[k:]+=np.pad(lp(x,5000/i),(0,len(y)-len(x)))[:len(y)-k]*g**i
    return y
def grind(t,amount,lo=1): # metal on metal: stick-slip pulses ringing inharmonic plates
    n=len(t);rate=curve(t,(0,55*lo),(.4,110*lo),(1,45*lo))*(1+.35*slow(n,18));p=(np.cumsum(rate)/R)%1
    ex=(p<.12)*rg.normal(size=n)+.12*rg.normal(size=n)
    y=sum(res(ex,f*lo,q)*g for f,q,g in((430,30,1),(1130,60,1.5),(1870,80,1.6),(2790,90,1.5),(3910,90,1.1),(5230,80,.7)))
    return y/np.abs(y).max()*amount
def screech(t,pts,amount): # tortured FM voice
    n=len(t);f=curve(t,*pts)*(1+.06*slow(n,30)+.03*np.sin(2*np.pi*31*t))
    m=np.sin(ph(f*1.414))*curve(t,(0,1),(.3,4.5),(.7,3),(1,1.5))
    y=np.sin(ph(f)+m)+.6*np.sin(ph(f*2.76)+m*.7)+.35*saw(f*.5)
    return np.tanh(1.8*y)*amount
def growl(t,a,b,amount):
    f=np.linspace(a,b,len(t))*(1+.05*slow(len(t),14));y=saw(f)+saw(f*1.503)+saw(f*.5)
    y=sum(bp(y,x*.75,x*1.3) for x in(180,520,1250))*(.65+.35*np.sin(2*np.pi*27*t));return np.tanh(2.2*y)*amount
def env(t,a,r): return np.clip(t/a,0,1)*np.clip((t[-1]-t)/r,0,1)
def glitch(x,p,size):
    y=x.copy();k=int(size*R)
    for i in range(k,len(y)-k,k):
        if rg.random()<p: y[i:i+k]=y[i-k:i]*rg.choice([1,1,.15])
    return y
S={}
t=T(2.6);a=screech(t,((0,420),(.12,1900),(.45,2500),(.7,1500),(1,260)),.5)+grind(t,.75)+1.5*growl(t,88,40,.9)+.7*np.sin(ph(curve(t,(0,70),(1,34))))
S['roar']=echo(crush(glitch(a,.16,.045),6,2)*env(t,.03,.7)*.8+a*env(t,.03,.7)*.35,.11,.38)
t=T(1.5);a=screech(t,((0,1500),(.2,3100),(1,900)),.55)+grind(t,.8,1.3)
S['screech']=echo(crush(glitch(a,.25,.03),6,2)*env(t,.01,.5)+.6*growl(t,150,80,.8)*env(t,.02,.5),.09,.35)
for k in(1,2,3): # idle chatter: servo chirps + short scrape
    t=T(1.0);y=np.zeros(len(t));at=.02
    for i in range(rg.integers(4,7)):
        d=T(rg.uniform(.04,.13));f0=rg.uniform(700,2600);f=np.linspace(f0,f0*rg.uniform(.5,1.9),len(d));q=(np.sign(np.sin(ph(f)))*.35+np.sin(ph(f*2.76))*.3)*env(d,.004,.02)
        i0=int(at*R);y[i0:i0+len(q)]+=q[:len(y)-i0];at+=len(d)/R+rg.uniform(.01,.05)
        if at>.8:break
    y+=grind(t,.4,.8)*(slow(len(t),7)>.15)*env(t,.02,.3);S[f'chatter{k}']=echo(crush(y,5,3),.07,.3,3,.3)
t=T(.75);w=bp(rg.normal(size=len(t)),120,900)*curve(t,(0,0),(.25,1),(1,0))*2.2;f=curve(t,(0,180),(.3,520),(1,140))
S['flap']=lp(w+.28*saw(f)*env(t,.05,.35)+.25*np.sin(ph(f*3.02))*env(t,.05,.3),4200)+grind(t,.16,.7)*env(t,.02,.5)
t=T(.8);f=curve(t,(0,2600),(.12,340),(1,300));a=np.tanh(2*(saw(f)+saw(f*1.007)+.7*np.sin(ph(f*.5))))*(.75+.25*np.sin(2*np.pi*50*t))+.5*bp(rg.normal(size=len(t)),2500,7000)
S['beam']=lp(a,7500)*env(t,.01,.3)*.7
t=T(.45);S['step']=np.sin(ph(curve(t,(0,120),(.2,48),(1,38))))*np.exp(-t*11)+grind(t,.45,.6)*np.exp(-t*9)+.25*saw(curve(t,(0,300),(1,900)))*env(t,.02,.2)*.4
t=T(1.1);y=np.zeros(len(t))
for i in range(9):
    d=T(.075);f=(1318,880,1760,1174,2093,988,1568,1318,2637)[i];q=np.sign(np.sin(ph(np.full(len(d),f))))*.4*env(d,.003,.02);k=int(i*.09*R);y[k:k+len(q)]+=q
S['dial']=echo(crush(y,4,3),.1,.25,3,.3)
t=T(1.8);S['boot']=echo((.5*saw(curve(t,(0,40),(.6,420),(1,900)))*env(t,.1,.3)+grind(t,.45,.8)*env(t,.05,.9)+.4*np.sin(ph(curve(t,(0,200),(.7,1600),(1,3200))))*env(t,.3,.2)),.12,.3)
t=T(1.6);S['blast']=echo(np.tanh(2.4*(np.sin(ph(curve(t,(0,160),(.15,52),(1,30))))*np.exp(-t*2.4)+lp(rg.normal(size=len(t)),900)*np.exp(-t*4)*1.6+grind(t,.6,.7)*np.exp(-t*3))),.13,.35)

# --- beam 2.0
t=T(.8);f=curve(t,(0,70),(.6,420),(.82,1500),(1,2600));a=np.tanh(1.6*(saw(f)+.8*np.sin(ph(f*2.01))+.5*saw(f*.5)))*curve(t,(0,.1),(.8,.8),(1,1))
a+=bp(rg.normal(size=len(t)),800,6000)*curve(t,(0,0),(.7,.5),(1,1.6))+grind(t,.5,1.2)*curve(t,(0,.2),(1,1));trem=.6+.4*np.sin(ph(curve(t,(0,9),(1,60))))
S['charge']=lp(a*trem,7500)*np.clip(t/.05,0,1)*np.clip((t[-1]-t)/.02,0,1)
t=T(2.2);boom=np.sin(ph(curve(t,(0,190),(.06,62),(.4,38),(1,26))))*np.exp(-t*2.1)*1.7;crack=hp(rg.normal(size=len(t)),1500)*np.exp(-t*26)*1.2
S['fire']=echo(np.tanh(2.2*(boom+crack+lp(rg.normal(size=len(t)),1400)*np.exp(-t*4)*1.3+screech(t,((0,2600),(.1,900),(.5,320),(1,120)),.6)*np.exp(-t*2.6)+growl(t,120,46,.8)*np.exp(-t*2))),.14,.35);S['fire']=lp(S['fire'],4200,1)
# seamless loop: every partial is a whole number of half-hertz, noise is shaped in the FFT domain
n=2*R;tt=np.arange(n)/R;y=np.zeros(n)
for f,g in((41,1),(55,1),(82.5,.8),(110,.7),(164.5,.45),(220,.4),(331,.25),(441.5,.2),(882,.12),(1323.5,.09)):
    y+=g*np.sin(2*np.pi*f*tt+3*np.sin(2*np.pi*(f*.5//.5*.5)*tt)*.25+.6*np.sin(2*np.pi*6.5*tt))
N=np.fft.rfft(rg.normal(size=n));fr=np.fft.rfftfreq(n,1/R);N*=(np.exp(-((np.log2(np.maximum(fr,1)/900))**2)/2.2)+.35*np.exp(-((np.log2(np.maximum(fr,1)/4200))**2)/.8));nz=np.fft.irfft(N,n);nz/=np.abs(nz).max()
y=np.tanh(1.3*y/2.2+nz*(1.1+.5*np.sin(2*np.pi*13*tt)));LOOP=y/np.abs(y).max()*.8
t=T(3.2);S['overload']=echo(np.tanh(2.8*(np.sin(ph(curve(t,(0,120),(.08,48),(1,22))))*np.exp(-t*1.25)*1.6+lp(rg.normal(size=len(t)),700)*np.exp(-t*1.8)*2+hp(rg.normal(size=len(t)),900)*np.exp(-t*9)+grind(t,.5,.5)*np.exp(-t*2))),.19,.42,5,.8);S['overload']=lp(S['overload'],2600,1)
t=T(1.5);f=curve(t,(0,900),(.4,260),(1,45));S['fade']=lp(np.tanh(1.5*(saw(f)+np.sin(ph(f*1.5))))*env(t,.01,.9)+bp(rg.normal(size=len(t)),2500,8000)*curve(t,(0,.2),(.25,1),(1,0))*.9,6500)
for k in(1,2,3): # rock splitting
    t=T(.7);y=np.zeros(len(t));at=0
    for i in range(rg.integers(5,9)):
        d=T(.16);b=(bp(rg.normal(size=len(d)),180,2600)*1.4+res(rg.normal(size=len(d)),rg.uniform(240,900),9)*6)*np.exp(-d*rg.uniform(25,60));b*=rg.uniform(.4,1);i0=int(at*R);y[i0:i0+len(b)]+=b[:len(y)-i0];at+=rg.uniform(.01,.09)
    S[f'shatter{k}']=np.tanh(1.6*y)*env(t,.001,.3)+np.sin(ph(curve(t,(0,110),(1,40))))*np.exp(-t*14)*.8

# --- 1.5.0: steps, habits, shock field, meteor
def loop(parts,noise,sec=2.,drive=1.2,shape=None): # seamless loop: whole periods + noise shaped in the FFT domain
    n=int(sec*R);tt=np.arange(n)/R;y=np.zeros(n);u=1/sec
    for f,g,wob,dep in parts: y+=g*np.sin(2*np.pi*round(f/u)*u*tt+dep*np.sin(2*np.pi*round(wob/u)*u*tt))
    N=np.fft.rfft(rg.normal(size=n));fr=np.maximum(np.fft.rfftfreq(n,1/R),1);N*=sum(g*np.exp(-(np.log2(fr/c))**2/w) for c,w,g in noise);z=np.fft.irfft(N,n);z/=np.abs(z).max()
    if shape is not None: z=z*shape(tt)
    y=np.tanh(drive*(y+z));return y/np.abs(y).max()*.85
def crackle(t,rate,sharp=60): # electric snaps: dense random clicks, each a tiny ringing burst
    y=np.zeros(len(t));k=0
    while True:
        k+=int(rg.exponential(R/rate))+1
        if k>=len(t)-1:break
        m=min(len(t)-k,int(R*rg.uniform(.002,.02)));d=np.arange(m)/R;y[k:k+m]+=rg.normal(size=m)*np.exp(-d*rg.uniform(.6,2)*sharp*8)*rg.uniform(.25,1)
    return np.tanh(2.2*y)*.7
for k in(1,2,3): # one paw: soil thud, plates settle, piston hisses out
    t=T(.75);f0=rg.uniform(88,112)
    y=1.5*np.sin(ph(curve(t,(0,f0*1.5),(.06,f0*.55),(1,30))))*np.exp(-t*10)+lp(rg.normal(size=len(t)),700)*np.exp(-t*24)*1.3
    y+=grind(t,.55,.5+.12*k)*np.exp(-t*13)*np.clip(t/.012,0,1)+bp(rg.normal(size=len(t)),2600,6500)*curve(t,(0,0),(.16,0),(.24,.34),(.7,.05),(1,0))
    for q in range(3): j=int((.012+.035*q+rg.uniform(0,.01))*R);b=res(rg.normal(size=2600)*np.exp(-np.arange(2600)/200),rg.uniform(500,1500),22);y[j:j+2600]+=b*3.2*.6**q
    S[f'step{k}']=lp(np.tanh(1.7*y),6500)
t=T(1.9);f=curve(t,(0,640),(.5,210),(1,52));S['lie']=lp(np.tanh(1.2*(saw(f)*.5+np.sin(ph(f*1.5))*.4))*env(t,.05,.7)*.6+grind(t,.32,.5)*env(t,.1,.8)+bp(rg.normal(size=len(t)),900,4200)*curve(t,(0,0),(.55,.05),(.68,.9),(1,0))+1.4*np.sin(ph(np.full(len(t),46.)))*np.exp(-((t-1.05)/.13)**2),6000)
t=T(1.9);f=curve(t,(0,48),(.55,330),(.8,760),(1,700));S['wake']=echo(np.tanh(1.3*(saw(f)*.5+np.sin(ph(f*2.01))*.35))*env(t,.1,.4)*.7+grind(t,.45,.8)*curve(t,(0,.1),(.3,1),(.7,.6),(1,0))+growl(t,55,95,.7)*env(t,.6,.5)*(t>.6),.1,.25,3,.3)
t=T(3.4);S['breath']=lp(bp(rg.normal(size=len(t)),140,1100)*(np.exp(-((t-.85)/.45)**2)*.9+np.exp(-((t-2.3)/.62)**2)*1.25)+growl(t,36,31,.75)*(np.exp(-((t-.85)/.4)**2)*.45+np.exp(-((t-2.3)/.55)**2))+.16*np.sin(ph(curve(t,(0,180),(.25,330),(.5,200),(.7,150),(1,110))))*np.exp(-((t-2.2)/.6)**2),2600)
t=T(1.7);S['growl']=echo(lp(growl(t,62,44,1)*env(t,.18,.8)*(.7+.3*np.sin(2*np.pi*11*t))+.25*grind(t,.5,.5)*env(t,.2,.7),3400),.1,.25,3,.3)
t=T(.9);S['snort']=bp(rg.normal(size=len(t)),260,3600)*(np.exp(-((t-.12)/.05)**2)*.8+np.clip((t-.2)/.03,0,1)*np.exp(-(t-.2).clip(0)*6.5)*1.7)+growl(t,95,52,.7)*np.exp(-((t-.33)/.16)**2)
t=T(1.5);m=(np.abs(np.sin(2*np.pi*5.5*t))**3);S['shake']=(grind(t,.8,1.4)*m+hp(rg.normal(size=len(t)),2800)*m*.28+sum(res(rg.normal(size=len(t))*m**3,f,50)*2.2 for f in(980,1730,2660)))*env(t,.05,.4)+growl(t,70,60,.4)*env(t,.05,.4);S['shake']=lp(S['shake'],5200)
t=T(2.4);f=curve(t,(0,150),(.35,430),(.6,360),(1,85));S['stretch']=echo(lp(np.tanh(1.6*(saw(f)*.5+np.sin(ph(f*1.5)+2*np.sin(ph(f*.5)))))*env(t,.35,.9)*.75+grind(t,.5,.45)*curve(t,(0,0),(.3,.7),(.55,1),(1,0))+growl(t,66,42,.6)*env(t,.5,.8),5200),.11,.28,3,.4)
t=T(.9);S['clang']=echo(sum(res(rg.normal(size=len(t))*np.exp(-t*90),f,q)*g for f,q,g in((310,60,9),(742,90,8),(1190,120,7),(1983,130,6),(3120,120,4)))+screech(t,((0,1700),(.3,900),(1,500)),.4)*np.exp(-t*7)+np.sin(ph(curve(t,(0,150),(1,50))))*np.exp(-t*16),.08,.25,3,.3)
t=T(.8);S['scrape']=lp(bp(rg.normal(size=len(t)),300,3400)*(.4+.6*(slow(len(t),46)>-.1))*curve(t,(0,.2),(.3,1),(.75,.6),(1,0))*1.4+grind(t,.35,.7)*env(t,.05,.4),5000)
t=T(1.0);f=curve(t,(0,60),(.5,240),(.85,900),(1,1500));S['emp_charge']=np.tanh(1.5*(saw(f)*.6+np.sin(ph(f*3.01))*.35))*curve(t,(0,.15),(1,.9))*(.6+.4*np.sign(np.sin(ph(curve(t,(0,14),(1,70))))))+crackle(t,240)*curve(t,(0,.2),(1,1.6))
t=T(2.6);S['emp']=echo(np.tanh(2.3*(1.7*np.sin(ph(curve(t,(0,230),(.05,66),(.4,36),(1,24))))*np.exp(-t*2)+hp(rg.normal(size=len(t)),1200)*np.exp(-t*20)*1.6+crackle(t,420)*np.exp(-t*1.5)*1.9+saw(curve(t,(0,1400),(.12,120),(1,58)))*np.exp(-t*2.6)*.8+lp(rg.normal(size=len(t)),1200)*np.exp(-t*4))),.15,.36);S['emp']=lp(S['emp'],7000,1)
def snaps(tt): return .22+1.1*np.clip(crackle(tt,90,3),0,1)
S['field']=loop([(50,.9,3,.7),(100,.8,6,.5),(150,.45,3,.6),(200,.4,9,.4),(300,.28,5,.8),(700,.13,7,2),(1400,.07,11,3)],[(2300,1.5,1.),(800,1.4,.45)],2.,.8,snaps)
for k in(1,2,3): t=T(.6);S[f'zap{k}']=np.tanh(2*(crackle(t,520)*np.exp(-t*7)*1.8+saw(np.full(len(t),50.*rg.integers(2,5)))*(.5+.5*np.sign(slow(len(t),60)))*np.exp(-t*8)*.8+hp(rg.normal(size=len(t)),2500)*np.exp(-t*45)));S[f'zap{k}']=lp(S[f'zap{k}'],7500)
S['dive']=loop([(62,.7,2,1.2),(93,.55,3,1),(124,.4,5,1),(410,.22,4,3),(615,.14,6,4)],[(420,1.8,1.5),(1700,1.2,.8)],2.,1.7,lambda tt:.75+.25*np.sin(2*np.pi*17*tt))
S['wind']=loop([(70,.12,1,1)],[(520,1.3,1.),(1500,.5,.35)],3.,1.,lambda tt:.7+.3*np.sin(2*np.pi*tt/3*2)*np.sin(2*np.pi*tt))
S['burn']=loop([(48,.5,3,1),(72,.35,4,1)],[(260,1.4,.9),(2600,1.6,.75),(6000,.5,.4)],2.,1.6,lambda tt:.55+.7*np.clip(crackle(tt,55,2),0,1))
t=T(3.4);y=np.zeros(len(t));at=.03
while at<2.4: # boulders one after another, rarer and rarer
    d=T(.45);b=(bp(rg.normal(size=len(d)),70,1500)*1.6+res(rg.normal(size=len(d)),rg.uniform(110,520),7)*6)*np.exp(-d*rg.uniform(9,26));k=int(at*R);b=b[:len(y)-k];y[k:k+len(b)]+=b*rg.uniform(.35,1)*(1-at/3);at+=rg.exponential(.035+.05*at)
S['crumble']=np.tanh(1.5*(y+lp(rg.normal(size=len(t)),180)*np.exp(-t*1.1)*2.4+bp(rg.normal(size=len(t)),1500,5000)*np.exp(-t*1.5)*.2))
t=T(1.3);f=curve(t,(0,110),(.25,520),(1,900));S['surge']=echo(np.tanh(1.8*(saw(f)*.5+np.sin(ph(f*1.5))*.5+growl(t,70,120,.5)))*env(t,.03,.7)+np.sin(ph(curve(t,(0,170),(1,40))))*np.exp(-t*5)*1.3+bp(rg.normal(size=len(t)),900,6000)*np.exp(-((t-.25)/.13)**2)*.8,.1,.3,3,.4)
t=T(1.1);S['hatch']=bp(rg.normal(size=len(t)),1200,6000)*curve(t,(0,1),(.18,.5),(.5,.12),(1,0))+grind(t,.4,.9)*env(t,.12,.3)*.7+np.sin(ph(curve(t,(0,130),(1,45))))*np.exp(-t*15)*1.2+.25*saw(curve(t,(0,180),(1,420)))*env(t,.15,.3)
t=T(1.0);f=curve(t,(0,120),(.2,260),(.8,330),(1,190));S['lift']=lp(np.tanh(1.3*(saw(f)*.4+np.sin(ph(f*2.01))*.4))*env(t,.1,.2)*.8+grind(t,.2,.7)*env(t,.1,.2),3800)
t=T(1.0);S['seal']=1.5*np.sin(ph(curve(t,(0,140),(.1,60),(1,34))))*np.exp(-t*9)+sum(res(rg.normal(size=len(t))*np.exp(-t*80),f,60)*7 for f in(260,610,1080))+bp(rg.normal(size=len(t)),2000,7000)*curve(t,(0,0),(.12,0),(.2,.6),(1,0))*.7+.3*np.sin(ph(np.where(t>.62,1760.,1320.)))*((t>.5)&(t<.75))
S.pop('step')
LOOPS=('field','dive','wind','burn')
import json
for n,y in S.items():
    k=int(.02*R)
    if n not in LOOPS: y=hp(y,35);y[-k:]*=np.linspace(1,0,k)
    y=y/np.abs(y).max()*.89
    wavfile.write(W+n+'.wav',R,(y*32767).astype(np.int16))
    subprocess.run(['ffmpeg','-v','error','-y','-i',W+n+'.wav','-ac','1','-c:a','libvorbis','-q:a','5','-map_metadata','-1',O+n+'.ogg'],check=True)
    Y=np.abs(np.fft.rfft(y));fr=np.fft.rfftfreq(len(y),1/R);print(f"{n:9} {len(y)/R:.2f}s rms {np.sqrt((y**2).mean()):.2f} centroid {int((Y*fr).sum()/Y.sum())}Hz")
S['beam']=0
y=LOOP;wavfile.write(W+'beam.wav',R,(y*32767).astype(np.int16));subprocess.run(['ffmpeg','-v','error','-y','-i',W+'beam.wav','-ac','1','-c:a','libvorbis','-q:a','6','-map_metadata','-1',O+'beam.ogg'],check=True)
print('loop seam',abs(y[0]-y[-1]).round(3),'typical step',np.abs(np.diff(y)).mean().round(3))
# sounds.json: attenuation_distance is how far the client hears it, the server uses the same number (NoxSounds.java)
REACH=json.load(open(ROOT+'/tools/sound_reach.json'));D={}
for n,r in REACH.items():
    files=[n] if n in S else [n+k for k in '123' if n+k in S] or sorted(f[:-4] for f in os.listdir(O) if f.startswith(n) and f[len(n)].isdigit());assert files,n
    D['nox_'+n]={'subtitle':'subtitles.dragonphone.nox_'+n,'sounds':[{'name':'dragonphone:nox/'+x,'attenuation_distance':r} for x in files]}
json.dump(D,open(ROOT+'/dragonphone/src/main/resources/assets/dragonphone/sounds.json','w'),indent=2)
