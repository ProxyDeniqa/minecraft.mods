import os,json,random;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
# Пульт ангара: блок-модель из брусков, экран с крутящимся роботом (4 кадра).
from PIL import Image
R=ROOT+'/mechforge/src/main/resources/';A=R+'assets/mechforge/';rg=random.Random(3)
def save(im,n): im.save(A+'textures/block/'+n+'.png')
def rgb(h): return tuple(int(h[i:i+2],16) for i in(0,2,4))+(255,)
b=Image.new('RGBA',(16,16))
for y in range(16):
    for x in range(16): b.putpixel((x,y),rgb('2b2740' if (x%8==7 or y%8==7) else '4a4468' if (x%8==0 or y%8==0) else rg.choice(('3a3556','3a3556','37324f'))))
save(b,'hangar_body')
v=Image.new('RGBA',(16,16))
for y in range(16):
    for x in range(16): v.putpixel((x,y),rgb('4a2390' if (x==15 or y%8==7) else '9a5cf0' if (y%8==0 or x==0) else rg.choice(('7b3fd6','7b3fd6','7339c9'))))
save(v,'hangar_plate')
h=Image.new('RGBA',(16,16))
for y in range(16):
    for x in range(16): h.putpixel((x,y),rgb('d6a026' if (x+y)//4%2==0 else '26242a'))
save(h,'hangar_hazard')
n=Image.new('RGBA',(16,16),rgb('ff4fd8'))
for y in range(16):
    for x in range(16):
        if rg.random()<.2: n.putpixel((x,y),rgb('ffb0f0'))
save(n,'hangar_neon')
k=Image.new('RGBA',(16,16),rgb('1a1828'))
for y in range(2,15,3):
    for x in range(1,15,2): k.putpixel((x,y),rgb(rg.choice(('5cf2ff','ff4fd8','6a6488','6a6488','8f88b0'))));k.putpixel((x,y+1),rgb('2e2a44'))
save(k,'hangar_keys')
F=[['..####..','..#++#..','..####..','.######.','########','#.####.#','#.####.#','#.####.#','..#..#..','..#..#..','.##..##.'],
['...###..','...##+..','...###..','..#####.','..#####.','..#####.','..#####.','..####..','...#.#..','...#.#..','..##.##.'],
['..####..','..####..','..####..','.######.','########','#.####.#','#.####.#','#.####.#','..#..#..','..#..#..','.##..##.'],
['..###...','..+##...','..###...','.#####..','.#####..','.#####..','.#####..','..####..','..#.#...','..#.#...','.##.##..']]
s=Image.new('RGBA',(16,64))
for f in range(4):
    for y in range(16):
        for x in range(16): s.putpixel((x,f*16+y),rgb('123a52' if y%2 else '0e2c40') if 0<x<15 and 0<y<15 else rgb('5cf2ff'))
    for y,row in enumerate(F[f]):
        for x,c in enumerate(row):
            if c!='.': s.putpixel((x+4,f*16+y+2),rgb('d4fcff' if c=='+' else '5cf2ff'))
    for x in range(3,13): s.putpixel((x,f*16+13),rgb('ff4fd8' if x-3<=(f+1)*2 else '28506a'))
save(s,'hangar_screen');open(A+'textures/block/hangar_screen.png.mcmeta','w').write('{"animation":{"frametime":8}}')
E=[]
def el(a,b,t,glow=False,rot=None,faces=None):
    x0,y0,z0=a;x1,y1,z1=b;w=lambda p,q:[round(min(p,q)%16.001,2),0,round(min(16,min(p,q)%16.001+abs(p-q)),2),0]
    f={}
    for d in faces or('north','south','west','east','up','down'):
        u,vv=((x1-x0),(y1-y0)) if d in('north','south') else ((z1-z0),(y1-y0)) if d in('west','east') else ((x1-x0),(z1-z0))
        f[d]={'uv':[0,0,16,16] if t=='screen' else [0,0,min(16,u),min(16,vv)],'texture':'#'+t}
    e={'from':list(a),'to':list(b),'faces':f}
    if rot: e['rotation']={'origin':rot[0],'axis':rot[1],'angle':rot[2]}
    if glow: e['neoforge_data']={'block_light':15,'sky_light':15};e['shade']=False
    E.append(e)
el((1,0,1),(15,2,15),'hazard');el((2,2,2),(14,3,14),'body');el((3,3,5),(13,9,13),'plate');el((2.5,4,6),(13.5,5,12),'neon',True)
el((5,3,4.5),(11,8,5),'body')
r=([8,9,8],'x',-22.5)
el((1,8.5,2),(15,10.5,13),'body',rot=r);el((2,10.5,2.8),(14,10.7,8),'keys',True,r,('up',));el((1,10.5,1.9),(15,11,2.6),'neon',True,r)
el((1.5,9,12),(3,17,14),'body');el((13,9,12),(14.5,17,14),'body');el((2.5,10,12.4),(13.5,17,13.6),'plate');el((3,10.5,12.2),(13,16.5,12.4),'screen',True,None,('north',))
el((2,17,11.8),(14,17.6,14.2),'neon',True)
T={k:'mechforge:block/hangar_'+k for k in('body','plate','hazard','neon','keys','screen')};T['particle']=T['body']
json.dump({'parent':'block/block','render_type':'minecraft:solid','textures':T,'elements':E},open(A+'models/block/hangar.json','w'),indent=1)
json.dump({'parent':'mechforge:block/hangar'},open(A+'models/item/hangar.json','w'))
json.dump({'variants':{'facing='+f:dict(model='mechforge:block/hangar',**({'y':y} if y else {})) for f,y in(('north',0),('east',90),('south',180),('west',270))}},open(A+'blockstates/hangar.json','w'),indent=1)
D=R+'data/'
json.dump({'type':'minecraft:crafting_shaped','category':'misc','pattern':['IGI','RBR','IPI'],'key':{k:{'item':'minecraft:'+i} for k,i in dict(I='iron_ingot',G='glass_pane',R='redstone',B='iron_block',P='piston').items()},'result':{'id':'mechforge:hangar','count':1}},open(D+'mechforge/recipe/hangar.json','w'),indent=2)
json.dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'mechforge:hangar'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},open(D+'mechforge/loot_table/blocks/hangar.json','w'),indent=2)
json.dump({'values':['mechforge:hangar']},open(D+'minecraft/tags/block/mineable/pickaxe.json','w'))
