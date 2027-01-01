#!/usr/bin/env python3
"""Model viewer: python3 tools/view.py nox|suit|angel|devil [out.png]
Renders the mod's own geometry classes with their textures, 8 shots on one sheet. Edit SHOTS for other poses."""
import sys,os,subprocess,glob,math,numpy as np
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.abspath(__file__)));T=R+'/tools'
kind=sys.argv[1];out=sys.argv[2] if len(sys.argv)>2 else f'/tmp/view_{kind}.png'
try: import moderngl
except ImportError: subprocess.run([sys.executable,'-m','pip','install','-q','--break-system-packages','moderngl']);import moderngl
MOD=dict(nox='dragonphone',suit='kairossuit',angel='seraphwings',devil='seraphwings')[kind]
J=f'{R}/{MOD}/src/main/java/com/proxydeniqa';TEX=f'{R}/{MOD}/src/main/resources/assets/{MOD}/textures/entity/'
C='/tmp/view_cls_'+kind;os.makedirs(C,exist_ok=True)
pure=[f for f in glob.glob(J+'/**/client/**/*.java',recursive=True) if 'import net.minecraft' not in open(f).read() and 'import com.mojang' not in open(f).read() and 'Dump' not in f]
pure+=[f for f in glob.glob(J+'/**/*.java',recursive=True) if '/client/' not in f and os.path.basename(f) in('Melt.java','FlightTuning.java','RaceTuning.java','SuitTuning.java')]
dump=dict(nox=['NDump'],suit=['KDump'],angel=['Dump','RDump'],devil=['Dump','RDump'])[kind]
p=subprocess.run(['javac','-nowarn','-d',C,*pure,*[f'{T}/view/{d}.java' for d in dump]],capture_output=True,text=True)
if p.returncode: sys.exit('\n'.join(l for l in p.stderr.split('\n') if 'Picked' not in l)[:3000])
def run(cls,*a):
    r=subprocess.run(['java','-cp',C,cls,*map(str,a)],capture_output=True,text=True)
    if r.returncode: sys.exit(r.stderr[-1500:])
    return np.array([l.split() for l in r.stdout.strip().split('\n') if l] or np.zeros((0,25)),float)
K='com.proxydeniqa.';W='com.proxydeniqa.seraphwings.client.'
def parts(a):
    if kind=='nox': return [(run(K+'dragonphone.client.NDump',*a),'nox.png')]
    if kind=='suit': return [(run(K+'kairos.client.KDump',*a),'nanosuit.png')]
    w,g=a;return [(run(W+'Dump',kind,*w),'devil_wings.png' if kind=='devil' else 'wings.png'),(run(W+'RDump',kind,*g),'race.png')]
# yaw 0 = front, 180 = back; pose; pitch
SHOTS=dict(
 nox=[(-35,(0,)),(-90,(0,0,0,0,0,0,0,0,0,.6,1)),(-35,(0,)+(0,)*14+(1,)),(-35,(0,)+(0,)*14+(1,1,0,0,1)),(150,(0,)+(0,)*14+(1,1,0,0,1)),(-90,(0,)+(0,)*14+(1,)),(-35,(0,0,0,0,0,.6,0,0,-13,0,0,0,0,-.5,0,0,0,1)),(-25,(0,0,0,0,-20,.85,0,0,9,0,0,1,0,-.2,0,0,0,1))],
 suit=[(-28,(1,)),(0,(1,)),(150,(1,1)),(60,(1,)),(-28,(.35,)),(-30,(.6,0,.5)),(-35,(1,0,1,1)),(-20,(1,0,0,0,4.5))],
)
wing=[(180,((0,0,0),(1,0,2))),(190,((1,0,0),(1,0,3))),(190,((1,0,0,1),(1,5,3))),(190,((1,0,.25,1),(1,9,4))),(190,((1,0,.5,1),(1,14,4))),(-25,((1,0,.25,1),(1,9,4))),(230,((0,0,0),(1,0,4))),(0,((0,0,0),(1,0,4)))]
SHOTS['angel']=SHOTS['devil']=wing
def box(x0,y0,z0,x1,y1,z1,c):
    o=[]
    for ax in range(3):
        for s in(0,1):
            q=[]
            for a,b in((0,0),(1,0),(1,1),(0,1)):
                v=[0,0,0];v[ax]=s;v[(ax+1)%3]=a;v[(ax+2)%3]=b;q+=[(x0,x1)[v[0]],(y0,y1)[v[1]],(z0,z1)[v[2]]]
            n=[0,0,0];n[ax]=1 if s else -1;o.append(q+[0]*8+n+[c,0])
    return o
MAN=np.array(box(-4,-8,-4,4,0,4,.75)+box(-4,0,-2,4,12,2,.45)+box(-8,0,-2,-4,12,2,.5)+box(4,0,-2,8,12,2,.5)+box(-3.9,12,-2,0,24,2,.35)+box(0,12,-2,3.9,24,2,.35),float)
ctx=moderngl.create_standalone_context(backend='egl');w,h=480,420
P=ctx.program(vertex_shader='''#version 330
in vec3 p;in vec2 t;in vec3 n;in vec2 s;uniform mat3 R;uniform vec4 V;out vec2 u;out vec3 N;out vec2 S;void main(){vec3 q=R*(p-vec3(0,V.y,0));gl_Position=vec4(q.x*V.x/V.z,-q.y*V.x/V.w,q.z/400.,1);u=t;N=R*n;S=s;}''',
fragment_shader='''#version 330
uniform sampler2D X;uniform float plain;in vec2 u;in vec3 N;in vec2 S;out vec4 c;void main(){vec4 t=plain>.5?vec4(.62,.6,.68,1):texture(X,u);if(t.a<.4)discard;float l=.55+.45*max(0.,dot(normalize(N),normalize(vec3(-.4,-.8,-.5))));c=vec4(t.rgb*S.x*mix(l,1.,S.y),1);}''')
fb=ctx.framebuffer([ctx.texture((w*2,h*2),4)],ctx.depth_renderbuffer((w*2,h*2)));ctx.enable(moderngl.DEPTH_TEST)
sheet=Image.new('RGB',(w*4,h*2));sc,cy=dict(nox=(3.4,-30),suit=(9.6,6),angel=(6,4),devil=(6,4))[kind]
def draw(q,tex):
    if not len(q): return
    n=len(q);v=np.zeros((n,4,10),'f4');v[:,:,:3]=q[:,:12].reshape(n,4,3);v[:,:,3:5]=q[:,12:20].reshape(n,4,2);v[:,:,5:8]=q[:,20:23][:,None];v[:,:,8:]=q[:,23:25][:,None]
    P['plain'].value=0 if tex else 1
    if tex: im=Image.open(TEX+tex).convert('RGBA');t=ctx.texture(im.size,4,im.tobytes());t.filter=(moderngl.NEAREST,)*2;t.use(0)
    ib=ctx.buffer((np.arange(n)[:,None]*4+np.array([0,1,2,0,2,3])).astype('i4').tobytes());ctx.vertex_array(P,[(ctx.buffer(v.tobytes()),'3f 2f 3f 2f','p','t','n','s')],ib).render()
for i,(yaw,a) in enumerate(SHOTS[kind]):
    fb.use();fb.clear(.24,.27,.38,1);y,x=math.radians(yaw),math.radians(12)
    M=np.array([[1,0,0],[0,math.cos(x),math.sin(x)],[0,-math.sin(x),math.cos(x)]])@np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
    P['R'].write(M.T.astype('f4').tobytes());P['V'].value=(sc if kind!='nox' or a[0]==0 else 2.6,cy,w/2,h/2)
    if kind!='nox': draw(MAN,None)
    for q,t in parts(a): draw(q,t)
    sheet.paste(Image.frombytes('RGB',(w*2,h*2),fb.read()).transpose(1).resize((w,h),1),(i%4*w,i//4*h))
sheet.save(out);print(out)
