import os,sys;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

import numpy as np
from scipy.io import wavfile
R=44100;SHOW=len(sys.argv)>1 and sys.argv[1]=='show';D=27.2 if SHOW else 28.2;W=ROOT+'/tools/snd/'
A=np.zeros(int(R*(D+4)))
L=lambda n:wavfile.read(W+n+'.wav')[1]/32767
def put(y,at,g): k=int(at*R);A[k:k+len(y)]+=y[:len(A)-k]*g
def speed(y,p): return np.interp(np.arange(0,len(y)-1,p),np.arange(len(y)),y)
rg=np.random.default_rng(1);LOG=[l.split() for l in open('/tmp/fx_log.txt')]
def lp(name,a,b,g,p=lambda t,n:np.ones(n)):
    n=int((b-a)*R);t=np.arange(n)/R;y=L(name);pos=np.cumsum(p(t,n))%(len(y)-1);put(np.interp(pos,np.arange(len(y)),y)*np.broadcast_to(g(t),n)*np.clip(t/.08,0,1)*np.clip((t[-1]-t)/.3,0,1),a,1)
if SHOW:
    put(L('breath'),-0+.05,.9);put(L('wake'),2.6,.7);put(L('stretch'),4.4,.65);last=-9
    for p in LOG:
        k,t=p[0],float(p[1])
        if k=='step': put(speed(L(f'step{rg.integers(1,4)}'),rg.uniform(.88,1.08)),t,.75)
        elif k=='zap':
            if t-last>.12: last=t;put(speed(L(f'zap{rg.integers(1,4)}'),rg.uniform(.85,1.2)),t,.5)
        elif k=='impact': put(L('blast'),t,1.2);put(L('crumble'),t,1);HIT=t
        elif k=='screech': DV=t;put(L('screech'),t,.7)
        else: put(L(k),t,dict(emp_charge=.8,emp=1.2,growl=.7)[k])
    lp('field',13.8,19.3,lambda t:np.full(len(t),.33));lp('dive',DV+.45,HIT+.05,lambda t:.55*np.clip(t/.3,0,1),lambda t,n:.8+.5*np.clip(t/.3,0,1))
else:
    PRESS=2.4;FIRE=PRESS+18/20;OFF=PRESS+(18+400+28)/20
    put(L('roar'),.88,.85);put(L('charge'),PRESS,.8);put(L('fire'),FIRE,1);P=lambda t:(lambda x:x*x*(3-2*x))(np.clip(t*20/400,0,1))
    lp('beam',FIRE,OFF+.4,lambda t:.30+.34*P(t),lambda t,n:.66+.62*P(t));lp('burn',FIRE,OFF,lambda t:.10+.24*P(t),lambda t,n:1.12-.34*P(t));last=-9
    for p in LOG:
        if p[0]=='surge': put(L('surge'),float(p[1]),.75)
        if p[0]=='shatter' and float(p[1])-last>=.15: last=float(p[1]);k=P(np.array([last-FIRE]))[0];put(speed(L(f'shatter{rg.integers(1,4)}'),rg.uniform(.8,1.2)),last,.26+.3*k)
    put(L('overload'),OFF,1.25);put(L('fade'),OFF,.5);put(L('chatter2'),26.8,.35)
A=np.tanh(A[:int(R*D)]*1.05);A[-R:]*=np.linspace(1,0,R);A=np.clip(A,-.97,.97);wavfile.write(W+'beam_track.wav',R,(A*32000).astype(np.int16))
