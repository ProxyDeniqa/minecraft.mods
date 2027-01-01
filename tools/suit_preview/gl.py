"""Same order of passes as the suit's PlasmaPipeline.java, with the mod's real shaders. gl.py WxH < frames > rgb24"""
import os,sys,re,json,numpy as np,moderngl
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))));A=R+'/kairossuit/src/main/resources/assets/kairossuit/';HERE=os.path.dirname(os.path.abspath(__file__))+'/'
W,H=(int(x) for x in sys.argv[1].split('x'))
ctx=moderngl.create_standalone_context(backend='egl')
def src(p): return re.sub(r'#moj_import <kairossuit:(.+?)>',lambda m:open(A+'shaders/include/'+m[1]).read(),open(A+'shaders/core/'+p).read())
P={}
for n in('fx','beam','jet','brick','scorch_dark','scorch_glow','smoke','bloom_down','bloom_up','final'):
    j=json.load(open(A+f'shaders/core/{n}.json'));P[n]=ctx.program(vertex_shader=src(j['vertex'].split(':')[1]+'.vsh'),fragment_shader=src(j['fragment'].split(':')[1]+'.fsh'))
    miss=set(P[n])-({u['name'] for u in j['uniforms']}|{s['name'] for s in j['samplers']}|set(j['attributes']))
    if miss: sys.exit(f'{n}: not declared in JSON {miss}')
solid=ctx.program(vertex_shader='''#version 150
in vec3 Position;in vec3 Uvt;in vec3 Shade;uniform mat4 ViewProj;out vec3 u;out vec3 s;void main(){gl_Position=ViewProj*vec4(Position,1.);u=Uvt;s=Shade;}''',fragment_shader='''#version 150
uniform sampler2DArray T;in vec3 u;in vec3 s;out vec4 c;void main(){vec4 t=texture(T,vec3(clamp(u.xy,.0005,.9995),floor(u.z+.5)));if(t.a<.4)discard;c=vec4(t.rgb*s,1.);}''')
sky=ctx.program(vertex_shader='#version 150\nin vec3 Position;out vec2 uv;void main(){gl_Position=vec4(Position.xy,.9999999,1.);uv=Position.xy;}',fragment_shader='''#version 150
in vec2 uv;out vec4 c;uniform mat4 InvViewProj;void main(){vec4 q=InvViewProj*vec4(uv,1.,1.);float y=normalize(q.xyz/q.w).y;c=vec4(mix(vec3(.30,.33,.50),vec3(.075,.085,.20),smoothstep(-.05,.7,y)),1.);}''')
L=[np.asarray(Image.open(A+'textures/entity/nanosuit.png').convert('RGBA').resize((64,64),0))]+[np.asarray(Image.frombytes('RGBA',(16,16),open(HERE+n+'.raw','rb').read()).resize((64,64),0)) for n in('stone','dirt','grass','side')]
arr=ctx.texture_array((64,64,5),4,np.stack(L).tobytes());arr.filter=(moderngl.NEAREST,)*2
def target(w,h,f,depth=False):
    t=ctx.texture((w,h),4,dtype=f);t.filter=(moderngl.LINEAR,)*2;t.repeat_x=t.repeat_y=False;d=ctx.depth_texture((w,h)) if depth else None
    if d: d.compare_func='';d.filter=(moderngl.NEAREST,)*2
    return ctx.framebuffer([t],d),t,d
main,mt,md=target(W,H,'f1',True);scene,st,sd=target(W,H,'f1',True);glow,gt,gd=target(W,H,'f2',True);out,ot,_=target(W,H,'f1')
B=[];w,h=W,H
for i in range(6): w,h=max(2,w//2),max(2,h//2);B.append((*target(w,h,'f2')[:2],w,h))
full=ctx.buffer(np.array([-1,-1,0,1,-1,0,1,1,0,-1,1,0],'f4').tobytes());ib=ctx.buffer(np.array([0,1,2,0,2,3],'i4').tobytes())
fs={k:ctx.vertex_array(p,[(full,'3f','Position')],ib) for k,p in dict(sky=sky,final=P['final'],down=P['bloom_down'],up=P['bloom_up']).items()}
IDX=ctx.buffer((np.arange(120000)[:,None]*4+np.array([0,1,2,0,2,3])).astype('i4').tobytes())
def S(p,**k):
    for n,v in k.items():
        if n in p:
            if isinstance(v,np.ndarray): p[n].write(v.astype('f4').tobytes())
            else: p[n].value=v
def fx(p,data):
    if not len(data): return
    b=ctx.buffer(data.astype('f4').tobytes());f=[('3f','12x','Position'),('2f','8x','UV0'),('4f','16x','Color')]
    v=ctx.vertex_array(p,[(b,' '.join(a if n in p else x for a,x,n in f),*[n for _,_,n in f if n in p])],IDX);v.render(vertices=len(data)//4*6);v.release();b.release()
def box(a,b,r):
    l=np.linalg.norm(b-a);d=(b-a)/l;s=np.array([1,0,0]) -d*d[0] if abs(d[1])>.95 else np.cross(d,[0,1,0]);s=s/np.linalg.norm(s);u=np.cross(s,d);a=a-d*r;b=b+d*r
    c=[(a if i<4 else b)+s*r*(-1,1)[i&1]+u*r*(-1,1)[i>>1&1] for i in range(8)];m=(a+b)/2;o=[]
    for f in[(0,2,3,1),(4,5,7,6),(0,1,5,4),(2,6,7,3),(0,4,6,2),(1,3,7,5)]:
        p=[c[k] for k in f]
        if np.dot(np.cross(p[1]-p[0],p[2]-p[0]),p[0]-m)<0:p=p[::-1]
        o+=[[*x,0,0,0,0,0,0] for x in p]
    return np.array(o,'f4')
I=sys.stdin.buffer
def rd(n): b=I.read(n*4);return np.frombuffer(b,'f4') if len(b)==n*4 else None
T=lambda v:tuple(map(float,v))
while True:
    h=rd(256)
    if h is None: break
    nq,*n,nj=h[:12].astype(int);h=h[3:];VP=h[9:25];time=float(h[25]);org=T(h[26:29]);a,b=h[29:32],h[32:35];rad,pw,fade,bl,dark,warp=T(h[35:41]);LI,LC,SH,SI=(h[41+16*i:57+16*i] for i in range(4));sl,sc=T(h[105:108]),T(h[108:111])
    q=rd(nq*24).reshape(-1,24);bricks,marks,puffs,ribbons,balls,streaks,cells,shades,cuts,shells=[rd(k*9).reshape(-1,9) for k in n];jets=rd(nj*13).reshape(-1,13)
    IV=np.linalg.inv(VP.reshape(4,4).T.astype('f8')).T.reshape(-1);U=dict(ViewProj=VP,InvViewProj=IV,Screen=(W,H),Time=time,Origin=org,BeamA=T(a),BeamB=T(b),Radius=max(rad,.01),Power=pw,Fade=fade,SceneDepth=1)
    main.use();ctx.disable(moderngl.BLEND|moderngl.DEPTH_TEST|moderngl.CULL_FACE);main.clear(depth=1.);S(sky,InvViewProj=IV);fs['sky'].render();ctx.enable(moderngl.DEPTH_TEST)
    v=np.zeros((nq,4,9),'f4');v[:,:,:3]=q[:,:12].reshape(-1,4,3);v[:,:,3:5]=q[:,12:20].reshape(-1,4,2);v[:,:,5]=q[:,20:21];v[:,:,6:]=q[:,21:24][:,None];vb=ctx.buffer(v.tobytes());S(solid,ViewProj=VP);arr.use(0);va=ctx.vertex_array(solid,[(vb,'3f 3f 3f','Position','Uvt','Shade')],IDX);va.render(vertices=nq*6);va.release();vb.release()
    S(P['brick'],**U);fx(P['brick'],bricks);ctx.copy_framebuffer(scene,main);main.use();sd.use(1);main.depth_mask=False
    ctx.enable(moderngl.BLEND);ctx.blend_func=moderngl.SRC_ALPHA,moderngl.ONE_MINUS_SRC_ALPHA;S(P['scorch_dark'],Pass=0.,**U);fx(P['scorch_dark'],marks);S(P['smoke'],LightPos=sl,LightColor=sc,**U);fx(P['smoke'],puffs);main.depth_mask=True
    ctx.copy_framebuffer(scene,main);ctx.copy_framebuffer(glow,main);gt.write(np.zeros((H,W,4),'f2').tobytes());glow.use();glow.depth_mask=False;ctx.blend_func=moderngl.ONE,moderngl.ONE;sd.use(1)
    S(P['scorch_glow'],Pass=1.,**U);fx(P['scorch_glow'],marks);ctx.disable(moderngl.DEPTH_TEST)
    for j in jets:
        A0,D=j[:3].astype('f8'),j[3:6].astype('f8')
        if j[11]<=.03: continue
        S(P['jet'],**{**U,'JetA':T(A0),'JetD':T(D),'Drag':T(j[6:9]),'Length':float(j[9]),'Radius':float(j[10]),'Power':float(j[11]),'Seed':float(j[12])});fx(P['jet'],box(A0,A0+D*j[9],j[10]*3+np.linalg.norm(j[6:9])))
    if fade>0 and rad>0: S(P['beam'],**U);fx(P['beam'],box(a.astype('f8'),b.astype('f8'),rad*3))
    ctx.enable(moderngl.DEPTH_TEST)
    for k,m in((0.,ribbons),(1.,balls),(3.,cells),(4.,shades),(5.,cuts),(6.,shells)): S(P['fx'],Kind=k,**U);fx(P['fx'],m)
    ctx.disable(moderngl.DEPTH_TEST);S(P['fx'],Kind=2.,**U);fx(P['fx'],streaks);ctx.disable(moderngl.BLEND);s,tw,th=gt,W,H
    for fb,t,w,hh in B: fb.use();s.use(0);S(P['bloom_down'],Source=0,Texel=(1/tw,1/th),Mode=0.);fs['down'].render();s,tw,th=t,w,hh
    ctx.enable(moderngl.BLEND)
    for i in range(5,0,-1): B[i-1][0].use();B[i][1].use(0);S(P['bloom_up'],Source=0,Texel=(.5/B[i][2],.5/B[i][3]),Mode=1.);fs['up'].render()
    ctx.disable(moderngl.BLEND);out.use()
    for i,t in enumerate((st,sd,gt,B[0][1])): t.use(i)
    S(P['final'],Scene=0,Glow=2,Bloom=3,BeamLight=bl,Dark=dark,Warp=warp,Lights=LI,LightColors=LC,Shocks=SH,ShockInfo=SI,**U);fs['final'].render()
    sys.stdout.buffer.write(np.frombuffer(out.read(components=3),'u1').reshape(H,W,3)[::-1].tobytes())
