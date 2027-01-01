"""Выгружает блоки слоёв 1 и 2 в мод deepwell: текстуры, модели, добыча, рецепты, метки, названия.
python3 tools/deep/export.py  (нужен ~/g из tools/game/setup.sh: двери, заборы и ступени берут форму у ванильных файлов)"""
import json,os,sys,zipfile,numpy as np
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,H)
from tex import T,BR,SW,KN,BONE,SOOT,VERD,TURQ,CU
R=H+'/../../deepwell/src/main/resources';A=R+'/assets/deepwell';D=R+'/data/deepwell';M=R+'/data/minecraft'
Z=zipfile.ZipFile(os.path.expanduser('~/g/neoforge-21.1.249-client-extra.jar'));NAMES=set(Z.namelist())
def w(p,o):
    os.makedirs(os.path.dirname(p),exist_ok=True);open(p,'w').write(o if isinstance(o,str) else json.dumps(o,ensure_ascii=False,indent=1))
def png(n,a,f='block'):
    p=f'{A}/textures/{f}/{n}.png';os.makedirs(os.path.dirname(p),exist_ok=True);Image.fromarray(np.ascontiguousarray(a[...,:4]).astype('u1')).save(p)
B=lambda n:'deepwell:block/'+n
def model(n,parent,rt=None,**t):
    o={'parent':parent if ':' in parent else 'minecraft:block/'+parent,'textures':{k:B(v) for k,v in t.items()}}
    if rt:o['render_type']='minecraft:'+rt
    w(f'{A}/models/block/{n}.json',o)
def item(n,parent=None,layer=None):
    w(f'{A}/models/item/{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':layer}} if layer else {'parent':B(parent or n)})
def state(n,v): w(f'{A}/blockstates/{n}.json',v)
def one(n): state(n,{'variants':{'':{'model':B(n)}}})
def drop(n,what=None): w(f'{D}/loot_table/blocks/{n}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'deepwell:'+(what or n)}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
def recipe(n,o): w(f'{D}/recipe/{n}.json',o)
def many(n,ms): state(n,{'variants':{'':[{'model':B(m)} for m in ms]}})
TAG={}
def tag(t,*n): TAG.setdefault(t,[]).extend('deepwell:'+i for i in n)
def like(van,own,old,new,tags=()):
    """Взять у ванили форму блока van и сделать свой own: old -> new в именах."""
    def sub(s):
        for ns in('minecraft:','minecraft:block/','minecraft:item/'): s=s.replace('"'+ns+old,'"'+ns.replace('minecraft','deepwell')+new)
        return s
    s=sub(Z.read(f'assets/minecraft/blockstates/{van}.json').decode());w(f'{A}/blockstates/{own}.json',s)
    for f in NAMES:
        b=f.rsplit('/',1)[-1][:-5]
        if f.startswith('assets/minecraft/models/block/'+van) and (b==van or b[len(van)] == '_') and not(van.endswith('fence') and 'gate' in b): w(f'{A}/models/block/{own+b[len(van):]}.json',sub(Z.read(f).decode()))
    w(f'{A}/models/item/{own}.json',sub(Z.read(f'assets/minecraft/models/item/{van}.json').decode()))
    w(f'{D}/loot_table/blocks/{own}.json',sub(Z.read(f'data/minecraft/loot_table/blocks/{van}.json').decode()))
    s=json.loads(sub(Z.read(f'data/minecraft/recipe/{van}.json').decode()));recipe(own,s)
    for t in tags: tag(t,own)
# ---- камень
for i in range(4):
    png(f'windstone{i}',T[f'windstone{i}']);png(f'windstone_top{i}',T[f'windstone_top{i}']);model(f'windstone{i}','cube_column',side=f'windstone{i}',end=f'windstone_top{i}')
many('windstone',[f'windstone{i}' for i in range(4)]);item('windstone','windstone0');drop('windstone')
many('vault_stone',[f'windstone{i}' for i in range(4)]);item('vault_stone','windstone1');drop('vault_stone','windstone')
for n in 'windstone_chipped windstone_smooth windstone_bricks clay mica_sand sail_planks knot_planks ancient_plate'.split():
    q={'clay':'bone_clay'}.get(n,n);png(q,T[n]);model(q,'cube_all',all=q);one(q);item(q);drop(q)
for n in('wind_mica_ore','cable_ore'): png(n,T[n]);model(n,'cube_column',side=n,end='windstone_top0');one(n);item(n);drop(n)
# ванильные stairs/wall ищут текстуру по имени блока cobblestone, у windstone она зовётся windstone0
for b in('windstone','windstone_chipped','windstone_smooth','windstone_bricks'):
    for k in('stairs','slab','wall'): like(f'cobblestone_{k}',f'{b}_{k}','cobblestone',b,(f'block:{k}s',f'item:{k}s','block:mineable/pickaxe'))
png('windstone',T['windstone1']);model('windstone','cube_all',all='windstone')
tag('block:mineable/pickaxe','windstone','vault_stone','windstone_chipped','windstone_smooth','windstone_bricks','ancient_plate','ancient_column','ancient_grate','wind_mica_ore','cable_ore')
tag('item:stone_tool_materials','windstone','windstone_chipped');tag('item:stone_crafting_materials','windstone','windstone_chipped')
def shaped(n,rows,key,c): recipe(n,{'type':'minecraft:crafting_shaped','category':'building','pattern':rows,'key':{k:{'item':'deepwell:'+v} for k,v in key.items()},'result':{'id':'deepwell:'+n,'count':c}})
shaped('windstone_bricks',['##','##'],{'#':'windstone'},4);shaped('ancient_plate',['##','##'],{'#':'windstone_smooth'},4);shaped('ancient_column',['#','#'],{'#':'windstone_smooth'},2)
recipe('windstone_smooth',{'type':'minecraft:smelting','category':'blocks','ingredient':{'item':'deepwell:windstone'},'result':{'id':'deepwell:windstone_smooth'},'experience':.1,'cookingtime':200})
recipe('windstone_chipped',{'type':'minecraft:stonecutting','ingredient':{'item':'deepwell:windstone'},'result':{'id':'deepwell:windstone_chipped','count':1}})
# ---- почва
for i in range(4): png(f'felt_top{i}',T[f'felt_top{i}'])
for i in range(3): png(f'felt_side{i}',T[f'felt_side{i}'])
for i in range(4): model(f'felt{i}','cube_bottom_top',top=f'felt_top{i}',bottom='bone_clay',side=f'felt_side{i%3}')
many('felt',[f'felt{i}' for i in range(4)]);item('felt','felt0');drop('felt','bone_clay')
tag('block:mineable/shovel','felt','bone_clay','mica_sand');tag('block:dirt','felt','bone_clay')
# ---- дерево
wood=[('sail',SW),('knot',KN)]
def lumber(s,rim,hollow=False):
    if not hollow: png(s+'_log',T[s+'_log']);png(s+'_log_top',T[s+'_log_top']);model(s+'_log','cube_column',side=s+'_log',end=s+'_log_top');model(s+'_log_horizontal','cube_column_horizontal',side=s+'_log',end=s+'_log_top')
    if not hollow: state(s+'_log',{'variants':{'axis=x':{'model':B(s+'_log_horizontal'),'x':90,'y':90},'axis=y':{'model':B(s+'_log')},'axis=z':{'model':B(s+'_log_horizontal'),'x':90}}})
    if not hollow: item(s+'_log');
    drop(s+'_log');tag('block:logs_that_burn',s+'_log');tag('item:logs_that_burn',s+'_log');tag('block:planks',s+'_planks');tag('item:planks',s+'_planks');tag('block:mineable/axe',s+'_planks')
    recipe(s+'_planks',{'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':f'deepwell:{s}_log'}],'result':{'id':f'deepwell:{s}_planks','count':4}})
    t,b=T[s+'_door_t'],T[s+'_door_b'];png(s+'_door_top',t);png(s+'_door_bottom',b)
    d=np.zeros((16,16,4),'u1');d[:8,4:12]=t[::2,::2,:4];d[8:,4:12]=b[::2,::2,:4];png(s+'_door',d,'item')
    q=T[s+'_planks'].copy()
    for i in(0,15): q[i,:,:3]=rim;q[:,i,:3]=rim
    for y in(4,5,10,11):
        for x in list(range(3,7))+list(range(9,13)): q[y,x]=0
    png(s+'_trapdoor',q)
    for k,g in(('stairs','wooden_stairs'),('slab','wooden_slabs'),('fence','wooden_fences'),('fence_gate','fence_gates'),('door','wooden_doors'),('trapdoor','wooden_trapdoors')): like('oak_'+k,f'{s}_{k}','oak',s,('block:'+g,'block:mineable/axe') if k=='fence_gate' else ('block:'+g,'item:'+g))
    for k in('door_bottom_left','door_bottom_left_open','door_bottom_right','door_bottom_right_open','door_top_left','door_top_left_open','door_top_right','door_top_right_open','trapdoor_bottom','trapdoor_top','trapdoor_open'):
        p=f'{A}/models/block/{s}_{k}.json';o=json.load(open(p));o['render_type']='minecraft:cutout';w(p,o)
for s,pal in wood: png(s+'_planks',T[s+'_planks']);lumber(s,BR[1])
# полотнище: кусок ткани от from до to по ходу ветра (+X), шаг 4 точки
for i in range(3): png(f'sail{i}',T[f'sail{i}'])
png('sail_hem',T['sail_hem']);v={}
for a in range(4):
    for b in range(1,5):
        for h in(0,1):
            k=f'from={a},hem={"true" if h else "false"},to={b}';x,y=(a,b) if b>a else (a,a+1);ms=[]
            for n in(['sail_hem'] if h else['sail0','sail1','sail2']):
                m=f'{n}_{x}_{y}';ms.append({'model':B(m)});f={s:{'texture':'#t','uv':u} for s,u in dict(east=[0,0,16,16],west=[0,0,16,16],up=[x*4,0,y*4,16],down=[x*4,0,y*4,16],north=[16-y*4,0,16-x*4,16],south=[x*4,0,y*4,16]).items()}
                w(f'{A}/models/block/{m}.json',{'parent':'minecraft:block/block','render_type':'minecraft:cutout','ambientocclusion':False,'textures':{'t':B(n),'particle':B(n)},'elements':[{'from':[x*4,0,0],'to':[y*4,16,16],'faces':f}]})
            v[k]=ms
state('sail_cloth',{'variants':v});item('sail_cloth',layer=B('sail0'));drop('sail_cloth')
L=B('sail_log');E=B('sail_log_top')
w(f'{A}/models/block/yard.json',{'parent':'minecraft:block/block','textures':{'t':L,'e':E,'particle':L},'elements':[{'from':[3,0,0],'to':[9,6,16],'faces':{**{s:{'texture':'#t','uv':[0,0,6,16],'rotation':90} for s in('east','west')},**{s:{'texture':'#t','uv':[3,0,9,16]} for s in('up','down')},**{s:{'texture':'#e','uv':[3,3,9,9]} for s in('north','south')}}}]})
one('yard');item('yard');drop('yard');tag('block:mineable/axe','yard','drum')
png('knot_leaves',T['knot_leaves']);model('knot_leaves','cube_all','cutout_mipped',all='knot_leaves');one('knot_leaves');item('knot_leaves');drop('knot_leaves');tag('block:leaves','knot_leaves');tag('block:mineable/hoe','knot_leaves')
for n in('plume',): png(n,T[n]);model(n,'cross','cutout',cross=n);one(n);item(n,layer=B(n));drop(n)
png('anchor_vine',T['anchor_vine']);model('anchor_vine','ladder','cutout',texture='anchor_vine',particle='anchor_vine')
state('anchor_vine',{'variants':{f'facing={f}':{'model':B('anchor_vine'),'y':y} for f,y in(('north',0),('east',90),('south',180),('west',270))}});item('anchor_vine',layer=B('anchor_vine'));drop('anchor_vine');tag('block:climbable','anchor_vine')
# ---- древние
png('ancient_column',T['ancient_column']);png('ancient_column_top',T['ancient_column_top']);png('drum_side',T['drum_side']);png('drum_end',T['drum_end'])
for n,s,e in(('ancient_column','ancient_column','ancient_column_top'),('drum','drum_side','drum_end')):
    model(n,'cube_column',side=s,end=e);model(n+'_horizontal','cube_column_horizontal',side=s,end=e)
    state(n,{'variants':{'axis=x':{'model':B(n+'_horizontal'),'x':90,'y':90},'axis=y':{'model':B(n)},'axis=z':{'model':B(n+'_horizontal'),'x':90}}});item(n);drop(n)
png('ancient_grate',T['ancient_grate'])
g=lambda s:s.replace('minecraft:block/glass_pane','deepwell:block/ancient_grate')
w(f'{A}/blockstates/ancient_grate.json',g(Z.read('assets/minecraft/blockstates/glass_pane.json').decode()))
for k in('post','side','side_alt','noside','noside_alt'): model('ancient_grate_'+k,'template_glass_pane_'+k,'cutout',pane='ancient_grate',edge='ancient_grate')
item('ancient_grate',layer=B('ancient_grate'));drop('ancient_grate')
# ==== слой 2 «Звонница»
for i in range(4):
    png(f'humstone{i}',T[f'humstone{i}']);model(f'humstone{i}','cube_all',all=f'humstone{i}')
for n,d in(('humstone',None),('toll_vault_stone','humstone')): many(n,[f'humstone{i}' for i in range(4)]);item(n,'humstone0');drop(n,d)
for n in 'humstone_chipped humstone_smooth humstone_bricks silt porcelain_crumb bell_planks tube_planks ancient_tile ringing_copper_ore grey_porcelain_ore cup'.split():
    q={'silt':'coal_silt','cup':'bell_cup'}.get(n,n);png(q,T[n]);model(q,'cube_all',all=q);one(q);item(q);drop(q)
for b in('humstone','humstone_chipped','humstone_smooth','humstone_bricks'):
    for k in('stairs','slab','wall'): like(f'cobblestone_{k}',f'{b}_{k}','cobblestone',b,(f'block:{k}s',f'item:{k}s','block:mineable/pickaxe'))
png('humstone',T['humstone1']);model('humstone','cube_all',all='humstone')
tag('block:mineable/pickaxe','humstone','toll_vault_stone','humstone_chipped','humstone_smooth','humstone_bricks','ancient_tile','ancient_pipe','ringing_copper_ore','grey_porcelain_ore','bell_small','bell_medium','bell_large')
tag('item:stone_tool_materials','humstone','humstone_chipped');tag('item:stone_crafting_materials','humstone','humstone_chipped')
shaped('humstone_bricks',['##','##'],{'#':'humstone'},4);shaped('ancient_tile',['##','##'],{'#':'porcelain_crumb'},4)
recipe('humstone_smooth',{'type':'minecraft:smelting','category':'blocks','ingredient':{'item':'deepwell:humstone'},'result':{'id':'deepwell:humstone_smooth'},'experience':.1,'cookingtime':200})
recipe('humstone_chipped',{'type':'minecraft:stonecutting','ingredient':{'item':'deepwell:humstone'},'result':{'id':'deepwell:humstone_chipped','count':1}})
# сажа-мох: тёмный и разгоревшийся от шага
for i in range(4):
    a=T[f'moss_top{i}'];png(f'soot_moss_top{i}',a);l=a.astype(float);m=l[...,:3].mean(2);k=(m>np.percentile(m,45))[...,None]
    l[...,:3]=np.where(k,l[...,:3]*.45+np.array(TURQ[2])*.5,l[...,:3]*1.35);png(f'soot_moss_lit{i}',np.clip(l,0,255))
for i in range(3): png(f'soot_moss_side{i}',T[f'moss_side{i}'])
for i in range(4):
    for k,t in(('','top'),('_lit','lit')): model(f'soot_moss{k}{i}','cube_bottom_top',top=f'soot_moss_{t}{i}',bottom='coal_silt',side=f'soot_moss_side{i%3}')
state('soot_moss',{'variants':{f'lit={v}':[{'model':B(f'soot_moss{k}{i}')} for i in range(4)] for v,k in(('false',''),('true','_lit'))}});item('soot_moss','soot_moss0');drop('soot_moss','coal_silt')
tag('block:mineable/shovel','soot_moss','coal_silt','porcelain_crumb');tag('block:dirt','soot_moss','coal_silt')
lumber('bell',VERD[1]);lumber('tube',VERD[1],True)
def boxes(n,tx,bs,rt=None,**kw):
    """bs: (от, до, {грани: имя}). Развёртку игра берёт по месту коробки сама."""
    o={'parent':'minecraft:block/block','textures':{k:B(v) for k,v in tx.items()},'elements':[{'from':list(a),'to':list(b),'faces':{f:{'texture':'#'+t} for f,t in fs.items()},**kw} for a,b,fs in bs]}
    if rt:o['render_type']='minecraft:'+rt
    w(f'{A}/models/block/{n}.json',o)
SIX=('north','south','east','west','up','down');four=SIX[:4];al=lambda t,f=SIX:{k:t for k in f}
def hollow(n,side,inn,a):
    b=16-a;png(n,T[side]);png(n+'_in',T[inn])
    boxes(n,{'t':n,'i':n+'_in','particle':n},[((a,0,a),(b,16,b),al('t',four)),((a+2,.02,a+2),(b-2,15.98,b-2),al('i',('up','down')))]+[(p,q,al('t',('up','down'))) for p,q in(((a,0,a),(b,16,a+2)),((a,0,b-2),(b,16,b)),((a,0,a+2),(a+2,16,b-2)),((b-2,0,a+2),(b,16,b-2)))])
    state(n,{'variants':{'axis=x':{'model':B(n),'x':90,'y':90},'axis=y':{'model':B(n)},'axis=z':{'model':B(n),'x':90}}});item(n);drop(n)
hollow('tube_log','tube_log','tube_in',3);hollow('ancient_pipe','pipe','pipe_in',2);shaped('ancient_pipe',['#','#','#'],{'#':'ancient_tile'},3)
boxes('bell_twig',{'t':'bell_log','particle':'bell_log'},[((6,0,6),(10,16,10),al('t'))]);one('bell_twig');item('bell_twig');drop('bell_twig');tag('block:mineable/axe','bell_twig')
# край чаши и сердце светятся сами: свечение - вторым слоем той же грани
def shine(t):
    a=t.copy();a[a[...,4]==0]=0;return a
def glow(n,base,bs):
    png(n,T[base]);png(n+'_glow',shine(T[base]))
    el=[]
    for k,e in(('t',{}),('g',{'neoforge_data':{'block_light':15,'sky_light':15,'ambient_occlusion':False}})):
        for a,b,fs in bs: el.append({'from':a,'to':b,'faces':{f:{'texture':'#'+k,'uv':[0,0,16,16]} for f in fs},**({'shade':False} if k=='g' else {}),**e})
    return el
el=glow('bell_cup_rim','cup_rim',[([0,0,0],[16,16,16],four)]);w(f'{A}/models/block/bell_cup_rim.json',{'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{'t':B('bell_cup_rim'),'g':B('bell_cup_rim_glow'),'particle':B('bell_cup_rim')},'elements':el});one('bell_cup_rim');item('bell_cup_rim');drop('bell_cup_rim')
png('cup_heart',T['cup_heart']);model('cup_heart','cube_all',all='cup_heart');one('cup_heart');item('cup_heart');drop('cup_heart');tag('block:mineable/hoe','bell_cup','bell_cup_rim','cup_heart')
for n,q in(('bell_cup','bell_cup'),('bell_cup_rim',None)): # чаша просвечивает: своя яркость не ниже 8
    p=f'{A}/models/block/{n}.json'
    if q: o={'parent':'minecraft:block/block','textures':{'t':B(q),'particle':B(q)},'elements':[{'from':[0,0,0],'to':[16,16,16],'faces':{f:{'texture':'#t','cullface':f} for f in SIX},'neoforge_data':{'block_light':8}}]}
    else: o=json.load(open(p));o['elements'][0]['neoforge_data']={'block_light':10}
    w(p,o)
R45={'origin':[8,8,8],'axis':'y','angle':45,'rescale':True}
for n in('lantern_shroom','sporer'):
    el=[{**e,'rotation':R45,'shade':False} for e in glow(n,n,[([.8,0,8],[15.2,16,8],('north','south')),([8,0,.8],[8,16,15.2],('east','west'))])]
    w(f'{A}/models/block/{n}.json',{'ambientocclusion':False,'render_type':'minecraft:cutout','textures':{'t':B(n),'g':B(n+'_glow'),'particle':B(n)},'elements':el});one(n);item(n,layer=B(n));drop(n)
png('string_grass',T['string_grass']);model('string_grass','cross','cutout',cross='string_grass');one('string_grass');item('string_grass',layer=B('string_grass'));drop('string_grass')
png('chime',T['bell'])
for n,k in(('bell_small',.5),('bell_medium',.75),('bell_large',1.12)):
    bs=[((8-r*k,16-(14-y0)*k,8-r*k),(8+r*k,16-(14-y1)*k,8+r*k),al('t')) for r,y0,y1 in((6,2,4),(5,4,8),(4,8,11.5),(2.5,11.5,13))]
    bs+=[((8-k,16-k,8-k),(8+k,16,8+k),al('p')),((8-1.4*k,16-13.4*k,8-1.4*k),(8+1.4*k,16-11*k,8+1.4*k),al('t'))]
    boxes(n,{'t':'chime','p':'ancient_pipe','particle':'chime'},bs);one(n);item(n);drop(n)
# ==== энергия
for n in('amber_buds','amber_buds_picked'): png(n,T[n]);model(n,'cross','cutout',cross=n)
state('amber_buds',{'variants':{'picked=false':{'model':B('amber_buds')},'picked=true':{'model':B('amber_buds_picked')}}});item('amber_buds',layer=B('amber_buds'))
I=lambda n:{'type':'minecraft:item','name':'deepwell:'+n}
SILK={'condition':'minecraft:match_tool','predicate':{'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}};CUT={'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}
LUCK={'function':'minecraft:apply_bonus','enchantment':'minecraft:fortune','formula':'minecraft:ore_drops'};cnt=lambda a,b:{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':a,'max':b}}
def loot(n,whole,what): w(f'{D}/loot_table/blocks/{n}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[{**I(n),'conditions':whole},what]}]}]})
loot('amber_buds',[{'condition':'minecraft:any_of','terms':[SILK,CUT]}],{**I('amber'),'conditions':[{'condition':'minecraft:block_state_property','block':'deepwell:amber_buds','properties':{'picked':'false'}}],'functions':[cnt(1,2)]})
loot('ringing_copper_ore',[SILK],{**I('ringing_copper'),'functions':[cnt(1,2),LUCK,{'function':'minecraft:explosion_decay'}]})
for n,t in(('amber','amber_item'),('ringing_copper','ringing_copper_item')): png(n,T[t],'item');item(n,layer='deepwell:item/'+n)
for k in range(4):
    n=f'charge_post{k}';el=glow(n,n,[([0,0,0],[16,16,16],four)]);el[0]['faces'].update({f:{'texture':'#e'} for f in('up','down')})
    w(f'{A}/models/block/{n}.json',{'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{'t':B(n),'g':B(n+'_glow'),'e':B('ancient_plate'),'particle':B(n)},'elements':el if k else el[:1]})
state('charge_post',{'variants':{f'power={k}':{'model':B(f'charge_post{k}')} for k in range(4)}});item('charge_post','charge_post3')
F=D+'/robots/fuel/'
w(F+'amber.json',{'item':'deepwell:amber','energy':1000})
w(F+'ringing_copper.json',{'item':'deepwell:ringing_copper','energy':2800,'motor':'reactor','others':.25,'time':160,'sound':'minecraft:block.bell.use','volume':3,'pitch':.6})
w(R+'/data/neoforge/data_maps/item/furnace_fuels.json',{'values':{'deepwell:amber':{'burn_time':4000}}})
dark=np.zeros((16,16,5),np.float32);dark[...,3]=255;png('dark',dark);model('dark','cube_all',all='dark');one('dark');item('dark')
for t,n in TAG.items():
    k,p=t.split(':')
    if p=='wooden_stairs' or p in('stairss',): p={'stairss':'stairs'}.get(p,p)
    w(f'{M}/tags/{k}/{p}.json',{'values':sorted(set(n))})
RU={'windstone':'Ветрокамень','vault_stone':'Камень свода','windstone_chipped':'Сколотый ветрокамень','windstone_smooth':'Гладкий ветрокамень','windstone_bricks':'Кирпич из ветрокамня','felt':'Войлочник','bone_clay':'Костяная глина','mica_sand':'Слюдяной песок','sail_log':'Ствол парусного дерева','sail_planks':'Парусные доски','sail_cloth':'Полотнище','yard':'Рея','knot_log':'Ствол узловника','knot_planks':'Доски узловника','knot_leaves':'Крона узловника','plume':'Ковыль-пух','amber_buds':'Янтарные почки','anchor_vine':'Вьюн-якорь','wind_mica_ore':'Слюда ветра','cable_ore':'Трос в породе','ancient_plate':'Плита древних','ancient_column':'Колонна древних','ancient_grate':'Решётка древних','drum':'Барабан лебёдки'}
EN={'windstone':'Windstone','vault_stone':'Vault Stone','windstone_chipped':'Chipped Windstone','windstone_smooth':'Smooth Windstone','windstone_bricks':'Windstone Bricks','felt':'Feltgrass','bone_clay':'Bone Clay','mica_sand':'Mica Sand','sail_log':'Sailtree Log','sail_planks':'Sailtree Planks','sail_cloth':'Sailcloth','yard':'Yard Beam','knot_log':'Knotwood Log','knot_planks':'Knotwood Planks','knot_leaves':'Knotwood Leaves','plume':'Down Grass','amber_buds':'Amber Buds','anchor_vine':'Anchor Vine','wind_mica_ore':'Wind Mica Ore','cable_ore':'Buried Cable','ancient_plate':'Ancient Plate','ancient_column':'Ancient Column','ancient_grate':'Ancient Grate','drum':'Winch Drum'}
RU.update({'humstone':'Гулкий камень','toll_vault_stone':'Камень свода Звонницы','humstone_chipped':'Сколотый гулкий камень','humstone_smooth':'Гладкий гулкий камень','humstone_bricks':'Кирпич из гулкого камня','soot_moss':'Сажа-мох','coal_silt':'Угольный ил','porcelain_crumb':'Фарфоровая крошка','bell_log':'Ствол колокольного дерева','bell_planks':'Колокольные доски','bell_twig':'Подвес чаши','bell_cup':'Чаша кроны','bell_cup_rim':'Край чаши','cup_heart':'Сердце чаши','tube_log':'Ствол трубчатника','tube_planks':'Доски трубчатника','lantern_shroom':'Гриб-фонарь','string_grass':'Струнная трава','sporer':'Споровик','ringing_copper_ore':'Звонкая медь','grey_porcelain_ore':'Серый фарфор','ancient_tile':'Плитка древних','ancient_pipe':'Труба древних','bell_small':'Малый колокол','bell_medium':'Колокол древних','bell_large':'Большой колокол'})
EN.update({'humstone':'Humstone','toll_vault_stone':'Belfry Vault Stone','humstone_chipped':'Chipped Humstone','humstone_smooth':'Smooth Humstone','humstone_bricks':'Humstone Bricks','soot_moss':'Soot Moss','coal_silt':'Coal Silt','porcelain_crumb':'Porcelain Crumb','bell_log':'Belltree Log','bell_planks':'Belltree Planks','bell_twig':'Cup Stem','bell_cup':'Belltree Cup','bell_cup_rim':'Cup Rim','cup_heart':'Cup Heart','tube_log':'Tubewood Log','tube_planks':'Tubewood Planks','lantern_shroom':'Lantern Shroom','string_grass':'String Grass','sporer':'Sporer','ringing_copper_ore':'Ringing Copper Ore','grey_porcelain_ore':'Grey Porcelain','ancient_tile':'Ancient Tile','ancient_pipe':'Ancient Pipe','bell_small':'Small Bell','bell_medium':'Ancient Bell','bell_large':'Great Bell'})
for s,r,e in(('sail','Парусн','Sailtree'),('knot','Узловат','Knotwood'),('bell','Колокольн','Belltree'),('tube','Трубчат','Tubewood')):
    for k,a,b in(('stairs','ые ступени','Stairs'),('slab','ая плита','Slab'),('fence','ый забор','Fence'),('fence_gate','ая калитка','Fence Gate'),('door','ая дверь','Door'),('trapdoor','ый люк','Trapdoor')): RU[f'{s}_{k}']=r+a;EN[f'{s}_{k}']=e+' '+b
for s,r in(('windstone','ветрокамня'),('windstone_chipped','сколотого ветрокамня'),('windstone_smooth','гладкого ветрокамня'),('windstone_bricks','кирпича ветрокамня'),('humstone','гулкого камня'),('humstone_chipped','сколотого гулкого камня'),('humstone_smooth','гладкого гулкого камня'),('humstone_bricks','кирпича гулкого камня')):
    for k,a,b in(('stairs','Ступени из ','Stairs'),('slab','Плита из ','Slab'),('wall','Стена из ','Wall')): RU[f'{s}_{k}']=a+r;EN[f'{s}_{k}']=EN[s].replace('Bricks','Brick')+' '+b
X={'itemGroup.deepwell':('Бездна: Кромка','The Abyss: The Edge'),'itemGroup.deepwell.toll':('Бездна: Звонница','The Abyss: The Belfry'),'biome.deepwell.toll':('Звонница','The Belfry'),'message.deepwell.go':('Слой %s','Layer %s'),'message.deepwell.no_layer':('Этого слоя пока нет','This layer does not exist yet'),'subtitles.deepwell.breeze':('Ветер бездны','Abyss wind'),'biome.deepwell.edge':('Кромка','The Edge')}
for f,q,j in(('ru_ru',RU,0),('en_us',EN,1)):
    p=f'{A}/lang/{f}.json';o=json.load(open(p));o.update({'block.deepwell.'+k:t for k,t in q.items()});o.update({k:t[j] for k,t in X.items()});w(p,o)
for f,j in(('ru_ru',0),('en_us',1)):
    p=f'{A}/lang/{f}.json';o=json.load(open(p));o.update({k:t[j] for k,t in {'block.deepwell.charge_post':('Зарядный столб древних','Ancient Charging Pillar'),'item.deepwell.amber':('Янтарь','Amber'),'block.deepwell.dark':('Чернота','The Dark'),
     'message.deepwell.pit_ask':('Озеро станет входом в бездну. Вернуть назад можно только из копии мира. Копия есть? Тогда: /deepwell pit dig','The lake becomes the way down. Only a backup can undo it. Got one? Then: /deepwell pit dig'),
     'message.deepwell.pit_wrong':('Здесь нет того озера: этот вход сделан для острова Деницы.','That lake is not here: this entrance was made for one island.'),
     'message.deepwell.pit_start':('Земля под озером проваливается. Не подходите к берегу!','The ground under the lake is giving way. Stay off the shore!'),
     'message.deepwell.pit_goes':('Бездна открывается: %s%%','The abyss opens: %s%%'),
     'message.deepwell.pit_done':('Бездна открыта. Могил и сундуков поднято на берег: %s','The abyss is open. Graves and chests brought ashore: %s'),
     'message.deepwell.pit_open':('Бездна уже открыта.','The abyss is already open.'),'item.deepwell.ringing_copper':('Звонкая медь','Ringing Copper'),'block.deepwell.ringing_copper_ore':('Руда звонкой меди','Ringing Copper Ore'),
     'tip.deepwell.amber':('Топливо робота, в 2,5 раза лучше угля','Robot fuel, 2.5 times better than coal'),'tip.deepwell.ringing_copper':('Заряжает реактор наполовину. Звенит: на звук идёт Слепень. Другим моторам даёт четверть','Half a reactor. It rings, and the Listener comes. Other motors get a quarter'),
     'message.deepwell.post':('Сила столба: %s%%. Поставь робота рядом','Pillar power: %s%%. Park a robot next to it'),'message.deepwell.posts':('Поставлено зарядных столбов: %s','Charging pillars placed: %s')}.items()});w(p,o)
print(len(RU),'blocks')
# проверка: все текстуры и модели на месте
bad=set()
for d,_,fs in os.walk(A):
    for f in fs:
        if f.endswith('.json') and('/models/' in d+'/' or '/blockstates' in d):
            s=open(d+'/'+f).read()
            import re
            for r in re.findall(r'"deepwell:((?:block|item)/[\w]+)"',s):
                if not os.path.exists(f'{A}/textures/{r}.png') and not os.path.exists(f'{A}/models/{r}.json'): bad.add((f,r))
print('missing',sorted(bad)[:20])
