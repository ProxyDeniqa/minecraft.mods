"""NOX-9 tries to talk: eSpeak NG phrases (pip install espeakng-loader) through a broken robot throat. Then run sounds_nox.py for sounds.json."""
import ctypes,os,subprocess,numpy as np,espeakng_loader as E
from scipy.io import wavfile
from scipy.signal import butter,sosfilt,resample
O=os.path.dirname(os.path.abspath(__file__))+'/../dragonphone/src/main/resources/assets/dragonphone/sounds/nox/'
L=ctypes.CDLL(E.get_library_path());R0=L.espeak_Initialize(1,500,str(E.get_data_path()).encode(),0);buf=[]
CB=ctypes.CFUNCTYPE(ctypes.c_int,ctypes.POINTER(ctypes.c_short),ctypes.c_int,ctypes.c_void_p)
def cb(w,n,e):
    if w and n: buf.append(np.ctypeslib.as_array(w,(n,)).copy())
    return 0
keep=CB(cb);L.espeak_SetSynthCallback(keep);assert L.espeak_SetVoiceByName(b'ru')==0
def say(t,rate,pitch):
    buf.clear();L.espeak_SetParameter(1,rate,0);L.espeak_SetParameter(3,pitch,0);b=t.encode()+b'\0';L.espeak_Synth(b,len(b),0,1,0,1,None,None);L.espeak_Synchronize();return np.concatenate(buf)/32768
R=44100;rg=np.random.default_rng(3);bp=lambda x,a,b:sosfilt(butter(2,[a,b],'band',fs=R,output='sos'),x)
for i,(t,rate,p) in enumerate([('Нокс.',95,12),('При вет.',100,16),('Летим!',105,20),('Хо зя ин.',95,10),('Скууучно.',90,8),('Я... дра кон.',95,12),('Кто здесь?',110,22),('Жжечь!',95,14),('Давай ещё.',105,14)],1):
    y=say(t,rate,p);y=resample(y,int(len(y)*R/R0*1.18));y=y/np.abs(y).max();k=np.arange(len(y))/R
    ring=y*np.sin(2*np.pi*(52+6*np.sin(k*9))*k);low=np.interp(np.arange(0,len(y),.75),np.arange(len(y)),y)[:len(y)];low=np.interp(np.arange(len(y))*.72,np.arange(len(y)),y)
    c=np.repeat(y[::5],5)[:len(y)];c=np.round(c*20)/20
    e=np.convolve(np.abs(y),np.ones(900)/900,'same');z=np.tanh(2.4*(.55*y+.8*ring+.7*low*(np.arange(len(y))*.72<len(y))+.35*c))+bp(rg.normal(size=len(y)),1500,5000)*e*.5
    for g in range(rg.integers(1,3)): a=int(rg.uniform(.15,.75)*len(z));n=int(.045*R);s=z[a:a+n].copy();z=np.concatenate([z[:a+n],s,s*.7,z[a+n:]]) # заело
    z=np.concatenate([z,np.zeros(int(.35*R))])
    for d,g in((.045,.4),(.09,.22),(.15,.12)): q=int(d*R);z[q:]+=z[:-q].copy()*g
    z=bp(z,90,7500);z=z/np.abs(z).max()*.89;wavfile.write('/tmp/v.wav',R,(z*32767).astype(np.int16))
    subprocess.run(['ffmpeg','-v','error','-y','-i','/tmp/v.wav','-ac','1','-c:a','libvorbis','-q:a','5','-map_metadata','-1',O+f'talk{i}.ogg'],check=True);print(t,round(len(z)/R,2),'s')
