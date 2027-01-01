"""Звуки бездны: чистый синтез. python3 tools/sounds_deep.py -> ogg и sounds.json. Приёмы из sounds_nox.py."""
import os,json,subprocess,wave;ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from scipy.signal import butter,sosfilt
R=44100;A=ROOT+'/deepwell/src/main/resources/assets/deepwell/';O=A+'sounds/';os.makedirs(O,exist_ok=True);W='/tmp/snd_deep/';os.makedirs(W,exist_ok=True)
rg=np.random.default_rng(5);T=lambda s:np.arange(int(R*s))/R;N=lambda t:rg.normal(size=len(t))
def flt(x,f,k,o=2): return sosfilt(butter(o,np.array(f)/(R/2),k,output='sos'),x)
lp=lambda x,f,o=2:flt(x,f,'low',o);hp=lambda x,f:flt(x,f,'high');bp=lambda x,a,b:flt(x,[a,b],'band')
def ph(f): return 2*np.pi*np.cumsum(f)/R
def cv(t,*p): return np.interp(t/t[-1],[a for a,_ in p],[b for _,b in p])
def env(t,a,b): return np.clip(t/a,0,1)*np.clip((t[-1]-t)/b,0,1)
def slow(n,f): return np.interp(np.arange(n)/R*f,np.arange(int(n/R*f)+3),rg.uniform(-1,1,int(n/R*f)+3))
def throat(t,f,forms,rough=.3): # гортань: пульсы, шум и форманты
    f=f*(1+.05*slow(len(t),18));s=(ph(f)/(2*np.pi))%1;x=(1-2*s)*(1+rough*slow(len(t),70))+N(t)*rough*.7
    return sum(bp(x,a*.8,a*1.25)*g for a,g in forms)
def echo(x,d,k,n=4): 
    y=np.concatenate([x,np.zeros(int(R*d*n))]);b=x
    for i in range(1,n+1): b=lp(b,2600/i);j=int(R*d*i);y[j:j+len(b)]+=b*k**i
    return y
def loop(x,f=.6): # хвост вплетён в начало: шва не слышно
    n=int(R*f);w=np.linspace(0,1,n);y=x[:-n].copy();y[:n]=y[:n]*np.sqrt(w)+x[-n:]*np.sqrt(1-w);return y
S={}
for k in(1,2,3): t=T(.28);S[f'paw{k}']=np.sin(ph(cv(t,(0,rg.uniform(130,170)),(.3,60),(1,45))))*np.exp(-t*24)+lp(N(t),1400)*np.exp(-t*45)*.6+bp(N(t),2500,6000)*np.exp(-((t-.05)/.02)**2)*.12
for k in(1,2,3):
    t=T(.45);x=0
    for _ in range(9): a=rg.uniform(0,.26);x=x+bp(N(t),rg.uniform(500,1400),rg.uniform(2200,5200))*np.exp(-(t-a).clip(0)*rg.uniform(40,110))*(t>a)*rg.uniform(.3,1)
    S[f'crunch{k}']=x+lp(N(t),500)*np.exp(-t*14)*.8
for k in(1,2): t=T(.7);S[f'grunt{k}']=throat(t,cv(t,(0,70),(.2,105),(1,58)),((320,1),(760,.6),(1900,.2)),.5)*env(t,.05,.35)
for k in(1,2): t=T(1.1);S[f'hiss{k}']=(bp(N(t),1800,7000)*(.6+.4*slow(len(t),30))+throat(t,cv(t,(0,90),(1,60)),((500,1),(1300,.5)),.9)*.6)*env(t,.09,.6)
t=T(1.);S['cry']=echo(throat(t,cv(t,(0,240),(.2,520),(.6,430),(1,250)),((900,1),(1700,.7),(3000,.3)),.35)*env(t,.03,.4),.17,.4)
for k in(1,2):
    t=T(.8);x=0
    for i in range(7): a=.02+i*(.085-.004*i);x=x+np.sin(ph(np.full(len(t),rg.uniform(1500,2100))))*np.exp(-(t-a).clip(0)*160)*(t>a)+hp(N(t),2500)*np.exp(-(t-a).clip(0)*300)*(t>a)*.6
    S[f'click{k}']=echo(x,.13,.3,3)
t=T(.35);S['snap']=hp(N(t),900)*np.exp(-t*80)*1.2+np.sin(ph(cv(t,(0,420),(.2,150),(1,70))))*np.exp(-t*26)+bp(N(t),600,1800)*np.exp(-t*30)
for k in(1,2): t=T(.5);S[f'hurt{k}']=throat(t,cv(t,(0,300),(.15,390),(1,150)),((700,1),(1500,.7),(2800,.3)),.6)*env(t,.015,.3)
t=T(1.7);S['death']=echo(throat(t,cv(t,(0,280),(.15,300),(.6,120),(1,48)),((520,1),(1150,.6),(2300,.2)),.7)*env(t,.03,.9),.16,.32)
t=T(12.6);x=sum(np.sin(ph(f*(1+.004*slow(len(t),.7)))) *g*(1+.4*slow(len(t),.4)) for f,g in((41,1),(55.4,.5),(82.3,.3),(123,.1)));S['hum']=loop(x+lp(N(t),160,3)*2.4*(1+.5*slow(len(t),.5))+bp(N(t),220,420)*.18*(1+slow(len(t),.8)))
t=T(12.6);S['breeze']=loop(bp(N(t),180,700)*(1+.6*slow(len(t),.8))+sum(bp(N(t),f,f*1.06)*g*np.clip(slow(len(t),.5)+.2,0,1) for f,g in((410,3.),(620,2.),(930,1.2))))
for k in(1,2,3): t=T(.25);f=rg.uniform(900,1500);S[f'drip{k}']=echo(np.sin(ph(cv(t,(0,f*.7),(.12,f),(1,f*1.5))))*np.exp(-t*32),.19,.42,5)
for k in(1,2): t=T(3.2);S[f'far_call{k}']=lp(echo(throat(t,cv(t,(0,110),(.3,190+40*k),(.7,150),(1,84)),((380,1),(820,.5)),.2)*env(t,.6,1.6),.34,.5,6),900)
FAR=dict(paw=20,crunch=24,grunt=28,hiss=32,cry=56,click=28,snap=28,hurt=32,death=40,hum=16,breeze=16,drip=20,far_call=48);J={}
for k,x in S.items():
    x=x/np.abs(x).max()*(.55 if k in('hum','breeze') else .85);w=wave.open(W+k+'.wav','wb');w.setnchannels(1);w.setsampwidth(2);w.setframerate(R);w.writeframes((x*32767).astype('<i2').tobytes());w.close()
    subprocess.run(['ffmpeg','-y','-v','error','-i',W+k+'.wav','-c:a','libvorbis','-q:a','3',O+k+'.ogg'],check=True)
    n=k.rstrip('0123456789');J.setdefault(n,{'subtitle':'subtitles.deepwell.'+n,'sounds':[]})['sounds'].append({'name':'deepwell:'+k,'attenuation_distance':FAR[n]})
json.dump(J,open(A+'sounds.json','w'),indent=1);print(len(S),'sounds')
