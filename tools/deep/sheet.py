"""Лист блоков двух слоёв: python3 tools/deep/sheet.py [выход.png] [scene1|scene2]"""
import sys,numpy as np,cv2
from PIL import Image,ImageDraw,ImageFont
from math import *
from scene import *;from trees import *
W=1500
FD='/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf';fnt=lambda s,b=0:ImageFont.truetype(FD%('-Bold' if b else ''),s)
def ground(k,hf,S,top,low,rock,sand,water,wl,cut):
    w={};r=np.random.default_rng(k)
    for x in range(S[0]):
        for z in range(S[1]):
            h=int(hf(x,z))
            for y in range(-4,h+1):
                rk=cut(x,z);d=h-y
                n=(f'{rock}{r.integers(0,4)}' if d>2 or rk else low if d else (sand if h<=wl+1 else f'{top}{r.integers(0,4)}'))
                w[x,y,z]=n
            for y in range(h+1,wl+1): w[x,y,z]=water
    return w
def top(w,x,z):
    y=60
    while w.get((x,y,z),'')[:4] not in('felt','moss','wind','hums','clay','silt','mica','porc','anci','pipe','wate'): y-=1
    return y+1
def put(w,x,z,n,dy=0): w[x,top(w,x,z)+dy,z]=n
def scatter(w,seed,S,items,tops,n):
    r=np.random.default_rng(seed)
    for _ in range(n):
        x,z=r.integers(0,S[0]),r.integers(0,S[1]);y=top(w,x,z)
        if w[x,y-1,z].rstrip('0123456789') in tops: w[x,y,z]=items[r.integers(len(items))]
def man(w,x,z): y=top(w,x,z);w[x,y,z]='man_b';w[x,y+1,z]='man_t'
def scene1():
    S=(58,38);hf=lambda x,z:2+6*exp(-((x-47)**2/190+(z-7)**2/110))+4.5*exp(-((x-12)**2/110+(z-9)**2/90))+.8*sin(x*.3+z*.2)-6.5*exp(-((x-37)**2/120+(z-36)**2/60))
    w=ground(1,hf,S,'felt','clay','windstone','mica_sand','water1',0,lambda x,z:(x-54)**2+(z-6)**2<26)
    for x in(47,51,55):
        for y in range(top(w,x,18),13): w[x,y,18]='ancient_column'
    for x in range(47,53): w[x,13,18]='ancient_plate'
    put(w,49,21,'drum');put(w,53,20,'windstone_bricks');put(w,54,20,'windstone_bricks');put(w,54,20,'ancient_plate')
    sail_tree(w,11,top(w,11,10),10,27,3);sail_tree(w,33,top(w,33,8),8,20,8);sail_tree(w,6,top(w,6,30),30,14,5)
    knot_tree(w,22,top(w,22,24),24,4);knot_tree(w,42,top(w,42,22),22,9);knot_tree(w,20,top(w,20,4),4,2)
    man(w,32,23);scatter(w,5,S,['plume','plume','plume','amber_buds'],('felt',),190);return w
def scene2():
    S=(58,38);hf=lambda x,z:2+4*exp(-((x-6)**2/90+(z-6)**2/90))+3.5*exp(-((x-52)**2/80+(z-9)**2/90))+.8*sin(x*.25-z*.3)-6*exp(-((x-26)**2/130+(z-37)**2/50))
    w=ground(2,hf,S,'moss','silt','humstone','porcelain_crumb','water2',0,lambda x,z:(x-55)**2+(z-7)**2<28)
    bell_tree(w,19,top(w,19,12),12,29,1,[(0.25,8,2,3,5,.93),(3.0,8,3,3,5,.86),(1.45,7,5,2,4,.8),(5.0,7,1,2,4,.98)])
    bell_tree(w,43,top(w,43,14),14,20,4,[(.2,6,1,2,4,.95),(2.7,6,2,2,4,.85),(1.5,5,4,2,3,.75)])
    tube_tree(w,32,top(w,32,20),20,1);tube_tree(w,8,top(w,8,27),27,3);tube_tree(w,51,top(w,51,25),25,6)
    for x in range(53,57): put(w,x,18,'ancient_tile')
    for j in range(6): put(w,55,19,'pipe')
    put(w,53,20,'bell2');put(w,47,28,'ancient_tile')
    man(w,37,27);scatter(w,6,S,['string_grass','string_grass','lantern_shroom','sporer'],('moss',),170);return w
SC={1:(scene1,dict(lit=(.78,.68,.50),amb=(.50,.53,.58),fog=(206,214,204),f=(60,190),bloom=.7),((226,228,214),(178,194,184))),
    2:(scene2,dict(lit=(.72,.62,.58),amb=(.68,.64,.66),fog=(112,96,98),f=(55,190),bloom=1.,sun=(.45,.8,.5)),((150,126,124),(58,52,58)))}
def grad(w,h,a,b): t=np.linspace(0,1,h)[:,None,None];return np.broadcast_to((np.array(a)*(1-t)+np.array(b)*t),(h,w,3)).astype(np.uint8).copy()
def comp(bg,o,g): a=o[...,3:]/255.;return np.clip(bg*(1-a)+o[...,:3]+g,0,255).astype(np.uint8)
def scene(k,h=900):
    f,kw,sky=SC[k];o,g=render(f(),W,h,*[((74,26,72),(24,14.2,14.5),33),((30,21,92),(29.5,15.2,14),31)][k-1],**kw);return comp(grad(W,h,*sky),o,g)
def icon(w,size,bg,k,zoom=1.):
    kw=dict(SC[k][1]);kw['f']=(1e6,2e6);kw['sun']=(.35,.75,.62);p=np.array(list(w));c=(p.min(0)+p.max(0)+1)/2;e=c+np.array((-.72,.62,1.))*40;r=max(1.,np.linalg.norm(p.max(0)+1-p.min(0))/sqrt(3))
    o,g=render(w,size[0],size[1],e,c,2.75*r/zoom,3,**kw);return comp(bg,o,g)
C=lambda n:{(0,0,0):n}
def wood(s):
    d={(0,0,0):s+'_door_b',(0,1,0):s+'_door_t',(1,0,0):s+'_stairs',(1,1,0):s+'_fence',(2,0,0):s+'_slab',(2,1,0):s+'_fence2'};del d[2,1,0];del d[1,1,0]
    d[2,0,0]=s+'_fence2';d[1,0,0]=s+'_fence' ;return d
def set2(a,b): return {(0,0,0):a,(1,0,0):b}
def tuft(g,n): return {(0,0,0):g,(0,1,0):n}
SAILI={(0,y,x):('yard' if y==2 else f'sail1@8_12' if y else f'sail_hem@4_12') for x in range(2) for y in range(3)}
CUPI={};cup(CUPI,0,0,0,2,3)
CELLS={1:[('Ветрокамень',{(x,y,0):f'windstone{x+2*y}' for x in(0,1) for y in(0,1)}),('Сколотый',C('windstone_chipped')),('Гладкий',C('windstone_smooth')),('Кирпич',C('windstone_bricks')),('Войлочник',C('felt0')),('Костяная глина',C('clay')),
 ('Слюдяной песок',C('mica_sand')),('Парусное: ствол',C('sail_log')),('Доски',C('sail_planks')),('Полотнище',SAILI),('Дверь и забор',wood('sail')),('Ступени, плита',set2('sail_stairs','sail_slab')),
 ('Узловник: ствол',C('knot_log')),('Доски',C('knot_planks')),('Крона',C('knot_leaves')),('Дверь и забор',wood('knot')),('Ковыль-пух',tuft('felt1','plume')),('Янтарные почки',tuft('felt2','amber_buds')),
 ('Вьюн-якорь',{(0,0,0):'windstone0',(0,1,0):'windstone1',(0,0,1):'anchor_vine',(0,1,1):'anchor_vine'}),('Слюда ветра',C('wind_mica_ore')),('Трос в породе',C('cable_ore')),('Плита, колонна',{(0,0,0):'ancient_plate',(1,0,0):'ancient_column',(1,1,0):'ancient_column'}),('Решётка',C('ancient_grate')),('Барабан лебёдки',C('drum'))],
2:[('Гулкий камень',{(x,y,0):f'humstone{x+2*y}' for x in(0,1) for y in(0,1)}),('Сколотый',C('humstone_chipped')),('Гладкий',C('humstone_smooth')),('Кирпич',C('humstone_bricks')),('Сажа-мох',C('moss0')),('Угольный ил',C('silt')),
 ('Фарфор. крошка',C('porcelain_crumb')),('Колокольное: ствол',C('bell_log')),('Доски',C('bell_planks')),('Чаша кроны',CUPI),('Дверь и забор',wood('bell')),('Ступени, плита',set2('bell_stairs','bell_slab')),
 ('Трубчатник: ствол',{(0,0,0):'tube_log',(0,1,0):'tube_log'}),('Доски',C('tube_planks')),('Дверь и забор',wood('tube')),('Гриб-фонарь',tuft('moss1','lantern_shroom')),('Струнная трава',tuft('moss2','string_grass')),('Споровик',tuft('moss3','sporer')),
 ('Звонкая медь',C('ringing_copper_ore')),('Серый фарфор',C('grey_porcelain_ore')),('Плитка',C('ancient_tile')),('Труба',{(0,0,0):'pipe',(0,1,0):'pipe'}),('Колокола',{(0,0,0):'bell0',(1,0,0):'bell1',(2,0,0):'bell2'}),('Сердце чаши',C('cup_heart'))]}
TH={1:((236,234,222),(214,216,200),(58,56,46),(120,116,98)),2:((38,35,39),(74,67,71),(245,236,231),(196,172,168))}
def layer(k):
    bg,cell,ink,dim=TH[k];cw,ch=250,232;top_=130;sh=900;H=top_+sh+20+4*ch+20;im=np.zeros((H,W,3),np.uint8);im[:]=bg;im[top_:top_+sh]=scene(k,sh)
    for i,(n,w) in enumerate(CELLS[k]):
        x=i%6*cw+6;y=top_+sh+20+i//6*ch+4;b=np.zeros((180,cw-12,3),np.uint8);b[:]=cell;im[y:y+180,x:x+cw-12]=icon(w,(cw-12,180),b,k,1.62 if len(w)==1 else 1.5)
    I=Image.fromarray(im);d=ImageDraw.Draw(I)
    t,s=[('СЛОЙ 1 · КРОМКА','светлая земля ветра'),('СЛОЙ 2 · ЗВОННИЦА','пепел и раковина')][k-1]
    d.text((30,32),t,ink,fnt(56,1));d.text((W-30,52),s,dim,fnt(34),anchor='ra')
    for i,(n,w) in enumerate(CELLS[k]): 
        z=26
        while fnt(z).getlength(n)>cw-8:z-=1
        d.text((i%6*cw+cw//2,top_+sh+20+i//6*ch+206),n,ink,fnt(z),anchor='mm')
    return I
if __name__=='__main__':
    out=sys.argv[1]
    if len(sys.argv)>2: Image.fromarray(scene(int(sys.argv[2][-1]))).save(out)
    else:
        a=[layer(1),layer(2)];I=Image.new('RGB',(W,sum(i.height for i in a)));y=0
        for i in a: I.paste(i,(0,y));y+=i.height
        I.save(out);print(I.size)
