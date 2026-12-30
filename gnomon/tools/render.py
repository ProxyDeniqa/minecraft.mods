import json,numpy as np,math,pickle,sys
from PIL import Image
A='/home/claude/mod/assets/gnomon/'
def rmodel(name,yaw=25,pitch=12,S=360):
    m=json.load(open(f'{A}models/item/{name}.json')); buf=np.full((S,S),-1e9); img=np.zeros((S,S,3))+[52,56,74]
    tx={k:np.array(Image.open(f"{A}textures/item/{v.split('/')[-1]}.png").convert('RGBA')).astype(float) for k,v in m['textures'].items()}
    cy,sy,cp,sp=math.cos(math.radians(yaw)),math.sin(math.radians(yaw)),math.cos(math.radians(pitch)),math.sin(math.radians(pitch))
    for e in m['elements']:
        a,b=np.array(e['from'],float),np.array(e['to'],float)
        for f,d in e['faces'].items():
            q={'north':[(b[0],b[1],a[2]),(a[0],b[1],a[2]),(b[0],a[1],a[2])],'south':[(a[0],b[1],b[2]),(b[0],b[1],b[2]),(a[0],a[1],b[2])],
               'east':[(b[0],b[1],b[2]),(b[0],b[1],a[2]),(b[0],a[1],b[2])],'west':[(a[0],b[1],a[2]),(a[0],b[1],b[2]),(a[0],a[1],a[2])],
               'up':[(a[0],b[1],a[2]),(b[0],b[1],a[2]),(a[0],b[1],b[2])],'down':[(a[0],a[1],b[2]),(b[0],a[1],b[2]),(a[0],a[1],a[2])]}[f]
            q=[np.array(p) for p in q]
            if 'rotation' in e:
                r=e['rotation'];o=np.array(r['origin'],float);t=math.radians(r['angle']);c,s=math.cos(t),math.sin(t); assert r['axis']=='z'
                q=[o+np.array([(p-o)[0]*c-(p-o)[1]*s,(p-o)[0]*s+(p-o)[1]*c,(p-o)[2]]) for p in q]
            O,U,VV=q[0],q[1]-q[0],q[2]-q[0]; sc=S/62
            n=int(max(np.linalg.norm(U),np.linalg.norm(VV))*sc*1.5)+2
            u,v=np.meshgrid((np.arange(n)+.5)/n,(np.arange(n)+.5)/n); P=O+u[...,None]*U+v[...,None]*VV-8
            X=-(P[...,0]*cy+P[...,2]*sy); Z=-P[...,0]*sy+P[...,2]*cy; Z=-Z; Y=P[...,1]*cp-Z*sp*-1*-1; D=Z*cp+P[...,1]*sp
            px=(S/2+X*sc).astype(int).ravel();py=(S/2-Y*sc).astype(int).ravel();D=D.ravel(); ok=(px>=0)&(px<S)&(py>=0)&(py<S)
            t=tx[d['texture'][1:]];uv=d['uv'];h,w=t.shape[:2]
            col=t[np.minimum(((uv[1]+v*(uv[3]-uv[1]))/16*h).astype(int),h-1),np.minimum(((uv[0]+u*(uv[2]-uv[0]))/16*w).astype(int),w-1)].reshape(-1,4)
            sh={'north':.95,'south':.95,'east':.75,'west':.75,'up':1.05,'down':.5}[f]
            o=np.argsort(D); o=o[ok[o]&(col[o,3]>99)]; o=o[D[o]>buf[py[o],px[o]]]
            buf[py[o],px[o]]=D[o]; img[py[o],px[o]]=np.minimum(255,col[o,:3]*sh)
    return Image.fromarray(img.astype('uint8'))
KEY=[('gold',(245,200,60)),('glass',(120,125,140)),('sea_lantern',(200,235,230)),('ochre',(250,230,150)),('verdant',(190,240,180)),('pearlescent',(240,210,235)),('shroomlight',(250,160,80)),('glowstone',(240,200,120)),('lantern',(250,200,110)),('campfire',(250,150,60)),('chain',(60,65,80)),
('grass_block',(95,150,70)),('moss',(90,115,45)),('cherry_leaves',(240,175,205)),('leaves',(70,120,50)),('water',(50,90,190)),('tulip',(240,150,120)),('petals',(245,180,210)),('grass',(100,160,75)),
('crimson',(130,40,65)),('warped',(45,120,115)),('red_nether',(75,10,15)),('nether',(45,22,28)),('amethyst',(140,100,195)),('quartz',(235,230,222)),('prismarine',(60,95,85)),('lapis',(35,65,140)),('cut_copper',(190,105,80)),('copper',(195,110,85)),
('sandstone',(218,205,158)),('red_',(160,45,40)),('orange_',(190,95,40)),('pink_',(200,120,130)),('light_gray',(145,145,135)),('white_',(210,205,200)),('yellow_',(240,180,30)),('magenta',(170,55,160)),('purple',(100,40,140)),('cyan',(60,85,95)),('blue_',(48,52,120)),('gray_',(58,60,66)),('black_concrete',(10,11,18)),('obsidian',(28,16,45)),('calcite',(222,222,218)),('diorite',(190,190,190)),('soul',(75,58,46)),('basalt',(90,90,95)),('blackstone',(48,42,52)),('deepslate',(78,78,84)),('stone',(155,155,155)),('andesite',(130,135,133)),('log',(100,75,50)),('daisy',(230,230,220)),('cornflower',(90,120,220)),('dark_oak',(66,43,20)),('dandelion',(240,210,60))]
def col(b):
    if not b: return (0,0,0)
    for k,c in KEY:
        if k in b: return c
    return (255,0,255)
def rworld(v,eye,look,S=(420,300),fov=80,sky=(10,12,30)):
    a,p=v; c=np.array([col(b) for b in p],float); em=np.array([any(k in b for k in('lantern','light','glowstone','campfire')) for b in p])
    eye=np.array(eye,float)+[29.5,4,29.5]; look=np.array(look,float)+[29.5,4,29.5]; f=look-eye;f/=np.linalg.norm(f);r=np.cross(f,[0,1,0]);r/=np.linalg.norm(r);u=np.cross(r,f)
    w,h=S; t=math.tan(math.radians(fov/2)); X,Y=np.meshgrid((np.arange(w)+.5)/w*2-1,1-(np.arange(h)+.5)/h*2)
    D=(f+X[...,None]*t*r+Y[...,None]*t*h/w*u).reshape(-1,3); D/=np.linalg.norm(D,axis=1)[:,None]
    pos=np.floor(eye)*np.ones_like(D); st=np.sign(D); dl=1/np.maximum(abs(D),1e-9); tm=(np.where(D>0,np.floor(eye)+1-eye,eye-np.floor(eye)))*dl
    out=np.zeros_like(D)+sky; act=np.ones(len(D),bool); dim=np.array(a.shape); T=np.zeros(len(D))
    for _ in range(190):
        i=np.argmin(tm,1); I=np.arange(len(D)); T=np.where(act,tm[I,i],T); pos[I,i]+=np.where(act,st[I,i],0); tm[I,i]+=dl[I,i]
        q=pos.astype(int); ins=act&((q>=0)&(q<dim)).all(1); act&=ins|((T<8))
        k=np.zeros(len(D),int); k[ins]=a[tuple(q[ins].T)]; k[k==0]=0
        hit=ins&(k>0)&np.array([bool(b) and 'glass' not in b and b!='barrier' for b in p])[k]
        if hit.any():
            sh=np.where(i==1,1.,np.where(i==0,.72,.86))*np.clip(1.1-T/75,.35,1); sh=np.where(em[k],1.1,sh)
            jit=.93+.14*((q*[73,151,283]).sum(1)%17/17)
            out[hit]=np.minimum(255,c[k[hit]]*sh[hit,None]*jit[hit,None]); act&=~hit
    return Image.fromarray(out.reshape(h,w,3).astype('uint8'))
if __name__=='__main__':
    ns=['princess_dawn','princess_dusk','princess_noon','king','keeper','wick','mask','halo','sun_true','sun_false','star','star_dark','crystal','door','gong']
    im=Image.new('RGB',(5*300,3*300))
    for i,n in enumerate(ns): im.paste(rmodel(n,S=300),(i%5*300,i//5*300))
    im.save('m.png')
    vs=pickle.load(open('v.pkl','rb')); im=Image.new('RGB',(4*420,3*300))
    for i,v in enumerate(vs): im.paste(rworld(v,(0,10 if i!=2 else 14,14) if i<11 else(20,20,24),(0,8 if i!=2 else 16,-12) if i<11 else(-3,0,-6)),(i%4*420,i//4*300))
    im.save('w.png')
