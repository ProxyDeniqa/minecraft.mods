"""Mix, titles and final cut of the trailer. Run after: run.sh video "" trailer  (needs /tmp/fx_v.mp4 and /tmp/fx_log.txt)"""
import os,subprocess,numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter
from scipy.io import wavfile
from scipy.signal import butter,sosfilt
R=44100;D=45.0;W=os.path.dirname(os.path.abspath(__file__))+'/../snd/';N=int(R*(D+5));fx=np.zeros(N);mu=np.zeros(N);rg=np.random.default_rng(4)
L=lambda n:wavfile.read(W+n+'.wav')[1]/32767
def put(A,y,at,g):
    k=int(at*R)
    if 0<=k<N: y=y[:N-k];A[k:k+len(y)]+=y*g
sp=lambda y,p:np.interp(np.arange(0,len(y)-1,p),np.arange(len(y)),y)
def loop(n,a,b,g,p=lambda t:np.ones_like(t)):
    t=np.arange(int((b-a)*R))/R;y=L(n);put(fx,np.interp(np.cumsum(p(t))%(len(y)-1),np.arange(len(y)),y)*g(t)*np.clip(t/.1,0,1)*np.clip((t[-1]-t)/.3,0,1),a,1)
G=dict(breath=.9,wake=.75,roar=1.1,screech=.65,charge=.8,fire=1.1,surge=.8,overload=1.35,emp_charge=.85,emp=1.25,growl=.7,flap=.75);last={}
for l in open('/tmp/fx_log.txt'):
    k,t=l.split()[:2];t=float(t)
    if k in('zap','shatter') and t-last.get(k,-9)<.13: continue
    last[k]=t
    if k=='step': put(fx,sp(L(f'step{rg.integers(1,4)}'),rg.uniform(.82,1)),t,.95)
    elif k in('zap','shatter'): put(fx,sp(L(f'{k}{rg.integers(1,4)}'),rg.uniform(.85,1.2)),t,.5)
    elif k=='impact': HIT=t;put(fx,L('blast'),t,1.35);put(fx,L('crumble'),t,1.1)
    elif k in G: put(fx,L(k),t,G[k])
F=19.3+.9;B=25.9;P=lambda t:np.clip(t/5.5,0,1)**1.3
loop('beam',F,B+.35,lambda t:.34+.36*P(t),lambda t:.66+.62*P(t));loop('burn',F,B,lambda t:.1+.25*P(t));loop('wind',13.4,18.8,lambda t:np.full_like(t,.55),lambda t:.9+.25*np.sin(t));loop('field',29.1,34.4,lambda t:np.full_like(t,.33));loop('dive',HIT-.95,HIT+.05,lambda t:.7*np.clip(t/.4,0,1))
# score: D minor drone, pulse from the walk on, hits on the cuts
f=lambda n:440*2**((n-69)/12)
def lp(x,c): return sosfilt(butter(2,c,'low',fs=R,output='sos'),x)
t=np.arange(int(R*D))/R;saw=lambda fr,t:2*((fr*t)%1)-1
sect=[(0,26),(6.6,26),(9.6,26),(13.4,22),(16.1,24),(18.8,26),(23.0,22),(27.6,26),(31.0,24),(35.3,21),(HIT,26),(39.6,26)]
for i,(a,n) in enumerate(sect):
    b=sect[i+1][0] if i+1<len(sect) else D;tt=np.arange(int((b-a+.4)*R))/R;e=np.clip(tt/.25,0,1)*np.clip((tt[-1]-tt)/.4,0,1)
    y=sum(saw(f(n+k)*d,tt)*g for k,g in((0,.5),(12,.4),(19,.22),(24,.2),(27 if n==26 else 28,.15)) for d in(.997,1.004));put(mu,lp(y,260+700*min(1,a/20))*e,a,.12)
beat=60/112/2
for i in range(int((D-9.6)/beat)):
    a=9.6+i*beat
    if 35.2<a<HIT or a>39.6+4: continue
    n=[s for s in sect if s[0]<=a+.01][-1][1];d=np.arange(int(.24*R))/R;acc=1 if i%4==0 else .6
    put(mu,lp(np.tanh(2*(saw(f(n+12),d)+saw(f(n+12)*1.006,d))),1500)*np.exp(-d*13)*acc,a,.17)
    if i%4==0 or i%8==3: k=np.arange(int(.35*R))/R;put(mu,np.sin(2*np.pi*(46*k+22*(1-np.exp(-k*32))/8))*np.exp(-k*9),a,.55)
    if i%8==4 and a>13.3: k=np.arange(int(.3*R))/R;put(mu,(rg.normal(size=len(k))*np.exp(-k*17)*.35+np.sin(2*np.pi*185*k)*np.exp(-k*22)),a,.3)
    if a>18.7: k=np.arange(int(.05*R))/R;put(mu,np.diff(rg.normal(size=len(k)+1))*np.exp(-k*90),a+beat/2,.05)
def boom(a,g=.8): k=np.arange(int(2.6*R))/R;put(mu,np.sin(2*np.pi*(29*k+4.5*(1-np.exp(-k*9))))*np.exp(-k*1.7)+lp(rg.normal(size=len(k)),400)*np.exp(-k*3)*.8,a,g)
for a in(7.0,9.6,13.4,18.8,27.6,39.6): boom(a,.6)
def rise(a,b): k=np.arange(int((b-a)*R))/R;x=k/k[-1];put(mu,(lp(rg.normal(size=len(k)),3000)*.5+saw(1,np.cumsum(70*2**(x*2.3))/R)*.25)*x**2.4,a,.42)
for a,b in((4.4,6.6),(11.6,13.4),(16.9,18.8),(33.2,35.3)): rise(a,b)
duck=np.abs(fx);k=int(.06*R);duck=np.convolve(duck,np.ones(k)/k,'same');mu*=1/(1+2.2*duck)
A=np.tanh((fx*.85+mu*.85)[:int(R*D)]);A[-int(1.6*R):]*=np.linspace(1,0,int(1.6*R));wavfile.write('/tmp/trailer.wav',R,(np.clip(A,-.97,.97)*32000).astype(np.int16))
# titles
FT=next(p for p in('/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf','/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf') if os.path.exists(p));X,Y=1920,1080
def title(name,lines,y,tint=(255,79,216)):
    im=Image.new('RGBA',(X,Y),(0,0,0,0));d=ImageDraw.Draw(im)
    for s,size,gap,col in lines:
        ft=ImageFont.truetype(FT,size);w=sum(ft.getlength(c)+gap for c in s)-gap;x=(X-w)/2
        for c in s: d.text((x,y),c,font=ft,fill=col+(255,));x+=ft.getlength(c)+gap
        y+=int(size*1.35)
    a=im.getchannel('A');out=Image.new('RGBA',(X,Y),(0,0,0,0))
    for r,g,c in((26,1.3,tint),(8,.9,tint),(5,.9,(10,4,24))): out=Image.alpha_composite(out,Image.merge('RGBA',[Image.new('L',(X,Y),v) for v in c]+[a.filter(ImageFilter.GaussianBlur(r)).point(lambda v:min(255,int(v*g)))]))
    Image.alpha_composite(out,im).save(name)
WH=(255,255,255);CY=(120,235,255);PK=(255,150,232)
T=[(.7,2.9,[('ОН СПИТ',54,26,WH)],880),(7.2,9.5,[('НОКС-9',190,34,WH),('КИБЕРВИВЕРНА',50,24,CY)],690),(20.4,22.5,[('ПЛАЗМЕННЫЙ ЛУЧ',58,16,WH)],875),(29.4,31.0,[('ЭЛЕКТРОШОК',58,20,WH)],875),(35.4,36.4,[('МЕТЕОР',58,26,WH)],875),(41.2,44.6,[('НОКС-9',170,34,WH),('ПРИЛЕТИТ ПО ЗВОНКУ',46,16,CY),('Minecraft 1.21.1 / NeoForge',30,4,PK)],650)]
cmd=['ffmpeg','-v','error','-y','-i','/tmp/fx_v.mp4'];fl='[0:v]scale=1920:1080:flags=lanczos,drawbox=0:0:iw:96:black:fill,drawbox=0:ih-96:iw:96:black:fill[v0]'
for i,(a,b,l,y) in enumerate(T):
    title(f'/tmp/t{i}.png',l,y);cmd+=['-loop','1','-framerate','30','-t',str(b-a),'-i',f'/tmp/t{i}.png'];fl+=f';[{i+1}:v]format=rgba,fade=in:st=0:d=0.25:alpha=1,fade=out:st={b-a-.35}:d=0.35:alpha=1,setpts=PTS+{a}/TB[t{i}];[v{i}][t{i}]overlay=eof_action=pass[v{i+1}]'
fl+=f';[v{len(T)}]fade=in:st=0:d=0.9,fade=out:st={D-.9}:d=0.9,format=yuv420p[v]'
subprocess.run(cmd+['-i','/tmp/trailer.wav','-filter_complex',fl,'-map','[v]','-map',f'{len(T)+1}:a','-c:v','libx264','-crf','19','-preset','veryfast','-c:a','aac','-b:a','192k','-t',str(D),'-movflags','+faststart','/tmp/trailer_tmp.mp4'],check=True);os.replace('/tmp/trailer_tmp.mp4','/tmp/trailer.mp4');print('/tmp/trailer.mp4')
