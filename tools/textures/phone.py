"""3D cyber phone: writes the item model, both textures (screen is animated) and a preview /tmp/phone.png"""
import json,os,math,numpy as np
from PIL import Image,ImageDraw
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))));A=R+'/dragonphone/src/main/resources/assets/dragonphone/';rg=np.random.default_rng(5)
# atlas 32x32: 8x8 tiles
def tile(base,edge,hi):
    a=np.zeros((8,8,4),np.uint8);n=rg.integers(-9,10,(8,8,1));a[...,:3]=np.clip(np.array(base)+n,0,255);a[0]=(*hi,255);a[:,0]=(*hi,255);a[7]=(*edge,255);a[:,7]=(*edge,255);a[...,3]=255;return a
T=dict(armor=tile((98,52,176),(46,22,92),(150,100,228)),dark=tile((34,26,52),(16,12,28),(58,46,84)),trim=tile((132,122,160),(80,72,108),(188,180,214)),pink=tile((255,79,216),(214,40,170),(255,170,238)),cyan=tile((92,242,255),(40,176,210),(214,252,255)))
P={k:(i%4,i//4) for i,k in enumerate(T)};at=np.zeros((32,32,4),np.uint8)
for k,(x,y) in P.items(): at[y*8:y*8+8,x*8:x*8+8]=T[k]
Image.fromarray(at).save(A+'textures/item/cyber_phone.png')
# screen 32x32, four frames: dragon eye, signal bars, call button
fr=[]
for f in range(4):
    im=Image.new('RGBA',(32,32),(22,8,44,255));d=ImageDraw.Draw(im)
    for y in range(0,32,2): d.line((0,y,31,y),fill=(30,12,58,255))
    for i in range(4): d.rectangle((3+i*3,5-i,4+i*3,5),fill=(92,242,255,255) if i<=f else (52,60,96,255))
    d.rectangle((25,2,29,5),outline=(255,170,238,255));d.rectangle((26,3,26+min(2,f),4),fill=(255,79,216,255))
    pts=[(4,15),(10,10),(21,10),(27,15),(21,20),(10,20)];d.polygon(pts,fill=(60,16,110,255),outline=(255,79,216,255))
    w=(2,3,2,1)[f];d.ellipse((11,11,20,19),fill=(92,242,255,255));d.rectangle((15.5-w/2,11,15.5+w/2,19),fill=(14,6,30,255));d.point((13,13),fill=(255,255,255,255))
    d.rectangle((6,24,25,28),fill=(196,40,160,255) if f%2 else (255,79,216,255));d.rectangle((10,26,21,26),fill=(255,226,250,255))
    fr.append(np.asarray(im))
Image.fromarray(np.vstack(fr)).save(A+'textures/item/cyber_phone_screen.png');json.dump({'animation':{'frametime':9}},open(A+'textures/item/cyber_phone_screen.png.mcmeta','w'))
E=[]
def box(a,b,m,rot=None,glow=False,screen=False):
    fs={}
    for n,(w,h) in dict(north=(0,1),south=(0,1),east=(2,1),west=(2,1),up=(0,2),down=(0,2)).items():
        x,y=P[m];u=min(4,max(.5,abs(b[w]-a[w])/2));v=min(4,max(.5,abs(b[h]-a[h])/2));fs[n]={'uv':[x*4,y*4,x*4+u,y*4+v],'texture':'#body'}
    if screen: fs['south']={'uv':[0,0,16,16],'texture':'#screen'}
    e={'from':a,'to':b,'faces':fs}
    if rot: e['rotation']={'origin':rot[0],'axis':'z','angle':rot[1]}
    if glow: e['shade']=False;e['neoforge_data']={'block_light':15,'sky_light':15}
    E.append(e)
box([4.6,1.4,7.2],[11.4,14.6,8.8],'dark')
box([4.2,13.1,7],[11.8,15.2,9.1],'armor');box([4.2,.8,7],[11.8,2.7,9.1],'armor')
for a,b in((4.1,4.95),(11.05,11.9)): box([a,2.7,7.1],[b,13.1,9],'armor')
for a in(3.95,11.85): box([a,4.4,7.75],[a+.2,11.6,8.3],'pink',glow=True)
box([4.95,2.7,8.6],[11.05,13.1,8.95],'dark',glow=True,screen=True)
box([6.6,14,9],[9.4,14.35,9.2],'cyan',glow=True);box([7.2,1.4,9],[8.8,2.1,9.25],'cyan',glow=True)
box([4.6,1.3,9],[5.6,2.2,9.2],'trim');box([10.4,1.3,9],[11.4,2.2,9.2],'trim');box([11.8,9,7.7],[12.15,10.8,8.4],'trim')
box([5,10.3,6.5],[8,13,7.1],'trim');box([5.35,11.8,6.3],[6.35,12.7,6.6],'cyan',glow=True);box([6.65,10.6,6.3],[7.65,11.5,6.6],'cyan',glow=True)
box([6.3,4.9,6.7],[9.7,8.3,7.2],'trim',([8,6.6,7],45));box([7,5.6,6.5],[9,7.6,6.8],'pink',([8,6.6,7],45),True)
for s in(-1,1): # two horns = antennas
    for y0,y1,w,m,g in((14.6,16.9,.55,'trim',False),(16.9,18.1,.35,'cyan',True)):
        x=8+s*2.9;box([x-w,y0,8.05-w],[x+w,y1,8.05+w],m,([x,14.6,8],-22.5*s),g)
D=dict(gui=dict(rotation=[12,-28,-8],translation=[0,-.6,0],scale=[.86]*3),ground=dict(rotation=[0,0,0],translation=[0,2,0],scale=[.42]*3),fixed=dict(rotation=[0,180,0],translation=[0,-.5,0],scale=[.9]*3),head=dict(rotation=[0,180,0],translation=[0,13,7],scale=[1]*3),
 thirdperson_righthand=dict(rotation=[60,0,0],translation=[0,2.5,1.5],scale=[.46]*3),firstperson_righthand=dict(rotation=[-8,-14,4],translation=[-1.2,3.4,.6],scale=[.62]*3))
json.dump({'credit':'original model','gui_light':'front','texture_size':[32,32],'textures':{'body':'dragonphone:item/cyber_phone','screen':'dragonphone:item/cyber_phone_screen','particle':'dragonphone:item/cyber_phone'},'elements':E,'display':D},open(A+'models/item/cyber_phone.json','w'),indent=1)
# preview
import moderngl
c=moderngl.create_standalone_context(backend='egl');c.enable(moderngl.DEPTH_TEST);p=c.program(vertex_shader='#version 330\nin vec3 p;in vec2 t;in vec2 s;uniform mat3 M;out vec2 u;out vec2 k;void main(){vec3 q=M*(p-vec3(8,8.6,8));gl_Position=vec4(q.x/11.,q.y/11.,-q.z/40.,1);u=t;k=s;}',fragment_shader='#version 330\nuniform sampler2D B;uniform sampler2D S;in vec2 u;in vec2 k;out vec4 c;void main(){c=vec4((k.y>.5?texture(S,u*vec2(1,.25)):texture(B,u)).rgb*k.x,1);}')
for i,(n,f) in enumerate((('B',A+'textures/item/cyber_phone.png'),('S',A+'textures/item/cyber_phone_screen.png'))): im=Image.open(f).convert('RGBA');t=c.texture(im.size,4,im.tobytes());t.filter=(moderngl.NEAREST,)*2;t.use(i);p[n].value=i
V=[]
for e in E:
    a,b=e['from'],e['to']
    for n,q in e['faces'].items():
        ax,s={'east':(0,1),'west':(0,0),'up':(1,1),'down':(1,0),'south':(2,1),'north':(2,0)}[n];w,h=[(2,1),(0,2),(0,1)][ax];u0,v0,u1,v1=[x/16 for x in q['uv']];L=[]
        for g,j in((0,0),(1,0),(1,1),(0,1)):
            v=[0,0,0];v[ax]=(a,b)[s][ax];v[w]=(a,b)[g][w];v[h]=(a,b)[j][h]
            if 'rotation' in e: o=e['rotation']['origin'];r=math.radians(e['rotation']['angle']);x,y=v[0]-o[0],v[1]-o[1];v=[o[0]+x*math.cos(r)-y*math.sin(r),o[1]+x*math.sin(r)+y*math.cos(r),v[2]]
            L.append([*v,u0+(u1-u0)*g,v1+(v0-v1)*j,1 if not e.get('shade',True) else {0:.72,1:(.55,1)[s],2:.9}[ax],1 if q['texture']=='#screen' else 0])
        V+=[L[k] for k in(0,1,2,0,2,3)]
va=c.vertex_array(p,[(c.buffer(np.array(V,'f4').tobytes()),'3f 2f 2f','p','t','s')]);out=Image.new('RGB',(1800,600))
for i,(rx,ry) in enumerate(((10,-30),(8,25),(12,150))):
    fb=c.framebuffer([c.texture((1200,1200),4)],c.depth_renderbuffer((1200,1200)));fb.use();fb.clear(.2,.19,.3,1);x,y=math.radians(rx),math.radians(ry)
    M=np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])@np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]]);p['M'].write(M.T.astype('f4').tobytes());va.render()
    out.paste(Image.frombytes('RGB',(1200,1200),fb.read()).transpose(1).resize((600,600),1),(i*600,0))
out.save('/tmp/phone.png')
