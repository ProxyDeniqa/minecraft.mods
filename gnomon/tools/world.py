import numpy as np,math,random,json
import nbtlib
from nbtlib import tag as T
OUT='/home/claude/mod/data/gnomon/structure/'
R=29;W=59;H=48
class V:
    def __init__(s,seed): s.a=np.zeros((W,H,W),int); s.p=['']; s.r=random.Random(seed)
    def id(s,b):
        if b not in s.p: s.p.append(b)
        return s.p.index(b)
    def set(s,x,y,z,b):
        x,y,z=int(x)+R,int(y)+4,int(z)+R
        if 0<=x<W and 0<=y<H and 0<=z<W: s.a[x,y,z]=s.id(b)
    def get(s,x,y,z): return s.p[s.a[int(x)+R,int(y)+4,int(z)+R]]
    def box(s,x0,y0,z0,x1,y1,z1,b):
        for x in range(x0,x1+1):
            for y in range(y0,y1+1):
                for z in range(z0,z1+1): s.set(x,y,z,b if isinstance(b,str) else s.r.choice(b))
    def disc(s,r0,r1,y0,y1,b,cx=0,cz=0):
        for x in range(-R,R+1):
            for z in range(-R,R+1):
                if r0<=math.hypot(x,z)<r1:
                    for y in range(y0,y1+1): s.set(x+cx,y,z+cz,b if isinstance(b,str) else s.r.choice(b))
# floor mix, floor accent, wall, wall accent, rib, ceiling, lamp
TH=[(['deepslate_tiles']*5+['cracked_deepslate_tiles'],'polished_andesite',['deepslate_bricks']*4+['cracked_deepslate_bricks'],'copper_block','polished_deepslate','black_concrete','ochre_froglight'),
(['polished_blackstone_bricks']*4+['cracked_polished_blackstone_bricks'],'gilded_blackstone',['polished_blackstone_bricks','blackstone'],'gold_block','polished_basalt','black_concrete','shroomlight'),
(['blue_concrete','blue_terracotta'],'lapis_block',['dark_prismarine']*3+['prismarine_bricks'],'sea_lantern','quartz_pillar','blue_concrete','sea_lantern'),
(['smooth_sandstone']*3+['cut_sandstone'],'gold_block',['sandstone','smooth_sandstone'],'chiseled_sandstone','quartz_pillar','cyan_terracotta','ochre_froglight'),
(['grass_block']*5+['moss_block'],'pink_terracotta',['pink_terracotta','white_terracotta'],'pink_concrete','cherry_log','orange_terracotta','pearlescent_froglight'),
(['soul_soil','deepslate_tiles','black_concrete'],'crying_obsidian',['obsidian','blackstone','deepslate_bricks'],'purple_concrete','polished_basalt','black_concrete','verdant_froglight'),
(['light_gray_concrete','white_concrete','calcite'],'amethyst_block',['calcite','diorite'],'amethyst_block','quartz_pillar','purple_concrete','pearlescent_froglight'),
(['crimson_planks']*3+['stripped_crimson_hyphae'],'gold_block',['red_nether_bricks','nether_bricks'],'magenta_concrete','crimson_stem','purple_terracotta','shroomlight'),
(['cyan_terracotta','gray_concrete'],'warped_planks',['warped_planks','dark_prismarine'],'glowstone','warped_stem','gray_concrete','verdant_froglight'),
(['smooth_quartz','white_concrete'],'gold_block',['quartz_bricks'],'gold_block','quartz_pillar','yellow_concrete','ochre_froglight'),
(['polished_blackstone','black_concrete'],'gold_block',['blackstone','polished_blackstone_bricks'],'raw_gold_block','gold_block','black_concrete','sea_lantern')]
PILLAR={'quartz_pillar','polished_basalt','cherry_log','crimson_stem','warped_stem'}
def shell(k):
    v=V(100+k); fl,ac,wa,wc,rib,ce,lamp=TH[k]
    v.disc(0,28.5,-4,-2,'deepslate'); v.disc(0,28.5,-1,-1,fl)
    for x in range(-R,R+1):
        for z in range(-R,R+1):
            r=math.hypot(x,z); a=math.degrees(math.atan2(x,z))%30; da=min(a,30-a)*math.pi/180*r
            if 26.5<=r<28.5:
                for y in range(0,44): v.set(x,y,z,wc if y in(9,10,24,36) and int(math.degrees(math.atan2(x,z))//6)%2==0 else v.r.choice(wa))
            elif 24.5<=r<26.5 and da<1.6:
                for y in range(0,38):
                    b=rib+('[axis=y]' if rib in PILLAR else '')
                    v.set(x,y,z,ac if y in(0,18,37) else b)
    v.disc(0,27,38,40,ce)
    v.disc(22,22.9,-1,-1,ac); v.disc(0,2.5,-1,-1,ac)
    # false stars: lamps on chains
    for i in range(46):
        a=v.r.random()*2*math.pi; r=math.sqrt(v.r.random())*24; x,z=round(r*math.sin(a)),round(r*math.cos(a)); n=v.r.randint(0,6)
        for j in range(n): v.set(x,37-j,z,'chain[axis=y]')
        v.set(x,37-n,z,lamp if v.r.random()<.7 else 'lantern[hanging=true]' if n else lamp)
    return v
def vest(v,k,wall=True):
    ac=TH[k][1]
    for x in range(-22,23):
        for z in range(17,27):
            r=math.hypot(x,z)
            if r>=26.5: continue
            for y in range(0,8): 
                v.set(x,y,z,'')
                if z==17 and wall: v.set(x,y,z,'gray_stained_glass' if x%6 else TH[k][4]+('[axis=y]' if TH[k][4] in PILLAR else ''))
            v.set(x,-1,z,'smooth_quartz' if (x+z)%2 else 'polished_deepslate')
            if wall: v.set(x,8,z,ac if z==17 else 'polished_deepslate')
    if wall:
        for x in(-14,-7,0,7,14): v.set(x,7,22,'lantern[hanging=true]')
    for x in(-14,14): v.set(x,0,20,TH[k][6])
def tree(v,x,z,h,log,leaf):
    for y in range(h): v.set(x,y,z,log+'[axis=y]')
    for dx in range(-3,4):
        for dz in range(-3,4):
            for dy in range(-2,3):
                if dx*dx+dz*dz+dy*dy*2<9.5+v.r.random()*3 and not(dx==dz==0 and dy<1): v.set(x+dx,h+dy,z+dz,leaf+'[persistent=true]')
META={}
def floors():
    vs=[]
    v=shell(0); vest(v,0,False)      # hub: a giant sundial
    v.disc(3,14,-1,-1,['smooth_stone','polished_andesite'])
    for h in range(12):
        a=math.radians(h*30)
        for r in range(9,14): v.set(round(r*math.sin(a)),-1,round(-r*math.cos(a)),'copper_block' if h%3 else 'gold_block')
    for i in range(12): v.box(-1 if i<8 else 0,i,-6-0+i//2,1 if i<8 else 0,i,-1+i//6 if i<9 else 0,'cut_copper' if i%4 else 'gold_block')
    for x,z in((-17,-8),(17,-8),(-17,6),(17,6)): v.box(x-1,0,z-1,x+1,0,z+1,'polished_deepslate'); v.set(x,1,z,'campfire[lit=true]')
    vs.append(v)
    v=shell(1); vest(v,1)
    for i in range(8):
        a=math.radians(22.5+i*45); x,z=round(12*math.sin(a)),round(12*math.cos(a))
        v.box(x-1,0,z-1,x+1,0,z+1,'polished_blackstone'); v.box(x,1,z,x,4,z,'polished_basalt[axis=y]'); v.set(x,5,z,'shroomlight')
    vs.append(v)
    v=shell(2); vest(v,2); v.disc(0,4,0,37,['dark_prismarine','prismarine_bricks']); v.disc(3,4.2,0,37,'dark_prismarine')
    pts=[];a=.45
    for i in range(33):
        cp=i in(10,21,32); s=3 if cp else 2
        r=12; x,z=round(r*math.sin(a)),round(r*math.cos(a)); y=i
        pts.append((x,y,z,s,cp)); a+=3.7/r if not cp else 4.0/r
        if (i+1) in(10,21,32): a+=.4/r
        b='gold_block' if cp else ['sea_lantern','pearlescent_froglight','verdant_froglight','ochre_froglight'][i%4]
        lo=-1 if s==3 else 0
        for dx in range(lo,2):
            for dz in range(lo,2): v.set(x+dx,y,z+dz,b)
        for yy in range(y+7,38):
            if i%5==0 and v.get(x,yy,z)=='' : v.set(x,yy,z,'chain[axis=y]')
    for p,q in zip(pts,pts[1:]):   # verify jump gaps between platform edges
        def rng(c,s): return (c-1,c+2) if s==3 else (c,c+2)
        g=[max(0,max(rng(q[j],q[3])[0]-rng(p[j],p[3])[1],rng(p[j],p[3])[0]-rng(q[j],q[3])[1])) for j in(0,2)]
        assert math.hypot(*g)<=2.5,(p,q,g); META.setdefault('gaps',[]).append(round(math.hypot(*g),1))
    # headroom above the platforms
    for (x,y,z,s,cp) in pts:
        for dy in range(1,6): v.set(x,y+dy,z,'') ; v.set(x+1,y+dy,z,''); v.set(x,y+dy,z+1,''); v.set(x+1,y+dy,z+1,'')
    META['par']=pts; vs.append(v)
    v=shell(3); vest(v,3); v.disc(0,20,-1,-1,'smooth_sandstone'); v.disc(15,16,-1,-1,'gold_block')
    META['dial']=[]
    for h in range(12):
        a=math.radians(h*30); x,z=round(11*math.sin(a)),round(-11*math.cos(a)); META['dial'].append((x,z))
        v.disc(0,2.9,-1,-1,'orange_terracotta' if h%3 else 'red_terracotta',x,z); v.disc(0,1.5,-1,-1,'gold_block' if h%3==0 else 'cut_sandstone',x,z)
    vs.append(v)
    v=shell(4); vest(v,4)
    for x in range(-24,25):
        for z in range(-24,16):
            r=math.hypot(x,z)
            if 3<r<24 and v.r.random()<.13: v.set(x,0,z,v.r.choice(['pink_tulip','orange_tulip','short_grass','allium','azure_bluet','pink_petals[facing=north,flower_amount=4]'])) if v.get(x,-1,z) in('grass_block','moss_block') else 0
    for x,z in((-19,-8),(-12,-17),(12,-17),(19,-8),(-20,5),(20,5)): tree(v,x,z,6,'cherry_log','cherry_leaves')
    vs.append(v)
    v=shell(5); vest(v,5); v.disc(3,4.5,-1,-1,'magma_block' if 0 else 'gold_block'); v.disc(9,9.9,-1,-1,'crying_obsidian')
    for i in range(6):
        a=math.radians(30+i*60); x,z=round(20*math.sin(a)),round(20*math.cos(a))
        if z<14: v.box(x,0,z,x,7+i%3*2,z,'polished_basalt[axis=y]'); v.set(x,8+i%3*2,z,'soul_lantern[hanging=false]')
    vs.append(v)
    v=shell(6); vest(v,6)
    for i in range(14):
        a=v.r.random()*6.28; x,z=round(22*math.sin(a)),round(22*math.cos(a))
        if z<14: v.set(x,0,z,'amethyst_block'); v.set(x,1,z,'amethyst_cluster[facing=up]')
    vs.append(v)
    v=shell(7); vest(v,7)
    for z in range(-23,-14): v.box(-14,-1,z,14,-1,z,'dark_oak_planks' if z<-15 else 'gold_block')
    for x in list(range(-16,-11))+list(range(12,17)): v.box(x,1,-20,x,18,-20,'red_wool' if x%2 else 'red_concrete')
    v.box(-16,17,-20,16,20,-20,['red_wool','red_concrete']); v.box(-16,21,-20,16,21,-20,'gold_block')
    for z in(6,10):
        for s in(-1,1):
            for x in range(10,20,2):
                if math.hypot(x,z)<22: v.set(s*x,0,z,'crimson_stairs[facing=south,half=bottom]')
    vs.append(v)
    v=shell(8); vest(v,8); v.box(-7,0,11,7,5,16,['warped_planks','dark_prismarine']); v.box(-7,0,-20,7,5,-15,['warped_planks','dark_prismarine']); v.box(-7,5,11,7,5,11,'glowstone'); v.box(-7,5,-15,7,5,-15,'glowstone')
    v.box(-2,6,-20,2,6,-18,'gold_block'); v.disc(0,24,-1,-1,'tinted_glass'); v.disc(0,24,-2,-2,['black_concrete']*7+['sea_lantern'])
    vs.append(v)
    v=shell(9); vest(v,9)
    for h in range(24):
        a=math.radians(h*15)
        for r in range(4,22 if h%2==0 else 12): v.set(round(r*math.sin(a)),-1,round(r*math.cos(a)),'gold_block' if h%2==0 else 'yellow_concrete') if round(r*math.cos(a))<17 else 0
    vs.append(v)
    v=shell(10); vest(v,10)
    for i in range(4): v.box(-8+i,i,-23+0,8-i,i,-15-i,'polished_blackstone_bricks' if i%2 else 'gold_block')
    v.box(-2,4,-22,2,11,-22,'gold_block'); v.box(-2,4,-21,-2,6,-19,'gold_block'); v.box(2,4,-21,2,6,-19,'gold_block'); v.box(-1,4,-21,1,4,-19,'red_wool')
    for x in range(-9,10):
        for y in range(4,24):
            r=math.hypot(x,y-14)
            if 5.5<r<7 or(7<=r<9.4 and abs((math.degrees(math.atan2(x,y-14))+15)%30-15)<6): v.set(x,y,-24,'raw_gold_block' if r>7 else 'gold_block')
    for x in range(-9,10):
        for z in range(-24,-14):
            for y in range(0,9):
                if v.get(x,y,z)=='' : v.set(x,y,z,'barrier')
    v.disc(8,9,-1,-1,'gold_block'); v.disc(16,17,-1,-1,'gold_block'); vest(v,10); vs.append(v)
    # summit
    v=V(999); v.disc(0,28.5,-4,-2,['blackstone','deepslate']); v.disc(0,28.5,-1,-1,'grass_block'); v.disc(27,28.5,0,0,['blackstone','polished_blackstone_bricks']); v.disc(27.4,28.3,1,1,'blackstone_wall')
    for h in range(12):
        a=math.radians(h*30+15); n=v.r.randint(4,16)
        for i in range(n):
            t=i/26*1.57; r=27*math.cos(t); v.set(round(r*math.sin(a)),1+i,round(r*math.cos(a)),'gold_block' if i%4==0 else 'polished_blackstone')
    v.disc(0,4.5,-1,-1,'water[level=0]',-12,-8); v.disc(4.5,5.6,-1,-1,'moss_block',-12,-8)
    tree(v,12,-10,7,'oak_log','oak_leaves'); tree(v,-18,8,6,'cherry_log','cherry_leaves'); tree(v,17,9,5,'birch_log','birch_leaves')
    for x in range(-25,26):
        for z in range(-25,26):
            if math.hypot(x,z)<25 and v.get(x,-1,z)=='grass_block' and v.get(x,0,z)=='' and v.r.random()<.12: v.set(x,0,z,v.r.choice(['short_grass','short_grass','oxeye_daisy','cornflower','dandelion']))
    for z in range(-14,25): v.set(0,-1,z,'smooth_quartz');v.set(1,-1,z,'smooth_quartz');v.set(-1,-1,z,'smooth_quartz'); [v.set(q,0,z,'') for q in(-1,0,1)]
    v.box(-3,0,-18,3,0,-14,'smooth_quartz')
    for x in range(-5,6): v.set(x,0,22,'') ; v.set(x,0,21,'')
    vs.append(v); return vs
def parse(b):
    n,_,s=b.partition('['); return n,dict(q.split('=') for q in s[:-1].split(',')) if s else {}
def write(v,n):
    idx=np.argwhere(v.a>0); used=sorted({int(v.a[tuple(i)]) for i in idx}-{v.p.index('')} ); mp={u:i for i,u in enumerate(used)}
    pal=[]
    for u in used:
        nm,pr=parse(v.p[u]); c=T.Compound(Name=T.String('minecraft:'+nm))
        if pr: c['Properties']=T.Compound({k:T.String(x) for k,x in pr.items()})
        pal.append(c)
    bl=[T.Compound(pos=T.List[T.Int]([T.Int(int(q)) for q in i]),state=T.Int(mp[int(v.a[tuple(i)])])) for i in idx if int(v.a[tuple(i)]) in mp]
    f=nbtlib.File({'':T.Compound(dict(DataVersion=T.Int(3955),size=T.List[T.Int]([T.Int(W),T.Int(H),T.Int(W)]),palette=T.List[T.Compound](pal),blocks=T.List[T.Compound](bl),entities=T.List[T.Compound]([])))},gzipped=True)
    import os; os.makedirs(OUT,exist_ok=True); f.save(OUT+n+'.nbt'); return len(bl)
def check(vs):
    B={b['name']:b for b in json.load(open('/home/claude/ref/node_modules/minecraft-data/minecraft-data/data/pc/1.21.1/blocks.json'))}
    for v in vs:
        for b in v.p[1:]:
            if not b: continue
            n,p=parse(b); assert n in B,n
            st={s['name']:s for s in B[n]['states']}
            for k,x in p.items(): assert k in st and (st[k]['type']=='bool' or x in map(str,st[k].get('values',range(st[k]['num_values'])))),(b,st.get(k))
if __name__=='__main__':
    vs=floors(); check(vs)
    for i,v in enumerate(vs): print(i,write(v,f'f{i}'))
    json.dump(META,open('/home/claude/gen/meta.json','w'))
    import pickle; pickle.dump([(v.a,v.p) for v in vs],open('/home/claude/gen/v.pkl','wb'))
