# Mixes the mod's own sounds by the log of the film.
import numpy as np,os,subprocess
from scipy.io import wavfile
H=os.path.dirname(os.path.abspath(__file__));W='/tmp/suit_snd/'
if not os.path.exists(W+'slam.wav'): subprocess.run(['python3',H+'/../sounds_suit.py'],check=True)
R=44100;L=42.6;o=np.zeros(int((L+3)*R));g=lambda n:wavfile.read(W+n+'.wav')[1]/32768
def put(n,t,v=1): x=g(n);i=int(t*R);x=x[:len(o)-i];o[i:i+len(x)]+=x*v
def hum(n,a,b,v,p=1.):
    x=g(n);k=int((b-a)*R);y=np.interp((np.arange(k)*p)%(len(x)-1),np.arange(len(x)),x);e=np.minimum(1,np.minimum(np.arange(k)/(.15*R),(k-np.arange(k))/(.2*R)));i=int(a*R);o[i:i+k]+=(y*e*v)[:len(o)-i]
e=[l.split() for l in open('/tmp/suit_log.txt')];b=0
for q in e:
    n,t=q[0],float(q[1])
    if n=='beam': put('ignite',t,.8);hum('beam',t,t+float(q[2]),.5,1.05)
    elif n=='swarm': put('swarm_on',t,.8);hum('swarm',t+.2,t+float(q[2]),.45)
    elif n=='block': b+=1;put(f'block{b%2+1}',t,.7)
    else: put(n,t,.8)
T={q[0]:float(q[1]) for q in e}
hum('thrust',T['launch'],T['boost'],.35,.95);hum('thrust',T['boost'],T['boost']+3,.55,1.2);hum('thrust',T['boost']+3,T['dive'],.25,.9);hum('shield',T['shield_on'],T['release'],.35)
o=o[:int(L*R)];o=np.tanh(o*.9);wavfile.write('/tmp/suit_track.wav',R,(o/np.abs(o).max()*.9*32767).astype('i2'))
