"""Чипы робота и сердца титанов: 3D-модели предмета и атлас. python3 tools/textures/chip.py -> модели, текстуры, превью /tmp/chips.png"""
import json,os,math,numpy as np
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))));A=R+'/mechforge/src/main/resources/assets/mechforge/';rg=np.random.default_rng(8)
os.makedirs(A+'textures/item',exist_ok=True);NAMES=('chip','rare_chip','core_chip')
def tile(base,edge,hi):
    a=np.zeros((8,8,4),np.uint8);n=rg.integers(-7,8,(8,8,1));a[...,:3]=np.clip(np.array(base)+n,0,255);a[0]=(*hi,255);a[:,0]=(*hi,255);a[7]=(*edge,255);a[:,7]=(*edge,255);a[...,3]=255;return a
ORDER=('board','case','steel','glow','pale','trace');P={k:(i%4,i//4) for i,k in enumerate(ORDER)}
def atlas(neon,board,case):
    n=np.array(neon);mix=lambda k:tuple(int(v) for v in np.clip(n*k,0,255));pale=tuple(int(v) for v in n+(255-n)*.6)
    t=dict(board=tile(board,tuple(int(v*.55) for v in board),tuple(min(255,int(v*1.4)) for v in board)),case=tile(case,tuple(int(v*.5) for v in case),tuple(min(255,int(v*1.6)) for v in case)),steel=tile((174,180,192),(110,116,130),(226,230,238)),glow=tile(neon,mix(.8),pale),pale=tile(pale,neon,(255,255,255)),trace=tile(mix(.62),mix(.5),mix(.8)))
    at=np.zeros((32,32,4),np.uint8)
    for k,(x,y) in P.items(): at[y*8:y*8+8,x*8:x*8+8]=t[k]
    return Image.fromarray(at)
def model(g):
    E=[]
    def box(a,b,m,glow=False,rot=None):
        fs={}
        for n,(w,h) in dict(north=(0,1),south=(0,1),east=(2,1),west=(2,1),up=(0,2),down=(0,2)).items():
            x,y=P[m];u=min(4,max(.5,abs(b[w]-a[w])/2));v=min(4,max(.5,abs(b[h]-a[h])/2));fs[n]={'uv':[x*4,y*4,x*4+u,y*4+v],'texture':'#body'}
        e={'from':[round(v,3) for v in a],'to':[round(v,3) for v in b],'faces':fs}
        if rot: e['rotation']={'origin':[8,8,8],'axis':'z','angle':rot}
        if glow: e['shade']=False;e['neoforge_data']={'block_light':15,'sky_light':15}
        E.append(e)
    r=(4.6,5,5.4)[g];l,h=8-r,8+r                       # плата стоит лицом к зрителю (+Z)
    box([l,l,7.2],[h,h,8.2],'board')
    for i in range(5):                                  # ножки со всех сторон
        c=8+(i-2)*(r*.4)
        for a,b in(([c-.45,l-1.3,7.4],[c+.45,l,8]),([c-.45,h,7.4],[c+.45,h+1.3,8]),([l-1.3,c-.45,7.4],[l,c+.45,8]),([h,c-.45,7.4],[h+1.3,c+.45,8])): box(a,b,'steel')
    for s in(-1,1):                                     # дорожки от кристалла к краям
        for t in(-1,1):
            x=8+s*r*.62;y=8+t*r*.62;box([min(8,x),y-.25,8.2],[max(8,x),y+.25,8.35],'trace',True);box([x-.25,min(y,8+t*r*.9),8.2],[x+.25,max(y,8+t*r*.9),8.35],'trace',True)
    if g==0:
        box([5.6,5.6,8.2],[10.4,10.4,9.2],'case');box([6.6,6.6,9.2],[9.4,9.4,9.6],'glow',True);box([6.9,8.5,9.6],[7.7,9.1,9.75],'pale',True)
    if g==1:                                            # кристалл повёрнут ромбом, по углам лампы
        box([5,5,8.2],[11,11,9],'case');box([5.9,5.9,9],[10.1,10.1,9.7],'glow',True,45);box([6.8,6.8,9.7],[9.2,9.2,10.2],'pale',True,45)
        for s in(-1,1):
            for t in(-1,1): box([8+s*3.9-.5,8+t*3.9-.5,8.2],[8+s*3.9+.5,8+t*3.9+.5,8.9],'glow',True)
    if g==2:                                            # ядро в клетке, выступает с обеих сторон
        box([4.4,4.4,8.2],[11.6,11.6,9.2],'case');box([5.4,5.4,6.2],[10.6,10.6,7.2],'case')
        box([5.7,5.7,5.6],[10.3,10.3,10.8],'glow',True);box([6.4,6.4,5],[9.6,9.6,11.6],'pale',True,45)
        for s in(-1,1):
            box([8+s*2.9-.5,4.6,9.2],[8+s*2.9+.5,11.4,11.2],'steel');box([4.6,8+s*2.9-.5,9.2],[11.4,8+s*2.9+.5,11],'steel')
            for t in(-1,1): box([8+s*4.7-.6,8+t*4.7-.6,7],[8+s*4.7+.6,8+t*4.7+.6,10],'case');box([8+s*4.7-.35,8+t*4.7-.35,10],[8+s*4.7+.35,8+t*4.7+.35,10.4],'glow',True)
    return E
D=dict(gui=dict(rotation=[18,-28,0],translation=[0,0,0],scale=[1.05]*3),ground=dict(rotation=[0,0,0],translation=[0,2,0],scale=[.5]*3),fixed=dict(rotation=[0,180,0],translation=[0,0,0],scale=[1]*3),head=dict(rotation=[0,180,0],translation=[0,13,7],scale=[1]*3),
 thirdperson_righthand=dict(rotation=[60,0,0],translation=[0,2.5,1.5],scale=[.42]*3),firstperson_righthand=dict(rotation=[-8,-14,4],translation=[-1.2,3,.6],scale=[.56]*3))
SET=(((92,242,255),(28,92,74),(38,42,56)),((255,79,216),(74,36,128),(40,34,60)),((255,181,46),(120,34,44),(46,38,42)))
models=[]
for g,n in enumerate(NAMES):
    atlas(*SET[g]).save(A+f'textures/item/{n}.png');E=model(g);models.append(E)
    json.dump({'credit':'original model','gui_light':'front','texture_size':[32,32],'textures':{'body':'mechforge:item/'+n,'particle':'mechforge:item/'+n},'elements':E,'display':D},open(A+f'models/item/{n}.json','w'),indent=1)
# сердца титанов: светящийся кристалл ядра в рваной ржавой клетке, четыре цвета
def heart():
    E=[]
    def box(a,b,m,glow=False,rot=None):
        fs={}
        for n,(w,h) in dict(north=(0,1),south=(0,1),east=(2,1),west=(2,1),up=(0,2),down=(0,2)).items():
            x,y=P[m];u=min(4,max(.5,abs(b[w]-a[w])/2));v=min(4,max(.5,abs(b[h]-a[h])/2));fs[n]={'uv':[x*4,y*4,x*4+u,y*4+v],'texture':'#body'}
        e={'from':[round(v,3) for v in a],'to':[round(v,3) for v in b],'faces':fs}
        if rot: e['rotation']={'origin':[8,8,8],'axis':'z','angle':rot}
        if glow: e['shade']=False;e['neoforge_data']={'block_light':15,'sky_light':15}
        E.append(e)
    box([5,5,5],[11,11,11],'glow',True);box([5.6,5.6,4.4],[10.4,10.4,11.6],'pale',True,45);box([6.2,11,6.2],[9.8,12.6,9.8],'glow',True);box([6.2,3.4,6.2],[9.8,5,9.8],'glow',True)
    for x,z in((3.4,3.4),(11,3.4),(3.4,11),(11,11)): box([x,2.4,z],[x+1.6,12.8 if (x,z)!=(11,3.4) else 7.4,z+1.6],'case') # стойки, одна пара обломана
    for y,m in((1.6,'board'),(12.8,'board')):
        for a,b in(([2.8,y,2.8],[13.2,y+1.5,5]),([2.8,y,11],[13.2,y+1.5,13.2]),([2.8,y,5],[5,y+1.5,11]),([11,y,5],[13.2,y+1.5,11])): box(a,b,m)
    box([7.2,14.3,7.2],[8.8,16,8.8],'steel');box([7.2,.2,7.2],[8.8,1.6,8.8],'steel');box([1.6,7.2,7.2],[5,8.8,8.8],'steel');box([11,7.2,7.2],[14,8.8,8.8],'steel')
    return E
HEARTS=(('flame_heart',(255,116,38)),('frost_heart',(134,228,255)),('storm_heart',(124,156,255)),('void_heart',(154,77,255)))
hearts=[]
for n,c in HEARTS:
    atlas(c,(150,84,50),(92,66,54)).save(A+f'textures/item/{n}.png');E=heart();hearts.append(E)
    json.dump({'credit':'original model','gui_light':'front','texture_size':[32,32],'textures':{'body':'mechforge:item/'+n,'particle':'mechforge:item/'+n},'elements':E,'display':D},open(A+f'models/item/{n}.json','w'),indent=1)
def preview(out,size=300,bg=(.2,.19,.3)):
    import moderngl
    c=moderngl.create_standalone_context(backend='egl');c.enable(moderngl.DEPTH_TEST);p=c.program(vertex_shader='#version 330\nin vec3 p;in vec2 t;in float s;uniform mat3 M;out vec2 u;out float k;void main(){vec3 q=M*(p-vec3(8));gl_Position=vec4(q.x/9.,q.y/9.,-q.z/40.,1);u=t;k=s;}',fragment_shader='#version 330\nuniform sampler2D B;in vec2 u;in float k;out vec4 c;void main(){c=vec4(texture(B,u).rgb*k,1);}')
    full=list(zip(NAMES,models))+list(zip([n for n,_ in HEARTS],hearts));im=Image.new('RGB',(size*len(full),size));x,y=math.radians(18),math.radians(-28)
    M=np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])@np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
    for g,(name,E) in enumerate(full):
        t=Image.open(A+f'textures/item/{name}.png').convert('RGBA');t=c.texture(t.size,4,t.tobytes());t.filter=(moderngl.NEAREST,)*2;t.use(0);V=[]
        for e in E:
            a,b=e['from'],e['to']
            for n,q in e['faces'].items():
                ax,s={'east':(0,1),'west':(0,0),'up':(1,1),'down':(1,0),'south':(2,1),'north':(2,0)}[n];w,h=[(2,1),(0,2),(0,1)][ax];u0,v0,u1,v1=[k/16 for k in q['uv']];L=[]
                for gg,j in((0,0),(1,0),(1,1),(0,1)):
                    v=[0,0,0];v[ax]=(a,b)[s][ax];v[w]=(a,b)[gg][w];v[h]=(a,b)[j][h]
                    if 'rotation' in e: r=math.radians(e['rotation']['angle']);dx,dy=v[0]-8,v[1]-8;v=[8+dx*math.cos(r)-dy*math.sin(r),8+dx*math.sin(r)+dy*math.cos(r),v[2]]
                    L.append([*v,u0+(u1-u0)*gg,v1+(v0-v1)*j,1 if not e.get('shade',True) else {0:.72,1:(.55,1)[s],2:.92}[ax]])
                V+=[L[k] for k in(0,1,2,0,2,3)]
        S=size*2;fb=c.framebuffer([c.texture((S,S),4)],c.depth_renderbuffer((S,S)));fb.use();fb.clear(*bg,1);p['M'].write(M.T.astype('f4').tobytes());c.vertex_array(p,[(c.buffer(np.array(V,'f4').tobytes()),'3f 2f 1f','p','t','s')]).render()
        im.paste(Image.frombytes('RGB',(S,S),fb.read()).transpose(1).resize((size,size),1),(g*size,0))
    im.save(out)
if __name__=='__main__': preview('/tmp/chips.png')
