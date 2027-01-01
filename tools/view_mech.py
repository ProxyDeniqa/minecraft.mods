#!/usr/bin/env python3
"""Просмотр роботов: import view_mech; sheet(shots, out). shot = dict(parts=(голова,торс,руки,ноги,крылья,хвост,мотор,ядро), armor,trim,neon hex, yaw, pitch, pose={}, inside=0, lv=уровень 1..5 или 8 уровней)."""
import sys,os,subprocess,math,numpy as np
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.abspath(__file__)));T=R+'/tools';J=f'{R}/mechforge/src/main/java/com/proxydeniqa/mechforge/'
try: import moderngl
except ImportError: subprocess.run([sys.executable,'-m','pip','install','-q','--break-system-packages','moderngl']);import moderngl
C='/tmp/view_mech_cls';os.makedirs(C,exist_ok=True)
def compile():
    p=subprocess.run(['javac','-nowarn','-d',C,J+'Build.java',J+'MechTuning.java',J+'Limbs.java',J+'Boarding.java',J+'Upgrade.java',J+'Price.java',J+'Titans.java',J+'LairPlan.java',J+'Patina.java',J+'Skill.java',J+'Flight.java',J+'client/Rig.java',J+'client/Decor.java',J+'client/Worker.java',J+'client/MechPose.java',J+'client/MechGeometry.java',T+'/view/MDump.java'],capture_output=True,text=True)
    if p.returncode: sys.exit('\n'.join(l for l in p.stderr.split('\n') if 'Picked' not in l)[:4000])
def levels(v): # число = всё одного уровня, или уровни по слотам
    return sum((k-1)<<3*i for i,k in enumerate([v]*8 if isinstance(v,int) else v))
def quads(s):
    h,t,a,l,wi,ta,mo,co=(tuple(s['parts'])+(0,)*4)[:8];r=subprocess.run(['java','-Xshare:auto','-XX:TieredStopAtLevel=1','-cp',C,'com.proxydeniqa.mechforge.client.MDump',str(h|t<<4|a<<8|l<<12|wi<<16|ta<<20|mo<<24|co<<28)+':'+str(levels(s.get('lv',1))),s.get('armor','7B3FD6'),s.get('trim','2B2E38'),s.get('neon','FF4FD8'),str(s.get('inside',0)),*[f'{k}={v}' for k,v in s.get('pose',{}).items()]],capture_output=True,text=True)
    if r.returncode: sys.exit(r.stderr[-1500:])
    s['n']=[x for x in r.stderr.split('\n') if x.startswith('quads')][0]
    return np.array([l.split() for l in r.stdout.strip().split('\n')],'f4')
ctx=moderngl.create_standalone_context(backend='egl')
P=ctx.program(vertex_shader='''#version 330
in vec3 p;in vec2 t;in vec3 n;in float g;in vec3 c;uniform mat4 M;uniform mat3 R;out vec2 u;out vec3 N;out float G;out vec3 K;void main(){gl_Position=M*vec4(p,1);u=t;N=R*n;G=g;K=c;}''',
fragment_shader='''#version 330
uniform sampler2D X;uniform float bloom;in vec2 u;in vec3 N;in float G;in vec3 K;out vec4 c;void main(){vec4 t=texture(X,u);if(t.a<.4)discard;vec3 n=normalize(N);float l=min(1.,.4+.6*max(0.,dot(n,normalize(vec3(.2,1,.7))))+.6*max(0.,dot(n,normalize(vec3(-.2,1,-.7)))));vec3 k=t.rgb*K*mix(l,1.,G);c=vec4(bloom>.5?k*G:k,1);}''')
im=Image.open(R+'/mechforge/src/main/resources/assets/mechforge/textures/entity/mech.png').convert('RGBA');TX=ctx.texture(im.size,4,im.tobytes());TX.filter=(moderngl.NEAREST,)*2
def rot(y,x):
    y,x=math.radians(y),math.radians(x)
    return np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])@np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
def draw(q,M,Rm,w,h,ss=2,bg=None):
    fb=ctx.framebuffer([ctx.texture((w*ss,h*ss),4)],ctx.depth_renderbuffer((w*ss,h*ss)));fb.use();ctx.enable(moderngl.DEPTH_TEST);TX.use(0)
    n=len(q);v=np.zeros((n,4,12),'f4');v[:,:,:3]=q[:,:12].reshape(n,4,3);v[:,:,3:5]=q[:,12:20].reshape(n,4,2);v[:,:,5:]=q[:,20:27][:,None]
    vao=ctx.vertex_array(P,[(ctx.buffer(v.tobytes()),'3f 2f 3f 1f 3f','p','t','n','g','c')],ctx.buffer((np.arange(n)[:,None]*4+np.array([0,1,2,0,2,3])).astype('i4').tobytes()))
    P['M'].write(M.T.astype('f4').tobytes());P['R'].write(Rm.T.astype('f4').tobytes())
    o=[]
    for b in(0,1): P['bloom'].value=b;fb.clear(0,0,0,0 if not b else 1);vao.render();o.append(Image.frombytes('RGBA',(w*ss,h*ss),fb.read(components=4)).transpose(1).resize((w,h),Image.BOX))
    return o
def ortho(s,w,h):
    Rm=rot(s.get('yaw',150),s.get('pitch',12));z=s.get('zoom',6.);cy=s.get('cy',26);M=np.eye(4);M[:3,:3]=np.diag([2*z/w,2*z/h,-1/400])@Rm;M[1,3]=-(2*z/h)*(Rm[1,1]*cy);return M,Rm
def eye(s,w,h): # из кабины
    f=1/math.tan(math.radians(s.get('fov',70))/2);Rm=rot(s.get('yaw',0),s.get('pitch',0));near,far=.3,600;Pm=np.array([[f*h/w,0,0,0],[0,f,0,0],[0,0,-(far+near)/(far-near),-2*far*near/(far-near)],[0,0,-1,0]]);V=np.eye(4);V[:3,:3]=Rm;V[:3,3]=-Rm@np.array(s['at']);return Pm@V,Rm
def sheet(shots,out,cols=4,w=480,h=480,bg=(61,69,97)):
    import PIL.ImageFilter as F,PIL.ImageChops as Ch
    im=Image.new('RGB',(cols*w,-(-len(shots)//cols)*h),bg)
    for i,s in enumerate(shots):
        q=quads(s);M,Rm=(eye if 'at' in s else ortho)(s,w,h);a,b=draw(q,M,Rm,w,h);t=Image.new('RGB',(w,h),bg);t.paste(a,(0,0),a)
        g=b.convert('RGB').filter(F.GaussianBlur(7)).point(lambda v:v*.8);t=Ch.screen(t,g);im.paste(t,(i%cols*w,i//cols*h))
    im.save(out);print(out,[s['n'] for s in shots])
