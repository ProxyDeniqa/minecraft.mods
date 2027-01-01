import os,sys,numpy as np,moderngl,subprocess,glsl
from PIL import Image
W,H=(int(x) for x in sys.argv[1].split('x'));only=[int(x) for x in sys.argv[2].split(',')] if len(sys.argv)>2 and sys.argv[2] else None
ctx=moderngl.create_standalone_context(backend='egl');P=glsl.load(ctx)
solid=ctx.program(vertex_shader='''#version 150
in vec3 Position;in vec3 Uvt;in vec3 Shade;uniform mat4 ViewProj;out vec3 u;out vec3 s;out vec3 w;void main(){w=Position;gl_Position=ViewProj*vec4(Position,1.);u=Uvt;s=Shade;}''',fragment_shader='''#version 150
uniform sampler2DArray T;in vec3 u;in vec3 s;in vec3 w;uniform float Fog;out vec4 c;void main(){vec4 t=texture(T,vec3(clamp(u.xy,.001,.999),floor(u.z+.5)));if(t.a<.4)discard;c=vec4(mix(t.rgb*s,vec3(.20,.12,.33),Fog*smoothstep(28.,96.,length(w))),1.);}''')
sky=ctx.program(vertex_shader='#version 150\nin vec3 Position;out vec2 uv;void main(){gl_Position=vec4(Position.xy,.9999999,1.);uv=Position.xy;}',fragment_shader='''#version 150
in vec2 uv;out vec4 c;uniform mat4 InvViewProj;uniform float Fog;
float h(vec3 p){p=fract(p*.1031);p+=dot(p,p.zyx+31.32);return fract((p.x+p.y)*p.z);}
float n(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(mix(h(i),h(i+vec3(1,0,0)),f.x),mix(h(i+vec3(0,1,0)),h(i+vec3(1,1,0)),f.x),f.y),mix(mix(h(i+vec3(0,0,1)),h(i+vec3(1,0,1)),f.x),mix(h(i+vec3(0,1,1)),h(i+vec3(1,1,1)),f.x),f.y),f.z);}
void main(){vec4 q=InvViewProj*vec4(uv,1.,1.);vec3 d=normalize(q.xyz/q.w);float up=max(d.y,0.);
 vec3 k=mix(vec3(.17,.13,.30),vec3(.05,.045,.13),clamp(uv.y*.5+.5,0.,1.));
 if(Fog>0.){k=mix(vec3(.20,.12,.33),vec3(.022,.02,.075),pow(min(1.,up*1.5),.55));
  float neb=n(d*3.+2.)*.6+n(d*7.)*.3+n(d*15.)*.1;k+=vec3(.22,.05,.30)*pow(neb,3.)*smoothstep(.0,.4,up);
  vec3 g=d*150.;vec3 id=floor(g);float s=h(id);if(s>.993&&up>.02)k+=vec3(.8,.85,1.)*smoothstep(.45,.05,length(fract(g)-.5))*(s-.993)*190.*smoothstep(.02,.25,up);
  vec3 m=normalize(vec3(.62,.36,-.70));vec3 r=normalize(cross(m,vec3(0,1,0)));vec2 o=vec2(dot(d,r),dot(d,cross(r,m)))/.055;if(dot(d,m)>0.){float sq=max(abs(o.x),abs(o.y));vec2 px=floor(o*4.);if(sq<1.)k=vec3(.92,.88,1.)*(.8+.2*h(vec3(px,3.)));k+=vec3(.30,.20,.5)*exp(-length(o)*.55)*.8;}}
 c=vec4(k,1.);}''')
L=[]
MECH=glsl.MOD=='mechforge'
if MECH: L.append(np.asarray(Image.open(glsl.ROOT+'/mechforge/src/main/resources/assets/mechforge/textures/entity/mech.png').convert('RGBA').resize((256,256),0)))
for n,(w,h) in(() if MECH else (('nox',(64,64)),))+(('melt',(64,32)),('stone',(16,16)),('dirt',(16,16)),('grass',(16,16)),('side',(16,16))):
    L.append(np.asarray(Image.frombytes('RGBA',(w,h),open(n+'.raw','rb').read()).resize((256,256),0)))
arr=ctx.texture_array((256,256,6),4,np.stack(L).tobytes());arr.filter=(moderngl.NEAREST,moderngl.NEAREST)
def target(w,h,f,depth=False):
    t=ctx.texture((w,h),4,dtype=f);t.filter=(moderngl.LINEAR,)*2;t.repeat_x=t.repeat_y=False
    d=ctx.depth_texture((w,h)) if depth else None
    if d: d.compare_func='';d.filter=(moderngl.NEAREST,)*2
    return ctx.framebuffer([t],d),t,d
main,mt,md=target(W,H,'f1',True);scene,st,sd=target(W,H,'f1',True);glow,gt,gd=target(W,H,'f2',True);out,ot,_=target(W,H,'f1')
B=[];w,h=W,H
for i in range(6): w,h=max(2,w//2),max(2,h//2);B.append((*target(w,h,'f2')[:2],w,h))
full=ctx.buffer(np.array([-1,-1,0,1,-1,0,1,1,0,-1,1,0],'f4').tobytes());ib=ctx.buffer(np.array([0,1,2,0,2,3],'i4').tobytes())
fs={k:ctx.vertex_array(p,[(full,'3f','Position')],ib) for k,p in dict(sky=sky,final=P['final'],down=P['bloom_down'],up=P['bloom_up']).items()}
idx=np.arange(200000)[:,None]*4+np.array([0,1,2,0,2,3]);IDX=ctx.buffer(idx.astype('i4').tobytes())
def S(p,**k):
    for n,v in k.items():
        if n in p:
            if isinstance(v,np.ndarray): p[n].write(v.astype('f4').tobytes())
            else: p[n].value=v
def fx(p,data):
    if not len(data): return
    b=ctx.buffer(data.tobytes());f=[('3f','Position'),('2f','UV0'),('4f','Color')]
    names=[n if n in p else None for _,n in f];fmt=' '.join(a if n else {'3f':'12x','2f':'8x','4f':'16x'}[a] for (a,_),n in zip(f,names))
    v=ctx.vertex_array(p,[(b,fmt,*[n for n in names if n])],IDX);v.render(vertices=len(data)//4*6);v.release();b.release()
def box(a,b,r):
    d=(b-a)/np.linalg.norm(b-a);s=np.cross(d,[0,1,0]) if abs(d[1])<.95 else np.array([1.,0,0]);s/=np.linalg.norm(s);u=np.cross(s,d);a=a-d*r;b=b+d*r
    c=[(a if i<4 else b)+s*r*(-1,1)[i&1]+u*r*(-1,1)[i>>1&1] for i in range(8)]
    q=[(0,2,3,1),(4,5,7,6),(0,1,5,4),(2,6,7,3),(0,4,6,2),(1,3,7,5)];m=(a+b)/2;o=[]
    for f in q:
        p=[c[k] for k in f];n=np.cross(p[1]-p[0],p[2]-p[0])
        if np.dot(n,p[0]-m)<0:p=p[::-1]
        o+=[[*x,0,0,0,0,0,0] for x in p]
    return np.array(o,'f4')
LIGHT=set(int(x) for x in os.environ.get('LIGHT','').split(',') if x) # номера кадров с лёгкой графикой
FOG=1. if os.environ.get('FOG') else 0.
f=0;I=sys.stdin.buffer
def rd(n):
    b=I.read(n*4);return np.frombuffer(b,'f4') if len(b)==n*4 else None
while True:
    h=rd(140 if MECH else 120)
    if h is None: break
    n=h[:6].astype(int);VP=h[6:22];time=float(h[22]);org=tuple(map(float,h[23:26]));a,b=h[26:29],h[29:32];rad,pw,fade,bl,dark,warp=map(float,h[32:38]);LI,LC,SH,SI=(h[38+16*i:54+16*i] for i in range(4));sl=tuple(map(float,h[102:105]));sc=tuple(map(float,h[105:108]))
    q=rd(n[0]*27).reshape(-1,27);mesh=[rd(k*9).reshape(-1,9) for k in [*n[1:],int(h[108])]]
    if only and f not in only: f+=1;continue
    M=VP.reshape(4,4).T.astype('f8');IV=np.linalg.inv(M).T.reshape(-1)
    # world
    main.use();ctx.disable(moderngl.BLEND|moderngl.DEPTH_TEST|moderngl.CULL_FACE);main.clear(depth=1.);S(sky,InvViewProj=IV,Fog=FOG);fs['sky'].render()
    ctx.enable(moderngl.DEPTH_TEST);v=np.zeros((len(q),4,9),'f4');v[:,:,:3]=q[:,:12].reshape(-1,4,3);v[:,:,3:5]=q[:,12:20].reshape(-1,4,2);v[:,:,5]=q[:,20:21];v[:,:,6:9]=q[:,22:25][:,None]
    vb=ctx.buffer(v.tobytes());S(solid,ViewProj=VP,Fog=FOG);arr.use(0);va=ctx.vertex_array(solid,[(vb,'3f 3f 3f','Position','Uvt','Shade')],IDX);va.render(vertices=len(q)*6);va.release();vb.release()
    # same order of passes as PlasmaPipeline.java
    U=dict(ViewProj=VP,InvViewProj=IV,Screen=(W,H),Time=time,Origin=org,BeamA=tuple(map(float,a)),BeamB=tuple(map(float,b)),Radius=max(rad,.01),Power=pw,Fade=fade,Quality=0. if f in LIGHT else 1.)
    if MECH: U.update(Tint=tuple(map(float,h[109:112])),ShockColors=h[112:128])
    ctx.enable(moderngl.BLEND);main.depth_mask=False;ctx.blend_func=moderngl.SRC_ALPHA,moderngl.ONE_MINUS_SRC_ALPHA
    S(P['molten_crust'],Pass=0.,**U);fx(P['molten_crust'],mesh[0])
    ctx.copy_framebuffer(scene,main);main.use();sd.use(1);S(P['smoke'],SceneDepth=1,LightPos=sl,LightColor=sc,**U);fx(P['smoke'],mesh[4]);main.depth_mask=True
    ctx.copy_framebuffer(scene,main);ctx.copy_framebuffer(glow,main);glow.use()
    glow.color_mask=(True,)*4;glow.depth_mask=False
    ctx.disable(moderngl.DEPTH_TEST|moderngl.BLEND)
    # clear colour only
    import ctypes
    gt.write(np.zeros((H,W,4),'f2').tobytes());glow.use();ctx.enable(moderngl.BLEND|moderngl.DEPTH_TEST);ctx.blend_func=moderngl.ONE,moderngl.ONE
    S(P['molten_glow'],Pass=1.,**U);fx(P['molten_glow'],mesh[0])
    if fade>0 and rad>0: ctx.disable(moderngl.DEPTH_TEST);sd.use(1);S(P['beam'],SceneDepth=1,**U);fx(P['beam'],box(a.astype('f8'),b.astype('f8'),rad*3));ctx.enable(moderngl.DEPTH_TEST)
    sd.use(1)
    for k,i in((0.,1),(1.,2),(3.,5)): S(P['fx'],Kind=k,SceneDepth=1,**U);fx(P['fx'],mesh[i])
    ctx.disable(moderngl.DEPTH_TEST);S(P['fx'],Kind=2.,**U);fx(P['fx'],mesh[3])
    ctx.disable(moderngl.BLEND);src,tw,th=gt,W,H
    for i,(fb,t,w,hh) in enumerate(B): fb.use();src.use(0);S(P['bloom_down'],Source=0,Texel=(1/tw,1/th),Mode=0.);fs['down'].render();src,tw,th=t,w,hh
    ctx.enable(moderngl.BLEND);ctx.blend_func=moderngl.ONE,moderngl.ONE
    for i in range(5,0,-1): fb,t,w,hh=B[i-1];fb.use();B[i][1].use(0);S(P['bloom_up'],Source=0,Texel=(.5/B[i][2],.5/B[i][3]),Mode=1.);fs['up'].render()
    ctx.disable(moderngl.BLEND);out.use()
    for i,t in enumerate((st,sd,gt,B[0][1])): t.use(i)
    S(P['final'],Scene=0,SceneDepth=1,Glow=2,Bloom=3,BeamLight=bl,Dark=dark,Warp=warp,Lights=LI,LightColors=LC,Shocks=SH,ShockInfo=SI,**U);fs['final'].render()
    sys.stdout.buffer.write(np.frombuffer(out.read(components=3),'u1').reshape(H,W,3)[::-1].tobytes());f+=1
