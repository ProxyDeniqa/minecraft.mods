"""Синтез звуков: вьюга, бубенцы, мелодия Jingle Bells (1857) музыкальной шкатулкой."""
import numpy as np, subprocess, os, wave, json
SR=44100; R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"..","src/main/resources/assets/newyear/"); os.makedirs(R+"sounds",exist_ok=True)
rng=np.random.default_rng(1)
def out(n,x):
    x=x/np.abs(x).max()*.85
    with wave.open("/tmp/s.wav","wb") as w: w.setparams((1,2,SR,0,"NONE","")); w.writeframes((x*32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i","/tmp/s.wav","-c:a","libvorbis","-q:a","4",R+f"sounds/{n}.ogg"],check=True)
def t(s): return np.arange(int(SR*s))/SR
# вьюга, 8 секунд с нахлёстом краёв
T=9.0; f=np.fft.rfftfreq(int(SR*T),1/SR); x=t(T); y=np.zeros(len(x))
for fc,bw,rate,ph in((260,70,.31,0),(430,60,.23,2),(720,90,.4,4),(140,90,.17,1)):
    n=np.fft.irfft(np.fft.rfft(rng.normal(size=len(x)))*np.exp(-((f-fc)/bw)**2),len(x)); y+=n/n.std()*(.35+.65*np.sin(2*np.pi*rate*x+ph)**2)
k=SR; ramp=np.linspace(0,1,k); y[:k]=y[:k]*np.sqrt(ramp)+y[-k:]*np.sqrt(1-ramp); out("wind",y[:-k])
def bell(fr,d,parts=((1,1),(2.76,.5),(5.4,.25),(8.9,.12)),dec=5):
    q=t(d); return sum(a*np.sin(2*np.pi*fr*m*q)*np.exp(-q*dec*(1+.4*m)) for m,a in parts)
y=np.zeros(int(SR*1.3))
for i in range(4):
    for j in range(4):
        s=int(SR*(i*.24+rng.random()*.025)); b=bell(2100+rng.random()*1500,.4,dec=6)*(1 if i%2==0 else .6); y[s:s+len(b)]+=b[:len(y)-s]
out("bells",y)
N={"E":659.3,"G":784.0,"C":523.3,"D":587.3,"F":698.5}; bt=.27
tune="E1 E1 E2 E1 E1 E2 E1 G1 C1.5 D.5 E4 F1 F1 F1.5 F.5 F1 E1 E1 E.5 E.5 E1 D1 D1 E1 D2 G2 E1 E1 E2 E1 E1 E2 E1 G1 C1.5 D.5 E4 F1 F1 F1.5 F.5 F1 E1 E1 E.5 E.5 G1 G1 F1 D1 C4".split()
y=np.zeros(int(SR*(66*bt+2))); p=0
for n in tune:
    d=float(n[1:]); b=bell(N[n[0]]*2,1.6,((1,1),(2,.3),(3.01,.18),(6.3,.06)),3.2); s=int(SR*p*bt); e=min(len(y),s+len(b)); y[s:e]+=b[:e-s]
    p+=d
for i in range(int(p)):
    b=bell(3300,.15,dec=16)*.12; s=int(SR*i*bt); y[s:s+len(b)]+=b
out("jingle",y)
json.dump({"wind":{"subtitle":"subtitles.newyear.wind","sounds":["newyear:wind"]},"bells":{"subtitle":"subtitles.newyear.bells","sounds":["newyear:bells"]},"jingle":{"subtitle":"subtitles.newyear.jingle","sounds":[{"name":"newyear:jingle","stream":True}]}},open(R+"sounds.json","w"),indent=1)
