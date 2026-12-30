import os,json,random,math
from PIL import Image,ImageDraw
OUT='/home/claude/mod'
A=OUT+'/assets/gnomon'
C=dict(gold=(244,190,60),gold2=(205,140,35),pale=(255,238,170),skin=(243,205,175),skin2=(222,170,135),white=(245,243,236),cream=(232,220,196),
 copper=(205,95,50),peach=(255,170,130),rose=(238,110,115),plum=(88,40,100),violet=(130,70,160),ink=(28,24,48),night=(38,44,92),snow=(228,232,245),
 brown=(105,72,46),olive=(92,98,60),iron=(120,125,135),fire=(255,150,40),wax=(240,228,195),black=(14,12,20),silver=(170,190,215),red=(190,40,50),green=(90,190,110))
def save(im,n):
    p=f'{A}/textures/item/{n}.png'; os.makedirs(os.path.dirname(p),exist_ok=True); im.save(p)
def wj(p,o):
    os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),ensure_ascii=False,indent=1)
def textures():
    r=random.Random(4)
    for n,c in C.items():
        im=Image.new('RGBA',(16,16))
        for x in range(16):
            for y in range(16):
                d=r.randint(-9,9)-y//3
                im.putpixel((x,y),tuple(max(0,min(255,v+d)) for v in c)+(255,))
        save(im,'c_'+n)
    def face(n,skin,eye,brow,mouth,mark):
        im=Image.new('RGBA',(16,16),C[skin]+(255,)); d=ImageDraw.Draw(im)
        for x in (3,10):
            d.rectangle([x,7,x+2,9],fill=(255,255,255,255)); d.rectangle([x+(1 if x==3 else 0),7,x+(2 if x==3 else 1),9],fill=eye+(255,))
            d.line([x,5,x+2,5],fill=brow+(255,)); d.line([x,6,x+2,6],fill=(60,35,40,255))
        d.line([6,12,9,12],fill=mouth+(255,)); d.point([(2,11),(13,11)],fill=(240,160,150,255))
        for p in mark: d.point(p,fill=C['gold']+(255,))
        save(im,n)
    face('face_dawn','skin',(230,110,40),C['copper'],(200,80,80),[(7,2),(8,2),(7,3),(8,3)])
    face('face_dusk','skin2',(140,60,190),C['ink'],(130,40,80),[(3,10),(3,11),(12,10),(12,11)])
    face('face_noon','skin',(245,185,30),C['white'],(215,120,110),[(7,1),(8,1),(6,2),(9,2),(7,3),(8,3)])
    im=Image.new('RGBA',(16,16),C['gold']+(255,)); d=ImageDraw.Draw(im)
    for i in range(16): d.point((i,0),fill=C['gold2']+(255,)); d.point((i,15),fill=C['gold2']+(255,))
    d.rectangle([2,6,6,7],fill=(255,255,235,255)); d.rectangle([9,6,13,7],fill=(255,255,235,255)); d.line([7,3,7,12],fill=C['gold2']+(255,)); d.line([8,3,8,12],fill=C['gold2']+(255,)); d.line([5,13,10,13],fill=(90,50,20,255))
    save(im,'face_king')
    im=Image.new('RGBA',(16,16),(20,18,32,255)); d=ImageDraw.Draw(im)
    d.ellipse([4,4,11,11],outline=(120,130,190,255)); d.rectangle([7,6,8,9],fill=(230,235,255,255)); save(im,'face_shade')
    N=64
    def rad(fn,n):
        im=Image.new('RGBA',(N,N))
        for x in range(N):
            for y in range(N):
                dx=(x+.5-N/2)/(N/2);dy=(y+.5-N/2)/(N/2); im.putpixel((x,y),fn(math.hypot(dx,dy),math.atan2(dy,dx)))
        save(im,n)
    def tele(r,a):
        if r>1: return (0,0,0,0)
        if r>.9: return (255,90,30,255)
        ray=abs(((a/(2*math.pi)*12)%1)-.5)<.16
        if .3<r<.36 or(ray and .36<r<.85): return (255,170,50,230)
        return (255,120,30,105)
    rad(tele,'decal_target')
    rad(lambda r,a:(255,200+int(40*(r-.9)*10),90,240) if .92<r<=1 else ((255,170,60,120) if .88<r<=.92 else (0,0,0,0)),'decal_wave')
    im=Image.new('RGBA',(16,16),(6,5,14,205)); save(im,'shadow')
    im=Image.new('RGBA',(16,16),(255,245,190,235)); save(im,'beam')
    im=Image.new('RGBA',(16,16),(255,190,70,110)); save(im,'beam_glow')
    # held items
    def blade(n,c1,c2,guard,gem,curve):
        im=Image.new('RGBA',(32,32)); d=ImageDraw.Draw(im)
        for i in range(21):
            x=9+i; off=round(math.sin(i/20*math.pi)*curve); y=22-i
            w=1 if i>17 else 2
            for j in range(-w,w+1):
                px,py=x+off+(j+1)//2,y+off+j//2+(1 if j>0 else 0)
                if 0<=px<32 and 0<=py<32: im.putpixel((px,py),((c1 if j<0 else c2) if abs(j)<w else tuple(v//2 for v in c2))+(255,))
        d.line([4,18,13,27],fill=guard+(255,),width=3); d.line([3,28,8,23],fill=(80,50,40,255),width=3)
        d.rectangle([7,21,10,24],fill=gem+(255,)); d.rectangle([1,28,3,30],fill=guard+(255,)); save(im,n)
    blade('blade_dawn',(255,225,200),(255,140,110),C['copper'],(255,240,150),0)
    blade('blade_dusk',(180,120,220),(90,45,125),C['ink'],(230,90,200),3)
    blade('blade_noon',(255,255,235),(255,205,80),C['gold2'],(255,255,255),0)
    im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
    d.rectangle([2,3,13,12],fill=(26,28,62,255),outline=C['gold']+(255,)); d.line([3,4,7,8],fill=C['gold2']+(255,)); d.line([12,4,8,8],fill=C['gold2']+(255,))
    for p in [(4,10),(11,10),(8,5),(5,11)]: d.point(p,fill=(255,250,210,255))
    d.rectangle([7,7,8,9],fill=(255,240,150,255)); d.point([(6,8),(9,8)],fill=(255,200,70,255)); save(im,'invite')
    im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im); d.polygon([(7,1),(12,6),(9,14),(4,11),(3,5)],fill=(190,225,255,255),outline=(90,130,200,255)); d.line([7,2,7,11],fill=(255,255,255,255)); d.line([8,6,10,8],fill=(255,255,255,255)); save(im,'skyshard')
def el(a,b,t,rot=None,faces='north south east west up down',ft=None):
    a=[max(-16,min(32,v)) for v in a]; b=[max(-16,min(32,v)) for v in b]
    e=dict(**{'from':a,'to':b},faces={})
    dx,dy,dz=[b[i]-a[i] for i in range(3)]
    for f in faces.split():
        w,h={'n':(dx,dy),'s':(dx,dy),'e':(dz,dy),'w':(dz,dy),'u':(dx,dz),'d':(dx,dz)}[f[0]]
        e['faces'][f]=dict(uv=[0,0,round(max(.5,min(16,w)),2),round(max(.5,min(16,h)),2)],texture='#'+t)
    if ft: 
        for f,tx in ft.items(): e['faces'][f]=dict(uv=[0,0,16,16],texture='#'+tx)
    if rot: e['rotation']=dict(origin=rot[2],axis=rot[0],angle=rot[1])
    return e
def model(name,els,extra=None,light=True):
    tx={f['texture'][1:] for e in els for f in e['faces'].values()}
    m=dict(textures={t:('gnomon:item/c_'+t if t in C else 'gnomon:item/'+t) for t in sorted(tx)},elements=els,gui_light='front',
      display=dict(head=dict(translation=[0,0,0],scale=[1,1,1]),gui=dict(rotation=[15,200,0],scale=[.3,.3,.3])))
    m['textures']['particle']=list(m['textures'].values())[0]
    wj(f'{A}/models/item/{name}.json',m); M[name]=m
M={}
def box(cx,y0,y1,w,d,t,cz=8,**k): return el([cx-w/2,y0,cz-d/2],[cx+w/2,y1,cz+d/2],t,**k)
def princess(n,face,hair,g1,g2,trim,style):
    e=[]
    for i,(y0,y1,w,d) in enumerate([(-16,-10,22,20),(-10,-4,18,16),(-4,2,14,12),(2,7,10,8)]):
        e.append(box(8,y0,y1,w,d,g1 if i%2==0 else g2)); e.append(box(8,y0,y0+1,w+.8,d+.8,trim))
        if i<3: e.append(el([6,y0+1,8-d/2-.3],[10,y1,8-d/2],'white' if style!='noon' else 'gold'))
    e+=[box(8,7,8.5,8.6,6,trim),box(8,8.5,17,8,5,g1),box(8,14,17.4,8.8,5.6,g2),box(8,17,19,3,3,'skin')]
    e+=[el([7,13.5,4.9],[9,15.5,5.3],trim)]
    for s in(-1,1):
        x=8+s*6; r=('z',22.5*s,[8+s*4,16.5,8])
        e+=[box(x,8,17.5,3.4,4,g2,rot=r),box(x,5,8,5,5.4,g1,rot=r),box(x,4.4,5.2,5.4,5.8,trim,rot=r),box(x,2,4.6,2,2.4,'skin',rot=r)]
        e.append(box(8+s*5,16.6,18.2,4,6.4,trim))
    e.append(el([4,19,4],[12,27,12],hair,ft=dict(north=face)))
    e+=[el([3.5,25,3.5],[12.5,28,12.5],hair),el([3.4,20,6],[4.2,27,12.6],hair),el([11.8,20,6],[12.6,27,12.6],hair),el([3.5,18,11.6],[12.5,27,13.2],hair)]
    if style=='dawn': e+=[box(8+s*6.2,y,y+3.4,3.4-abs(y-14)*.12,3.2,hair,cz=9) for s in(-1,1) for y in(10,14,18,22)]; pts=[(5,29.5),(8,31.5),(11,29.5)]
    elif style=='dusk': e+=[el([3,-2,12],[13,20,13.8],hair),el([3.4,22,3.2],[6,27,4],hair)]; pts=[(4.5,31),(11.5,31)]
    else: e+=[el([4,4,12],[12,20,14],hair),box(8,28,30,6,6,hair)]; pts=[(4.5,30.5),(6.3,31.2),(8,32),(9.7,31.2),(11.5,30.5)]
    e.append(box(8,26.6,27.8,9.8,9.8,trim))
    for x,y in pts: e.append(el([x-.6,27.5,3],[x+.6,y,4],trim))
    if style=='noon':
        for s in(-1,1): e.append(el([8+s*7-1,-15,12],[8+s*7+1,17,13],'gold',rot=('z',22.5*s,[8+s*7,16,12])))
    model(n,e)
def raster(fn,n,lo,hi,z0,z1):
    st=(hi-lo)/n; out=[]
    for j in range(n):
        i=0
        while i<n:
            t=fn((i+.5)/n*2-1,(j+.5)/n*2-1)
            if t is None: i+=1; continue
            k=i
            while k<n and fn((k+.5)/n*2-1,(j+.5)/n*2-1)==t: k+=1
            out.append(el([lo+i*st,lo+j*st,z0],[lo+k*st,lo+(j+1)*st,z1],t)); i=k
    return out
def star(r_in,c1,c2):
    def f(x,y):
        r=math.hypot(x,y);a=(math.atan2(x,y)/(2*math.pi)*5)%1;a=abs(a-round(a))*2
        lim=1-(1-r_in)*a**.6
        return None if r>lim else(c2 if r<lim*.45 else c1)
    return f
def halo(x,y):
    r=math.hypot(x,y);a=(math.atan2(x,y)/(2*math.pi)*12)%1;a=abs(a-round(a))
    if .55<r<.7: return 'gold'
    if .7<=r<(1 if round(math.atan2(x,y)/(2*math.pi)*12)%2==0 else .87) and a<.2: return 'pale'
def allmodels():
    textures()
    princess('princess_dawn','face_dawn','copper','peach','rose','gold','dawn')
    princess('princess_dusk','face_dusk','ink','plum','violet','silver','dusk')
    princess('princess_noon','face_noon','snow','white','cream','gold','noon')
    e=[]
    for i,(y0,y1,w,d) in enumerate([(-16,-7,20,18),(-7,2,17,14),(2,10,14,11)]):
        e+=[box(8,y0,y1,w,d,'night'),box(8,y0,y0+1.4,w+.8,d+.8,'gold'),el([5,y0+1.4,8-d/2-.4],[11,y1,8-d/2],'ink')]
    e+=[box(8,10,18,13,8,'night'),el([6.5,11,3.4],[9.5,17,4],'gold'),el([-1,-15,12],[17,19,13.5],'red')]
    for s in(-1,1): e+=[box(8+s*8,16,20,7,10,'gold'),box(8+s*8.5,4,16,4.4,5,'ink'),box(8+s*8.5,3,5,5,5.6,'gold'),box(8+s*8.5,0.5,3,3,3.4,'gold2'),el([8+s*10-.7,20,7],[8+s*10+.7,25,9],'pale')]
    e+=[el([3.5,19,3.5],[12.5,28,12.5],'gold2',ft=dict(north='face_king')),el([4.5,13,3.2],[11.5,20,4.4],'snow'),el([3,27,3],[13,28.5,13],'gold')]
    for x,y in[(3.8,31),(6,30),(8,32),(10,30),(12.2,31)]: e+=[el([x-.7,28,3],[x+.7,y,4],'pale')]
    model('king',e)
    e=[box(8,-16,-6,14,13,'brown'),box(8,-6,4,11,10,'olive'),box(8,-7,-5.6,14.5,13.5,'gold2'),box(8,4,5.5,12.5,11.5,'brown')]
    for s in(-1,1): e.append(box(8+s*6.5,-5,3.5,3,4,'olive',rot=('z',22.5*s,[8+s*6,3,8])))
    e+=[box(8,5.5,7,8,8,'iron'),box(8,7,15,5,5,'fire'),box(8,8,13,6,6,'pale'),box(8,15,16.5,9,9,'iron'),box(8,16.5,18,5,5,'iron'),el([7,18,7.5],[9,21,8.5],'gold2')]
    for x in(4.6,11.4):
        for z in(4.6,11.4): e.append(box(x,7,15,1,1,'iron',cz=z))
    e+=[el([6,10,4.8],[7,11.6,5],'black'),el([9,10,4.8],[10,11.6,5],'black')]
    model('keeper',e)
    model('halo',raster(halo,32,-16,32,7.4,8.6)); model('star',raster(star(.42,'gold','pale'),20,0,16,6.8,9.2)); model('star_dark',raster(star(.42,'black','plum'),20,0,16,6.8,9.2))
    sun=lambda a,b:(lambda x,y:(b if math.hypot(x,y)<.5 else a if math.hypot(x,y)<.62 else (a if halo(x,y)=='pale' else None)))
    model('sun_true',raster(sun('gold','pale'),24,-8,24,6.5,9.5)); model('sun_false',raster(sun('iron','silver'),24,-8,24,6.5,9.5))
    model('gong',raster(lambda x,y:(lambda r:None if r>1 else 'gold2' if r>.82 else 'gold' if r>.35 else 'pale')(math.hypot(x,y)),14,0,16,7,9))
    arrow=lambda s,c:(lambda x,y:(c if (abs(x)<.26 and s*y<.1) or (s*y>=.1 and abs(x)<1-s*y) else None))
    model('up',raster(arrow(1,'pale'),14,2,14,7,9)); model('down',raster(arrow(-1,'silver'),14,2,14,7,9))
    model('door',raster(lambda x,y:'brown' if abs(x)<.6 and (y<.5 or math.hypot(x,y-.4)<.6) and not(.2<x<.4 and abs(y)<.12) else 'gold2' if abs(x)<.8 and y<.98 else None,16,0,16,7,9))
    model('crystal',[box(8,2,4,4,4,'fire'),box(8,4,12,6,6,'pale'),box(8,12,15,4,4,'gold'),box(8,15,17,2,2,'pale')])
    model('wick',[box(8,-16,-13,16,16,'gold2'),box(8,-13,14,8,8,'wax'),el([11,2,3],[13,14,6],'wax'),el([3,6,9],[5,14,12],'wax'),box(8,14,17,1.4,1.4,'black'),box(8,16,21,5,5,'fire'),box(8,18,25,3,3,'pale')])
    model('mask',[el([0,0,0],[16,16,16],'ink',ft=dict(north='face_shade')),el([-1,12,-1],[17,16.6,17],'black'),el([-1,0,8],[17,13,17],'black')])
    pl=lambda t:[el([-16,8,-16],[32,8.01,32],t,faces='up down')]
    for t in('decal_target','decal_wave'):
        e=pl(t)
        for f in e[0]['faces'].values(): f['uv']=[0,0,16,16]
        model(t,e)
    model('shadow_hand',[el([4,8,-16],[12,8.01,8],'shadow',faces='up down')])
    model('sunbeam',[el([7,7,-16],[9,9,8],'beam'),el([5.5,5.5,-16],[10.5,10.5,8],'beam_glow')])
    for n in('blade_dawn','blade_dusk','blade_noon'): wj(f'{A}/models/item/{n}.json',dict(parent='minecraft:item/handheld',textures=dict(layer0='gnomon:item/'+n)))
    for n in('invite','skyshard'): wj(f'{A}/models/item/{n}.json',dict(parent='minecraft:item/generated',textures=dict(layer0='gnomon:item/'+n)))
    names=['invite','blade_dawn','blade_dusk','blade_noon','skyshard']+list(M)
    cmd={n:7310001+i for i,n in enumerate(names)}
    wj(OUT+'/assets/minecraft/models/item/carrot_on_a_stick.json',dict(parent='minecraft:item/handheld_rod',textures=dict(layer0='minecraft:item/carrot_on_a_stick'),
      overrides=[dict(predicate=dict(custom_model_data=v),model='gnomon:item/'+n) for n,v in cmd.items()]))
    json.dump(cmd,open('/home/claude/gen/cmd.json','w')); return cmd
if __name__=='__main__': print(len(allmodels()))
