"""Тела и текстуры зверей бездны: python3 tools/textures/beasts.py. Текстура 256x256, 2 пикселя на единицу модели."""
import json,os,numpy as np
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))+'/deepwell/src/main/resources/assets/deepwell/'
rg=np.random.default_rng(7)
def hexc(h): return np.array([int(h[i:i+2],16) for i in(0,2,4)],float)
class Sheet:
    def __init__(s): s.p=np.zeros((256,256,3),float);s.skins={}
    def grain(s,name,u,v,w,h,ramp,glow=0,bands=0,spots=0):
        """Живая кожа: крупные пятна тона, немного зерна. ramp - цвета от тёмного к светлому."""
        W,H=w*2,h*2;g=rg.random((H//4+2,W//4+2));y,x=np.mgrid[0:H,0:W]/4.
        i,j=y.astype(int),x.astype(int);f,q=y-i,x-j
        n=(g[i,j]*(1-f)*(1-q)+g[i+1,j]*f*(1-q)+g[i,j+1]*(1-f)*q+g[i+1,j+1]*f*q)*.75+rg.random((H,W))*.25
        if bands: n=n*.6+.4*(.5+.5*np.sin(np.arange(H)[:,None]*2*np.pi/bands))
        c=np.array([hexc(z) for z in ramp]);k=np.clip((n*len(c)).astype(int),0,len(c)-1);t=c[k]
        if spots: m=rg.random((H,W))<spots;t[m]=t[m]*1.35+12
        s.p[v*2:v*2+H,u*2:u*2+W]=np.clip(t,0,255);s.skins[name]=[u,v,w,h]+([glow,0] if glow else [])
    def plate(s,name,u,v,w,h,ramp,kinds,crack=None):
        """Щиток с краями: светлая верхняя кромка, тёмная нижняя, варианты в ряд."""
        for k in range(kinds):
            s.grain('_',u+k*w,v,w,h,ramp[1:-1]);W,H=w*2,h*2;t=s.p[v*2:v*2+H,(u+k*w)*2:(u+k*w)*2+W]
            lo,hi=hexc(ramp[0]),hexc(ramp[-1])
            t[0]=hi;t[1]=t[1]*.5+hi*.5;t[-1]=lo;t[-2]=t[-2]*.6+lo*.4;t[1:,0]=t[1:,0]*.4+hi*.6;t[1:,-1]=lo
            if k: # царапины и сколы у кромок
                for _ in range(2+k):
                    x=rg.integers(2,W-4);y=rg.choice([2,3,H-4]);t[y,x:x+rg.integers(2,4)]=lo;t[y-1,x]=hi
            if crack and k==kinds-1: # жила в трещине
                x=W//2
                for y in range(3,H-3): x=int(np.clip(x+rg.integers(-1,2),3,W-4));t[y,x]=hexc(crack);t[y,x-1]=lo
        del s.skins['_'];s.skins[name]=[u,v,w,h,0,kinds]
    def save(s,name): os.makedirs(R+'textures/entity',exist_ok=True);Image.fromarray(np.dstack([s.p,np.full((256,256),255.)]).astype('uint8')).save(R+f'textures/entity/{name}.png')
def P(bone,skin,y,a,c=None,**k): return dict(bone=bone,skin=skin,y=y,a=a,**({'c':c} if c else {}),**k)
def out(name,d): os.makedirs(R+'bodies',exist_ok=True);open(R+f'bodies/{name}.json','w').write('{\n'+',\n'.join(f'  "{k}": '+('[\n    '+',\n    '.join(json.dumps(x) for x in v)+'\n  ]' if k in('pieces','legs') else json.dumps(v)) for k,v in d.items())+'\n}\n')

# ---------- Камнеед: низкий, широкий, панцирь из пяти поясов, морда-зубило
s=Sheet()
s.plate('shell',0,0,12,10,['2c2a2b','4a4745','5d5953','726c62','a39a86'],4,'f0a63c')
s.plate('rim',48,0,8,6,['2a2422','4d423a','64564a','7a6a58','b09a78'],3)
s.grain('hide',0,24,24,16,['3b302c','4a3c36','584840','66544a'],spots=.03)
s.grain('belly',24,24,20,12,['7a6656','8c7665','9b8674'],bands=6)
s.plate('beak',72,0,8,8,['3a2f28','8e7c62','a8957a','c0ae90','e6d8b6'],2)
s.grain('claw',44,24,8,8,['1f1b1c','2f292a','4a4143'])
s.grain('seam',52,24,8,8,['c06a1c','e8922e','ffc05a'],glow=.8)
s.grain('eye',60,24,4,4,['ffd27a','ffe9b0'],glow=.9)
s.grain('mouth',64,24,8,8,['4a1f22','6b2c2e'])
s.save('gnawer')
pc=[P('hips','hide',[-3.4,1.6],[-4,-4.2,4,6],[-4.6,-4.2,4.6,6],breath=True),P('hips','belly',[-4.2,-3.4],[-3.2,-3.6,3.2,5],[-3.8,-4.2,3.8,5.6])]
for z,w,h in((-2.6,5.6,3.6),(.4,5.9,4.0),(3.4,5.4,3.5)): # пояса заходят друг на друга
    pc+=[P('hips','shell',[.6,h],[-w,z-1.9,w,z+1.9],[-w*.52,z-1.5,w*.52,z+1.9],breath=True),P('hips','rim',[-2.2,.8],[w-.7,z-1.7,w+.1,z+1.7],[w-1.1,z-1.8,w+.25,z+1.8],mirror=True)]
    pc+=[P('hips','seam',[h-.5,h+.12],[-w*.4,z+1.7,w*.4,z+2.05])]
pc+=[P('hips','shell',[-1.6,2.6],[-4.4,5.2,4.4,6.8],[-2.6,4.6,2.6,6.4]),
 P('chest','hide',[-3.4,1.4],[-4,-3.6,4,.8],[-4.4,-3.2,4.4,.8]),P('chest','shell',[.4,3.7],[-5.5,-3.2,5.5,1.2],[-2.7,-2.2,2.7,1.4]),P('chest','rim',[-2.2,.6],[4.5,-3,5.5,.6],[4.3,-2.8,5.6,.7],mirror=True),
 P('chest','seam',[3.1,3.75],[-2.2,1.0,2.2,1.5]),P('chest','rim',[1.4,4.6],[-1.4,-2.4,1.4,-.4],[-.5,-1.6,.5,-.8]),
 P('neck','hide',[-2,1.4],[-2.4,-3,2.4,1],[-2,-3,2,1]),
 P('head','hide',[-1.5,1.7],[-2.6,-3.4,2.6,.8],[-2,-2.6,2,.8]),P('head','shell',[1.2,2.9],[-2.7,-3.4,2.7,1.2],[-1.5,-1.8,1.5,1.6]),
 P('head','beak',[-1.9,1.3],[-1.9,-6.4,1.9,-3],[-1.5,-4.6,1.5,-3]),P('head','beak',[-3,-1.6],[-1.5,-6.6,-.15,-5],[-1.5,-6.4,-.15,-4.6],mirror=True),
 P('head','rim',[.9,1.9],[1.4,-3.8,2.9,-1.6],[1.4,-3.2,2.5,-1.4],mirror=True),P('head','eye',[.2,.95],[2.45,-2.9,2.75,-2.1],mirror=True),
 P('jaw','hide',[-1.1,0],[-2,-3.4,2,0],[-2.2,-3.4,2.2,.2]),P('jaw','beak',[-1.2,.5],[-1.2,-5.2,1.2,-3.2],[-1,-5.4,1,-3.4]),P('jaw','mouth',[-.05,.1],[-1.4,-3.4,1.4,0]),
 P('ear_','rim',[-.4,1.4],[-.2,-.8,1.8,.5],[.3,-.4,2.3,.6]),
 P('tail','shell',[-1.5,1.7],[-2.6,-.4,2.6,3.4],[-1.7,-.2,1.7,3.2]),P('tail','rim',[.9,2.3],[-.6,.6,.6,2.4],[-.2,1.4,.2,2.5])]
for k in('fore','hind'):
    pc+=[P(k+'_upper','hide',[-1,3.6],[-1.7,-1.7,1.7,1.7],[-1.2,-1.2,1.2,1.2]),P(k+'_upper','rim',[-.8,2.6],[-1.9,-2,1.9,-1.2],[-1.4,-1.7,1.4,-1.1]),
         P(k+'_lower','hide',[-.4,3.2],[-1.3,-1.3,1.3,1.3],[-1.4,-1.4,1.4,1.4]),P(k+'_foot','hide',[0,1.1],[-1.6,-1.8,1.6,1.5],[-1.3,-1.3,1.3,1.4])]
    pc+=[P(k+'_foot','claw',[0,.8],[x-.42,-3.3,x+.42,-1.6],[x-.3,-2.2,x+.3,-1.4]) for x in(-1.1,0,1.1)]
out('gnawer',dict(stand=6.6,low=4.4,chest=-4.4,neck=[0,-.4,-3],neck_length=1.6,neck_rest=-6,jaw=[0,-1.5,-.4],ear=[2.2,1.4,-.2],tail=[0,.4,6.2],tail_bones=5,tail_length=2.9,tail_rest=-16,lunge=4.5,gape=26,stride=.42,
 legs=[dict(at=[3.9,-1.6,-5.6],upper=3.4,lower=3.3,knee=1,beat=0),dict(at=[3.9,-1.4,4],upper=3.4,lower=3.3,knee=-1,beat=1)],skins=s.skins,pieces=pc))

# ---------- Слепень: высокий, сухой, без глаз; голова - веер перепонок вокруг щели
s=Sheet()
s.grain('hide',0,0,24,20,['1d2130','252b3d','2f374b','3a445a'],spots=.012)
s.grain('dark',24,0,16,16,['12141f','191c2a','212636'])
s.plate('rib',0,24,10,6,['20263a','5d6880','76829a','8e9ab0','c2cad6'],3)
s.grain('fan',40,0,12,16,['3a3350','4b4066','5f5080'],bands=5)
s.plate('bone',32,24,8,8,['4a4c58','a4a69e','b8b8ac','cccabc','ecead8'],2)
s.grain('lure',52,0,8,8,['3cc8c0','74efe4','c8fff8'],glow=1)
s.grain('mouth',60,0,8,8,['2a0f22','43182f'])
s.save('listener')
pc=[P('hips','hide',[-3.6,1.6],[-2.2,-5.4,2.2,5.6],[-1.7,-5.4,1.7,5.2],breath=True),P('hips','dark',[1.2,2.6],[-1.2,-5.4,1.2,5.6],[-.4,-5,.4,5])]
for z in(-4.4,-2.4,-.4,1.6): pc.append(P('hips','rib',[-3.2,1.2],[1.7,z-.5,2.6,z+.5],[1.2,z-.35,2.0,z+.75],mirror=True,breath=True))
for z in(-4,-1,2,5): pc.append(P('hips','bone',[2.2,4.2],[-.4,z-.6,.4,z+.7],[-.15,z+.6,.15,z+1.2]))
pc+=[P('hips','hide',[-2.6,1.8],[-2.5,3,2.5,6.6],[-1.9,3,1.9,6.2]),
 P('chest','hide',[-5,2],[-2.4,-4.4,2.4,1],[-2.9,-4,2.9,1.2],breath=True),P('chest','rib',[-4.6,-.6],[2,-3.6,3.1,-2.4],[2.3,-3.2,3.2,-1.8],mirror=True),P('chest','rib',[-4.4,-.4],[2,-1.4,3.1,-.2],[2.3,-1,3.2,.4],mirror=True),
 P('chest','bone',[1.6,4.6],[-.5,-2.6,.5,-.8],[-.15,-.6,.15,.2]),P('chest','lure',[-3.4,-1],[-.7,-4.7,.7,-4.2],[-.5,-4.4,.5,-4]),
 P('neck','hide',[-1.8,1.6],[-1.6,-5.4,1.6,1],[-1.2,-5.4,1.2,1.2]),P('neck','bone',[1.4,2.8],[-.35,-3,.35,-1.6],[-.1,-1.8,.1,-1]),
 P('head','dark',[-1.2,2],[-1.7,-3.6,1.7,1.4],[-1.3,-2.6,1.3,1.2]),P('head','bone',[1.5,2.7],[-1.5,-3.2,1.5,1.4],[-.6,-1.6,.6,1.8]),P('head','hide',[-1.3,1.1],[-1.3,-6.6,1.3,-3.2],[-.8,-5.4,.8,-3.2]),
 P('head','bone',[-2.4,-1.2],[.55,-6.4,.95,-5.6],[.4,-6.5,1.1,-5.4],mirror=True),P('head','bone',[-1.9,-1.2],[.9,-4.9,1.2,-4.4],[.8,-5,1.3,-4.2],mirror=True),
 P('jaw','dark',[-1,0],[-1.2,-5.8,1.2,.4],[-1.4,-5.8,1.4,.6]),P('jaw','mouth',[-.02,.1],[-1,-5.6,1,0]),P('jaw','bone',[0,1],[.6,-5.6,1,-4.9],[.7,-5.5,.9,-5.1],mirror=True),
 P('ear_','fan',[-2.2,5.4],[0,-.3,1.6,.1],[1.6,-.2,5.4,.15]),P('ear_','bone',[-1.8,6.4],[-.2,-.5,.4,.3],[1.4,-.3,1.8,.2]),P('ear_','fan',[-4,-1.4],[1,-.2,3.6,.1],[0,-.3,2.4,.1]),
 P('tail','hide',[-1.2,1.2],[-1.3,-.4,1.3,3.7],[-1,-.4,1,3.7]),P('tail','bone',[1.1,2.4],[-.3,1,.3,2.2],[-.1,2.2,.1,3]),P('tail','lure',[-.5,.3],[1.0,1.2,1.4,2],mirror=True)]
for k,t in(('fore',1),('hind',1.25)):
    pc+=[P(k+'_upper','hide',[-.8,6.2],[-1.3*t,-1.5*t,1.3*t,1.5*t],[-.8,-.8,.8,.8]),P(k+'_lower','dark',[-.6,6],[-.8,-.9,.8,.9],[-.5,-.6,.5,.6]),P(k+'_lower','bone',[-.8,1.4],[-.5,.6,.5,1.4],[-.3,.5,.3,.9]),
         P(k+'_foot','dark',[0,1],[-.9,-1.4,.9,1],[-.7,-.8,.7,.8])]
    pc+=[P(k+'_foot','bone',[0,.6],[x-.3,-3,x+.3,-1.2],[x-.2,-2,x+.2,-1]) for x in(-.75,0,.75)]
out('listener',dict(stand=12,low=7,chest=-6,neck=[0,.4,-3.4],neck_length=4.6,neck_rest=20,jaw=[0,-1.2,-.4],ear=[1.3,.8,.4],tail=[0,.4,6],tail_bones=8,tail_length=3.3,tail_rest=-14,lunge=8,gape=44,stride=.8,
 legs=[dict(at=[2.3,-2.6,-6.6],upper=6,lower=5.8,knee=1,beat=0),dict(at=[2.1,-1,5],upper=6.6,lower=6.4,knee=-1,beat=1)],skins=s.skins,pieces=pc))
print('ok')
