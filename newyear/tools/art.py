"""Рисует все текстуры мода, геометрию нарядов/саней/Деда Мороза (вместе с Java-классом) и модели блоков."""
import json, os, random, math
from PIL import Image
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main")
A = ROOT + "/resources/assets/newyear/"
def c(h, a=255): return (int(h[0:2],16), int(h[2:4],16), int(h[4:6],16), a)
def mul(p, f): return tuple(max(0,min(255,int(v*f))) for v in p[:3]) + (p[3],)
def save(im, path):
    os.makedirs(os.path.dirname(A+path), exist_ok=True); im.save(A+path)
def js(path, o):
    os.makedirs(os.path.dirname(A+path), exist_ok=True); json.dump(o, open(A+path,"w"), indent=1)

RED, DRED, WHITE, FUR = c("d42a33"), c("a31725"), c("f7fbff"), c("e4ecf5")
BLUE, LBLUE, ICE, GOLD = c("2f6fd0"), c("8fc7f5"), c("bfeaff"), c("ffc93c")
GREEN, DGREEN, BROWN, DBROWN = c("2f9e44"), c("1c6b33"), c("9a6234"), c("6b4022")
STEEL, SKIN, PINK = c("aeb9c6"), c("f0b48c"), c("f2788c")

# ---------------------------------------------------------------- иконки
class Icon:
    def __init__(s, n=16): s.n=n; s.im=Image.new("RGBA",(n,n)); s.p=s.im.load()
    def px(s,x,y,col):
        if 0<=x<s.n and 0<=y<s.n: s.p[x,y]=col
        return s
    def rows(s, y, spans, col):
        """spans: список (x0,x1) по строкам начиная с y"""
        for i,sp in enumerate(spans):
            if sp:
                for x in range(sp[0],sp[1]+1): s.px(x,y+i,col)
        return s
    def line(s,x0,y0,x1,y1,col,w=1):
        k=max(abs(x1-x0),abs(y1-y0),1)
        for i in range(k+1):
            for d in range(w): s.px(round(x0+(x1-x0)*i/k)+d, round(y0+(y1-y0)*i/k), col)
        return s
    def disc(s,cx,cy,r,col):
        for x in range(s.n):
            for y in range(s.n):
                if (x-cx)**2+(y-cy)**2<=r*r: s.px(x,y,col)
        return s
    def finish(s, shade=True, rim=0.38):
        src=s.im.copy(); q=src.load(); n=s.n
        op=lambda x,y: 0<=x<n and 0<=y<n and q[x,y][3]>0
        for x in range(n):
            for y in range(n):
                if op(x,y):
                    if shade:
                        f=1.0
                        if not op(x-1,y) or not op(x,y-1): f=1.13
                        if not op(x+1,y) or not op(x,y+1): f=0.80
                        s.p[x,y]=mul(q[x,y],f)
                else:
                    near=[q[x+a,y+b] for a,b in((1,0),(-1,0),(0,1),(0,-1)) if op(x+a,y+b)]
                    if near: s.p[x,y]=mul(near[0],rim)
        return s.im
def icon(name, ic, handheld=False, shade=True, rim=0.38):
    save(ic.finish(shade, rim), f"textures/item/{name}.png")
    js(f"models/item/{name}.json", {"parent":"minecraft:item/"+("handheld" if handheld else "generated"),"textures":{"layer0":f"newyear:item/{name}"}})

def cone_hat(main, dark, tip, brim):
    i=Icon()
    i.rows(2,[(7,9),(6,11),(5,12),(5,13),(4,12),(4,12),(3,12),(3,12)],main)
    i.line(9,4,11,7,dark).line(6,7,5,9,dark)
    i.rows(10,[(2,13),(1,14),(2,13)],brim)
    i.disc(13,6,1.5,tip); return i
icon("santa_hat", cone_hat(RED,DRED,WHITE,WHITE))
icon("elf_hat", cone_hat(GREEN,DGREEN,GOLD,RED))
i=Icon(); i.rows(2,[(7,8),(5,10),(4,11),(3,12),(2,13),(2,13),(1,14),(1,14)],BLUE).rows(10,[(1,14),(2,13)],WHITE)
for x,y in((7,4),(8,4),(7,8),(8,8),(5,6),(10,6),(6,5),(9,5),(6,7),(9,7),(7,6),(8,6)): i.px(x,y,ICE)
for x,y in((3,7),(12,7),(4,8),(11,8)): i.px(x,y,GOLD)
icon("snow_maiden_hat", i)
i=Icon()
for m in (0,1):
    X=lambda x:15-x if m else x
    i.line(X(6),11,X(4),7,BROWN,1).line(X(4),7,X(3),2,BROWN).line(X(4),7,X(1),5,BROWN).line(X(1),5,X(1),3,BROWN).line(X(4),4,X(6),2,BROWN).line(X(5),9,X(5),7,BROWN)
i.rows(11,[(3,12),(3,12)],RED); i.px(7,11,GOLD).px(8,11,GOLD); icon("deer_antlers", i)
def scarf(a,b):
    i=Icon(); i.rows(3,[(4,11),(3,12),(3,12),(4,11)],a)
    i.rows(7,[(8,11)]*6,a)
    for x in (5,6,9,10): i.rows(3,[(x,x)]*4,b)
    for y in (8,11): i.rows(y,[(8,11)],b)
    for x in (8,10): i.px(x,13,b)
    return i
icon("red_scarf",scarf(RED,WHITE)); icon("blue_scarf",scarf(BLUE,ICE))
i=Icon(); r=random.Random(4)
for k in range(44):
    t=k/43*math.pi*1.5; x,y=8+5.2*math.cos(t+2.4),8+5.2*math.sin(t+2.4)
    for a in(0,1):
        for b in (0,1): i.px(int(x)+a,int(y)+b,r.choice([GOLD,c("ffe48a"),c("e39a18"),c("fff6cf")]))
icon("tinsel",i,shade=False)
i=Icon(); i.rows(5,[(6,9),(4,11),(3,12),(2,13),(2,13),(2,13),(2,13),(3,12),(4,11)],RED).rows(2,[(5,10),(6,9)],RED).rows(4,[(6,9)],GOLD)
for x,y in((7,7),(8,7),(6,8),(7,8),(8,8),(9,8),(7,9),(8,9),(6,10),(9,10)): i.px(x,y,GOLD)
icon("gift_sack",i)
i=Icon(); i.rows(2,[(6,9),(5,10),(5,10),(5,10),(5,10),(5,10),(3,10),(2,10),(3,10),(5,10)],RED).rows(5,[(3,3),(2,3),(2,4)],RED).rows(12,[(4,11),(4,11)],WHITE)
for x,y in((7,5),(8,5),(6,6),(9,6),(7,7),(8,7)): i.px(x,y,WHITE)
icon("mittens",i)
i=Icon(); i.rows(2,[(4,8),(4,8),(4,8),(4,8),(4,9),(4,11),(4,12),(4,12)],WHITE).rows(2,[(4,8)],RED).rows(12,[(2,14)],STEEL)
for x in(5,11): i.rows(10,[(x,x)]*2,STEEL)
for y in(4,6): i.px(7,y,RED).px(8,y,RED)
icon("skates",i)
i=Icon()
for k in range(9):
    col=RED if (k//2)%2 else WHITE
    i.px(5+k,10-k,col).px(6+k,10-k,col).px(6+k,9-k,col)
i.line(3,8,7,12,GREEN).line(4,8,7,11,GREEN).line(2,13,4,11,BROWN).line(1,14,2,13,GOLD); icon("candy_sword",i,True)
i=Icon(); i.line(2,14,9,7,LBLUE).line(3,14,9,8,BLUE)
for a,b in((0,-3),(0,3),(3,0),(-3,0),(2,2),(-2,-2),(2,-2),(-2,2)): i.line(11,5,11+a,5+b,ICE)
i.px(11,5,WHITE).px(10,5,WHITE).px(11,4,WHITE); icon("blizzard_staff",i,True,rim=0.72)
i=Icon(); i.disc(7.5,7.5,4.6,ICE).disc(6.3,6.3,1.8,WHITE); i.line(8,9,11,9,LBLUE).line(9,6,9,11,LBLUE); icon("ice_ball",i)
i=Icon(); i.line(1,13,13,13,STEEL).line(13,13,15,10,STEEL).line(15,10,14,8,STEEL)
for x in(4,10): i.rows(10,[(x,x)]*3,DBROWN)
i.rows(8,[(1,12),(1,12)],BROWN).rows(6,[(3,11),(3,11)],RED).line(1,3,1,8,BROWN); icon("sled",i)
i=Icon(); i.disc(7.5,4,2.6,c("b9722f")); i.rows(7,[(2,13),(2,13),(5,10),(5,10),(4,11),(4,6),(3,6)],c("b9722f")).rows(12,[(9,11),(9,12)],c("b9722f"))
for x,y in((6,4),(9,4),(7,5),(8,5),(3,7),(12,7),(4,13),(11,13)): i.px(x,y,WHITE)
i.px(7,8,RED).px(7,10,GREEN); icon("gingerbread",i)
i=Icon(); pts=[(5,14),(5,13),(6,12),(6,11),(7,10),(7,9),(8,8),(8,7),(9,6),(9,5),(9,4),(8,3),(7,2),(6,2),(5,3),(4,4)]
for k,(x,y) in enumerate(pts):
    for d in(0,1): i.px(x+d,y,RED if (k//2)%2 else WHITE)
icon("candy_cane",i)
i=Icon(); i.rows(5,[(3,10)]*8,RED).rows(5,[(3,10)],c("5a2f17")).rows(12,[(4,9)],RED); i.line(11,6,12,7,RED).line(12,7,12,9,RED).line(12,9,11,10,RED)
i.px(5,5,WHITE).px(6,5,WHITE).px(8,5,PINK)
for x,y in((5,8),(8,8),(6,9),(7,9),(6,7),(7,7),(5,10),(8,10)): i.px(x,y,WHITE)
i.px(5,2,FUR).px(6,1,FUR).px(8,2,FUR).px(8,3,FUR); icon("cocoa",i,shade=True)
i=Icon(); i.disc(7.5,8.5,4.8,c("ff9320")).disc(6,7,1.3,c("ffc06a")); i.rows(3,[(7,8)],DBROWN).line(9,2,12,3,GREEN).line(9,3,11,4,GREEN); icon("mandarin",i)
i=Icon(); i.rows(8,[(1,14),(2,13),(2,13),(3,12),(5,10)],c("e9eef5")).rows(9,[(3,12)],BLUE); r=random.Random(3)
for y,(a,b) in zip((4,5,6,7),((6,9),(4,11),(3,12),(2,13))):
    for x in range(a,b+1): i.px(x,y,r.choice([c("f5efd2"),c("f0e6bd"),c("8ec24a"),c("f39a3a"),c("e98f9a"),c("fff9e4")]))
icon("olivier",i,shade=False)
i=Icon(); i.rows(4,[(2,13)]*8,c("4fae63")).rows(3,[(1,3)]*10,c("3a8d4d"))
for x,y in((5,5),(8,6),(11,5),(6,8),(9,9),(12,8),(5,10),(8,11)): i.px(x,y,WHITE).px(x+1,y,GOLD)
icon("gift_wrap",i)
i=Icon(); i.rows(6,[(2,13)]*8,c("7a4fc0")).rows(5,[(1,14),(1,14)],c("9468d8")).rows(5,[(7,8)]*9,GOLD).rows(9,[(2,13)],GOLD); i.disc(5.5,3.4,1.3,GOLD).disc(9.5,3.4,1.3,GOLD); icon("wrapped_gift",i)
i=Icon(); i.line(3,14,9,6,STEEL); r=random.Random(5)
for k in range(26):
    a=r.random()*6.28; d=r.random()*4.6; i.px(round(10.5+math.cos(a)*d),round(5+math.sin(a)*d),r.choice([GOLD,WHITE,c("ffe48a"),c("ff9a3c")]))
i.disc(10.5,5,1,WHITE); save(i.im,"textures/item/sparkler.png"); js("models/item/sparkler.json",{"parent":"minecraft:item/handheld","textures":{"layer0":"newyear:item/sparkler"}})
js("models/item/ded_moroz_spawn_egg.json",{"parent":"minecraft:item/template_spawn_egg"})
for m in range(1): pass

# ---------------------------------------------------------------- блоки
def tex(name, w, h, fn, seed=1):
    r=random.Random(seed); im=Image.new("RGBA",(w,h)); p=im.load()
    for y in range(h):
        for x in range(w): p[x,y]=fn(x,y,r)
    save(im,f"textures/block/{name}.png"); return im
def needles(x,y,r):
    v=0.72+0.38*(((x*7+y*13)%11)/11)*r.random()+0.12*((x+y)%3==0)
    return mul(c("2c8a45"),v)
def needle_edge(x,y,r):
    p=needles(x,y,r); d=(x*5+3)%4
    if y<1+ (x*3)%3: return mul(WHITE,0.92+0.08*r.random())
    if y>15-d: return mul(p,0.62)
    return p
tex("tree_side",32,16,needle_edge,2)
tex("tree_top",32,32,lambda x,y,r: mul(WHITE,0.9+0.1*r.random()) if r.random()<0.5 else needles(x,y,r),3)
tex("tree_bottom",32,32,lambda x,y,r: mul(needles(x,y,r),0.6),3)
tex("tree_trunk",16,16,lambda x,y,r: mul(c("6d4526"),0.75+0.35*((x*5)%7/7)+0.08*r.random()))
def pot(x,y,r):
    if y<3: return mul(GOLD,0.9+0.1*r.random())
    return mul(RED if (x//4+y//4)%2 else DRED,0.92+0.08*r.random())
tex("tree_pot",16,16,pot)
for n,col in (("red",RED),("blue",BLUE),("gold",GOLD),("violet",c("a34fd8"))):
    tex("ball_"+n,16,16,lambda x,y,r,col=col: mul(col,1.45 if (3<x<8 and 3<y<8) else 1.05-0.02*y))
tex("star",16,16,lambda x,y,r: mul(c("ffe26b"),0.95+0.15*r.random() - (0.2 if x in(0,15) or y in(0,15) else 0)))
GIFTS={"red":(RED,GOLD),"green":(GREEN,WHITE),"blue":(BLUE,c("e8f4ff"))}
for n,(a,b) in GIFTS.items():
    def side(x,y,r,a=a,b=b):
        if x in(7,8): return mul(b,1.0-0.012*y)
        if x in(6,9): return mul(a,0.72)
        if (x+y)%5==0 and (x-y)%5==0: return mul(b,0.9)
        return mul(a,1.05-0.015*y+0.05*r.random())
    tex(f"gift_{n}_side",16,16,side)
    tex(f"gift_{n}_top",16,16,lambda x,y,r,a=a,b=b: mul(b,1.0) if x in(7,8) or y in(7,8) else mul(a,0.72) if x in(6,9) or y in(6,9) else mul(a,1.08+0.05*r.random()))
    tex(f"gift_{n}_bow",16,16,lambda x,y,r,b=b: mul(b,1.0-(0.18 if (x+y)%5==0 else 0)))
def salute(x,y,r):
    if y<2 or y>13: return mul(GOLD,0.95+0.08*r.random())
    cx,cy=8,8; d=math.hypot(x-7.5,y-7.5); a=math.atan2(y-7.5,x-7.5)
    if d<5 and (d<1.3 or abs(math.sin(a*4))<0.35): return [GOLD,WHITE,LBLUE][int(d)%3]
    return mul(c("7a1636"),0.9+0.14*r.random())
tex("salute_side",16,16,salute)
def stop(x,y,r):
    gx,gy=x%5,y%5
    if gx==0 or gy==0: return mul(GOLD,0.85)
    return c("1d1820") if 1<gx<4 and 1<gy<4 else c("4a3b46")
tex("salute_top",16,16,stop)
tex("candy_block_side",16,16,lambda x,y,r: mul(RED if ((x+y)//4)%2 else WHITE,(1.0 if 0<x<15 else 0.86)-0.02*r.random()))
tex("candy_block_top",16,16,lambda x,y,r: mul(RED if int((math.atan2(y-7.5,x-7.5)+math.pi+math.hypot(x-7.5,y-7.5)*0.25)/(math.pi/3))%2 else WHITE,0.97))
# венок
i=Icon(); r=random.Random(9)
for x in range(16):
    for y in range(16):
        d=math.hypot(x-7.5,y-7.5)
        if 3.6<d<7.3+0.6*r.random(): i.px(x,y,needles(x,y,r))
for a in range(8):
    x,y=7.5+5.5*math.cos(a*.785),7.5+5.5*math.sin(a*.785); i.px(int(x),int(y),RED if a%2 else GOLD)
for x,y in((5,12),(6,13),(6,12),(9,13),(9,12),(10,12),(7,13),(8,13),(6,14),(9,14),(5,11),(10,11)): i.px(x,y,RED)
for x in range(4,12):
    for y in range(1,3):
        if i.p[x,y][3] and r.random()<.7: i.px(x,y,WHITE)
save(i.im,"textures/block/wreath.png")
# гирлянда: 4 кадра, лампочки бегут по цветам
cols=[c("ff4040"),c("ffd23c"),c("45d86a"),c("4aa3ff")]
im=Image.new("RGBA",(16,64)); p=im.load()
for f in range(4):
    for row,(y0,amp) in enumerate(((3,2.2),(11,2.2))):
        for x in range(16):
            y=y0+round(amp*math.sin(x/15*math.pi)); p[x,y+f*16]=c("1f5a34"); 
            if x%2: p[x,y-1+f*16]=c("2c8a45")
        for k,x in enumerate((1,5,9,13)):
            y=y0+round(amp*math.sin(x/15*math.pi))+1; col=cols[(k+f+row)%4]
            for a in(0,1):
                for b in(0,1): p[x+a,y+b+f*16]=mul(col,1.25 if a+b==0 else 1.0)
save(im,"textures/block/garland.png")
json.dump({"animation":{"frametime":12,"interpolate":False}},open(A+"textures/block/garland.png.mcmeta","w"))
save(im.crop((0,0,16,16)),"textures/item/garland.png")

T=lambda n:"newyear:block/"+n
def box(x0,y0,z0,x1,y1,z1,side,top=None,bot=None,uv=None,skip=()):
    f={}
    for d in("north","south","east","west","up","down"):
        if d in skip: continue
        t=side if d not in("up","down") else (top or side) if d=="up" else (bot or top or side)
        f[d]={"uv":uv or [0,0,16,16],"texture":t}
    return {"from":[x0,y0,z0],"to":[x1,y1,z1],"faces":f}
def tier(y0,y1,w): return box(8-w/2,y0,8-w/2,8+w/2,y1,8+w/2,"#side","#top","#bottom")
def balls(y,w,k):
    o=[]; h=w/2; n=["#r","#b","#g","#v"]
    for j,(dx,dz) in enumerate(((1,.35),(-1,-.3),(.3,1),(-.35,-1),(1,-.6),(-1,.65),(-.6,1),(.65,-1))):
        x=8+dx*(h if abs(dx)==1 else h); z=8+dz*(h if abs(dz)==1 else h)
        o.append(box(round(x-1.2,2),y,round(z-1.2,2),round(x+1.2,2),y+2.4,round(z+1.2,2),n[(j+k)%4]))
    return o
tx={"side":T("tree_side"),"top":T("tree_top"),"bottom":T("tree_bottom"),"trunk":T("tree_trunk"),"pot":T("tree_pot"),"r":T("ball_red"),"b":T("ball_blue"),"g":T("ball_gold"),"v":T("ball_violet"),"star":T("star"),"particle":T("tree_side")}
low=[box(4,0,4,12,5,12,"#pot"),box(6,5,6,10,6,10,"#trunk"),tier(5,9,30),tier(9,12,24),tier(12,16,18)]+balls(5.5,30,0)+balls(12.6,18,2)
up=[tier(0,4,24),tier(4,7,18),tier(7,10,13),tier(10,14,17),tier(14,17,12),tier(17,20,8),tier(20,23,10),tier(23,26,5),
    box(7,26,7,9,32,9,"#star"),box(5,28,7,11,30,9,"#star"),box(7,28,5,9,30,11,"#star")]+balls(.6,24,1)+balls(10.4,17,3)+balls(20.3,10,0)
js("models/block/christmas_tree_lower.json",{"parent":"minecraft:block/block","textures":tx,"elements":low})
js("models/block/christmas_tree_upper.json",{"parent":"minecraft:block/block","textures":tx,"elements":up})
js("blockstates/christmas_tree.json",{"variants":{"half=lower":{"model":T("christmas_tree_lower")},"half=upper":{"model":T("christmas_tree_upper")}}})
i=Icon(); i.rows(2,[(7,8),(6,9),(5,10),(6,9),(5,10),(4,11),(5,10),(4,11),(3,12),(2,13)],c("2c8a45")).rows(12,[(6,9),(6,9)],RED)
for x,y,q in((7,4,RED),(9,6,GOLD),(6,7,LBLUE),(8,9,RED),(4,11,GOLD),(10,11,LBLUE),(7,11,c("a34fd8"))): i.px(x,y,q)
i.px(7,1,GOLD).px(8,1,GOLD); icon("christmas_tree",i)
for n in GIFTS:
    e=[box(3,0,3,13,8,13,"#side","#top"),box(2.5,8,2.5,13.5,10.5,13.5,"#side","#top"),box(4.5,10.5,7,7.5,13,9,"#bow"),box(8.5,10.5,7,11.5,13,9,"#bow"),box(7,10.5,7,9,12,9,"#bow")]
    js(f"models/block/gift_{n}.json",{"parent":"minecraft:block/block","textures":{"side":T(f"gift_{n}_side"),"top":T(f"gift_{n}_top"),"bow":T(f"gift_{n}_bow"),"particle":T(f"gift_{n}_side")},"elements":e})
    js(f"blockstates/gift_{n}.json",{"variants":{"":{"model":T("gift_"+n)}}})
    js(f"models/item/gift_{n}.json",{"parent":T("gift_"+n)})
js("models/block/salute.json",{"parent":"minecraft:block/block","textures":{"side":T("salute_side"),"top":T("salute_top"),"particle":T("salute_side")},"elements":[box(2,0,2,14,11,14,"#side","#top")]})
js("blockstates/salute.json",{"variants":{"":{"model":T("salute")}}}); js("models/item/salute.json",{"parent":T("salute")})
js("models/block/candy_block.json",{"parent":"minecraft:block/cube_column","textures":{"end":T("candy_block_top"),"side":T("candy_block_side")}})
js("blockstates/candy_block.json",{"variants":{"axis=y":{"model":T("candy_block")},"axis=x":{"model":T("candy_block"),"x":90,"y":90},"axis=z":{"model":T("candy_block"),"x":90}}})
js("models/item/candy_block.json",{"parent":T("candy_block")})
def plane(z): return {"from":[0,0,z],"to":[16,16,z],"faces":{"north":{"uv":[16,0,0,16],"texture":"#t"},"south":{"uv":[0,0,16,16],"texture":"#t"}}}
js("models/block/wreath.json",{"ambientocclusion":False,"render_type":"minecraft:cutout","textures":{"t":T("wreath"),"particle":T("wreath")},"elements":[plane(z) for z in(15.8,15.2,14.6,14)]})
js("blockstates/wreath.json",{"variants":{f"facing={d}":{"model":T("wreath"),"y":y} for d,y in(("north",0),("east",90),("south",180),("west",270))}})
js("models/item/wreath.json",{"parent":"minecraft:item/generated","textures":{"layer0":T("wreath")}})
js("models/block/garland.json",{"ambientocclusion":False,"render_type":"minecraft:cutout","textures":{"t":T("garland"),"particle":T("garland")},"elements":[dict(plane(0.4),shade=False)]})
rot={"north":{},"east":{"y":90},"south":{"y":180},"west":{"y":270},"up":{"x":270},"down":{"x":90}}
js("blockstates/garland.json",{"multipart":[{"when":{d:"true"},"apply":dict({"model":T("garland")},**r)} for d,r in rot.items()]})
js("models/item/garland.json",{"parent":"minecraft:item/generated","textures":{"layer0":"newyear:item/garland"}})

# ---------------------------------------------------------------- наряды, Дед Мороз, сани
def flat(col,n=.07): return lambda f,x,y,w,h,r: mul(col,(1.08 if f=="top" else .8 if f=="bottom" else 1.0)-.18*(y/max(h,1))*(f not in("top","bottom"))+n*(r.random()-.5))
def fur(f,x,y,w,h,r): return mul(WHITE,.86+.14*r.random())
def stripes(a,b,k=2,ax="x"): return lambda f,x,y,w,h,r: mul(a if ((x if ax=="x" else y)//k)%2 else b,1.0-.05*r.random())
def velvet(col,edge=None):
    b=flat(col,.12)
    return lambda f,x,y,w,h,r: mul(edge,.95+.05*r.random()) if edge and y>=h-1 and f not in("top","bottom") else b(f,x,y,w,h,r)
def tins(f,x,y,w,h,r): return r.choice([GOLD,c("ffe48a"),c("d98a14"),c("fff6cf")])
def art(base,face,rows,pal):
    b=flat(base)
    def fn(f,x,y,w,h,r):
        if f==face and y<len(rows) and x<len(rows[y]) and rows[y][x] in pal: return pal[rows[y][x]]
        return b(f,x,y,w,h,r)
    return fn
kok=art(BLUE,"front",["gggggg","gbwwbg","gwiiwg"],{"g":GOLD,"w":WHITE,"i":ICE,"b":LBLUE})
kok2=art(BLUE,"front",["ggbwiiwbgg","gwbbwwbbwg","gggggggggg"],{"g":GOLD,"w":WHITE,"i":ICE,"b":LBLUE})
mit=art(RED,"front",["w..w",".ww.",".ww.","w..w"],{"w":WHITE})
star=art(RED,"back",["........","...gg...","..gggg..","gggggggg",".gggggg.","..gggg..",".gg..gg.","........"],{"g":GOLD})
face=art(SKIN,"front",["ssssssss","ssssssss","ssssssss","wwwsswww","sebssbes","sssnnsss","wwwwwwww","wwwwwwww"],{"w":WHITE,"e":WHITE,"b":c("2b5fa8"),"n":PINK})
def coat(f,x,y,w,h,r):
    if f=="front" and w>4 and x in(w//2-1,w//2): return fur(f,x,y,w,h,r)
    if f in("front","back") and h>9 and y%5==2 and x%4==1: return GOLD
    return velvet(RED)(f,x,y,w,h,r)
B=lambda x,y,z,w,h,d,p,inf=0.0,rot=None,piv=None:(x,y,z,w,h,d,p,inf,rot,piv)
def hat(m,tip,brim): return [B(-5,-9,-5,10,3,10,brim),B(-4,-12,-4,8,3,8,velvet(m),.3),B(-3,-3,-3,6,3,6,velvet(m),.2,(0,0,.22),(0.5,-11.5,0)),
    B(-2,-3,-2,4,3,4,velvet(m),.1,(0,0,.62),(1.5,-14,0)),B(-1,-4,-1,2,4,2,velvet(m),.1,(0,0,1.7),(3.4,-15.3,0)),B(-1.5,-1.5,-1.5,3,3,3,tip,0,None,(7.6,-14.4,0))]
def ant(s): return [B(-.5,-9,-.5,1,9,1,flat(BROWN),.15,(0,0,.45*s),(3*s,-8,0)),B(-.5,-5,-.5,1,5,1,flat(BROWN),0,(0,0,1.15*s),(5*s,-12,0)),B(-.5,-4,-.5,1,4,1,flat(BROWN),0,(0,0,-.35*s),(6*s,-14,0)),B(-.5,-3,-.5,1,3,1,flat(BROWN),0,(-.7,0,.4*s),(4.3*s,-10.5,0))]
def scf(a,b): return [B(-5,-1.5,-3,10,3,6,stripes(a,b)),B(1,1,-3.6,3,9,1,stripes(a,b,2,"y"),0,(0,0,-.08)),B(-1.8,1,-3.3,3,6,1,stripes(a,b,2,"y"),0,(0,0,.1))]
Z=(0,0,0)
OUTFIT={
 "santa_hat":(Z,hat(RED,fur,fur)),
 "elf_hat":(Z,hat(GREEN,flat(GOLD),stripes(RED,GREEN))+[B(3.8,-6,-1,3,2,1,flat(SKIN),0,(0,-.4,-.35)),B(-6.8,-6,-1,3,2,1,flat(SKIN),0,(0,.4,.35))]),
 "snow_maiden_hat":(Z,[B(-5,-11,-5.2,10,3,1,kok2,0),B(-3,-14,-5.2,6,3,1,kok,0),B(-5,-8.4,-5,10,2,10,fur),B(-4,-10,-4,8,2,8,velvet(BLUE),.3),B(3,-6,-5.4,1,4,1,flat(ICE)),B(-4,-6,-5.4,1,4,1,flat(ICE))]),
 "deer_antlers":(Z,[B(-4,-8,-1,8,2,2,flat(RED),.5),B(-1,-4,-6,2,2,2,flat(c("ff3030")),.1)]+ant(1)+ant(-1)),
 "red_scarf":(Z,scf(RED,WHITE)),"blue_scarf":(Z,scf(BLUE,ICE)),
 "tinsel":(Z,[B(-5,-1,-3,10,2,6,tins),B(1.5,1,-3.4,2,9,1,tins),B(-3.5,1,-3.4,2,9,1,tins)]),
 "gift_sack":(Z,[B(-4,2,2.3,8,8,5,star,.2),B(-3,10,3,6,1,4,velvet(DRED),.1),B(-2,0,3.5,4,2,3,velvet(RED)),B(-2,1,3.5,4,1,3,flat(GOLD),.25),B(-3.5,-.2,-2.3,1,9,1,flat(GOLD),0,(0,0,-.1)),B(2.5,-.2,-2.3,1,9,1,flat(GOLD),0,(0,0,.1))]),
 "mitten_right":(Z,[B(-3,6,-2,4,4,4,mit,.45),B(-3,4.6,-2,4,2,4,fur,.6)]),
 "mitten_left":(Z,[B(-1,6,-2,4,4,4,mit,.45),B(-1,4.6,-2,4,2,4,fur,.6)]),
 "skate_right":(Z,[B(-2,7,-2,4,5,4,flat(WHITE),.35),B(-2,6,-2,4,1,4,velvet(RED),.5),B(-.5,11,-4,1,1,8,flat(STEEL),.1)]),
 "skate_left":(Z,[B(-2,7,-2,4,5,4,flat(WHITE),.35),B(-2,6,-2,4,1,4,velvet(RED),.5),B(-.5,11,-4,1,1,8,flat(STEEL),.1)]),
}
MOROZ={
 "head":(Z,[B(-4,-8,-4,8,8,8,face),B(-4,-2,-5,8,5,2,fur,.05),B(-3,3,-5,6,4,2,fur),B(-2,7,-4.7,4,2,1,fur),B(-3,-3,-5.6,6,1,1,fur,.1),B(-1,-4,-5.4,2,2,2,flat(PINK)),
   B(-5,-9,-5,10,3,10,fur,.1),B(-4,-12,-4,8,3,8,velvet(RED),.4),B(-3,-14,-3,6,2,6,velvet(RED),.3),B(-1,-10.8,-5.2,2,2,1,flat(GOLD))]),
 "hat":(Z,[]),
 "body":(Z,[B(-4,0,-2,8,12,4,coat,.6),B(-5,-1,-3,10,2,6,fur,.2),B(-4,9,-2,8,2,4,flat(BLUE),.9),B(-1,9,-3.3,2,2,1,flat(GOLD)),B(-5,11.5,-3,10,9,6,coat,.1),B(-5,20,-3,10,2,6,fur,.4)]),
 "right_arm":((-5,2,0),[B(-3,-2,-2,4,9,4,velvet(RED),.4),B(-3,6,-2,4,2,4,fur,.7),B(-3,8,-2,4,3,4,flat(BLUE),.2)]),
 "left_arm":((5,2,0),[B(-1,-2,-2,4,9,4,velvet(RED),.4),B(-1,6,-2,4,2,4,fur,.7),B(-1,8,-2,4,3,4,flat(BLUE),.2)]),
 "right_leg":((-1.9,12,0),[B(-2,0,-2,4,12,4,flat(c("d8dde6")),.1)]),
 "left_leg":((1.9,12,0),[B(-2,0,-2,4,12,4,flat(c("d8dde6")),.1)]),
}
wood=lambda f,x,y,w,h,r: mul(BROWN,(.8 if (x if f in("top","bottom") else y)%3==2 else 1.0)+.1*r.random())
SLED={"sled":(Z,[b for s in(-1,1) for b in(B(6*s-.5,23,-10,1,1,22,flat(STEEL)),B(-.5,-3,-.5,1,3,1,flat(STEEL),0,(.6,0,0),(6*s,23.6,-9.6)),B(-.5,-3,-.5,1,3,1,flat(STEEL),0,(-.5,0,0),(6*s,21.4,-11.2)),
    B(6*s-.5,19,-6,1,4,1,wood),B(6*s-.5,19,7,1,4,1,wood))]+
  [B(-7,18,-10,14,1,21,wood),B(-6,17,-6,12,1,15,velvet(RED,GOLD)),B(-7,10,10,14,8,1,wood),B(-6,11,9.4,12,6,1,velvet(RED,GOLD)),B(-7,14,-2,1,4,12,wood),B(6,14,-2,1,4,12,wood),
   B(-5,17,-11.4,10,1,1,flat(GOLD)),B(-7.6,15,2,1,2,2,flat(GOLD)),B(6.6,15,2,1,2,2,flat(GOLD))])}
def build(name,groups,W,H):
    im=Image.new("RGBA",(W,H)); p=im.load(); r=random.Random(name)
    allb=[(g,i,b) for g,(pv,bs) in groups.items() for i,b in enumerate(bs)]
    allb.sort(key=lambda t:-(t[2][4]+t[2][5])); X=Y=RH=0; uv={}
    for g,i,b in allb:
        w,h,d=b[3:6]; tw,th=2*(w+d),h+d
        if X+tw>W: X,Y,RH=0,Y+RH,0
        assert Y+th<=H,(name,"не влезло"); uv[g,i]=(X,Y); RH=max(RH,th)
        for f,(ox,oy,fw,fh) in {"top":(d,0,w,d),"bottom":(d+w,0,w,d),"right":(0,d,d,h),"front":(d,d,w,h),"left":(d+w,d,d,h),"back":(2*d+w,d,w,h)}.items():
            for y in range(fh):
                for x in range(fw): p[X+ox+x,Y+oy+y]=b[6](f,x,y,fw,fh,r)
        X+=tw
    save(im,f"textures/entity/{name}.png")
    o=[f"    public static LayerDefinition {name}() {{","        MeshDefinition mesh = new MeshDefinition();","        PartDefinition root = mesh.getRoot(), g;"]
    F=lambda v:f"{float(v):.3f}F"
    for g,(pv,bs) in groups.items():
        o.append(f'        g = root.addOrReplaceChild("{g}", CubeListBuilder.create(), PartPose.offset({F(pv[0])}, {F(pv[1])}, {F(pv[2])}));')
        for i,(x,y,z,w,h,d,_,inf,rot,piv) in enumerate(bs):
            u,v=uv[g,i]; pose="PartPose.ZERO"
            if rot or piv:
                q=piv or Z; t=rot or Z
                pose="PartPose.offsetAndRotation("+", ".join(F(k) for k in (*q,*t))+")"
            o.append(f'        g.addOrReplaceChild("b{i}", CubeListBuilder.create().texOffs({u}, {v}).addBox({F(x)}, {F(y)}, {F(z)}, {w}, {h}, {d}, new CubeDeformation({F(inf)})), {pose});')
    o+=[f"        return LayerDefinition.create(mesh, {W}, {H});","    }",""]
    return "\n".join(o)
code="\n".join([build("outfit",OUTFIT,256,128),build("moroz",MOROZ,128,128),build("sled",SLED,128,128)])
imp="".join(f"import net.minecraft.client.model.geom.{k};\n" for k in("PartPose","builders.CubeDeformation","builders.CubeListBuilder","builders.LayerDefinition","builders.MeshDefinition","builders.PartDefinition"))
open(ROOT+"/java/com/newyear/client/Geometry.java","w",encoding="utf-8").write("package com.newyear.client;\n\n"+imp+"\n/** Создан tools/art.py, руками не править. */\npublic final class Geometry {\n    private Geometry() {}\n\n"+code+"}\n")

# ---------------------------------------------------------------- экран наряда 176x166
im=Image.new("RGBA",(256,256)); p=im.load(); r=random.Random(7)
def rect(x0,y0,x1,y1,col):
    for x in range(x0,x1):
        for y in range(y0,y1): p[x,y]=col
for y in range(166):
    for x in range(176):
        e=min(x,y,175-x,165-y)
        if e==0: q=c("3b0d16")
        elif e<4: q=RED if ((x+y)//5)%2 else WHITE
        elif e==4: q=c("3b0d16")
        else: q=mul(c("cfe0f0"),1.0-.0007*y) if y>76 else mul(c("1d3a66"),.8+.006*y)
        p[x,y]=q
r2=random.Random(1)
for k in range(46): p[r2.randrange(6,170),r2.randrange(6,70)]=(255,255,255,170)
for x in range(5,171):
    h=int(2+1.6*math.sin(x*.21)+1.2*math.sin(x*.09)); rect(x,74-h,x+1,77,WHITE)
def slot(x,y):
    rect(x-1,y-1,x+17,y+17,c("ffffff")); rect(x-1,y-1,x+16,y+16,c("5a7391")); rect(x,y,x+16,y+16,c("9db4cc"))
SL=[(44,17),(44,39),(116,17),(116,39),(80,57)]
rect(66,8,110,54,c("0f1f3a")); rect(67,9,109,53,c("16294a"))
SL[4]=(138,28)
for s in SL: slot(*s)
for rr in range(3):
    for k in range(9): slot(8+k*18,84+rr*18)
for k in range(9): slot(8+k*18,142)
save(im,"textures/gui/outfit.png")
i=Icon(); i.rows(2,[(7,9),(6,11),(5,12),(5,13),(4,12),(4,12),(3,12),(3,12)],RED).rows(10,[(2,13),(1,14),(2,13)],WHITE).disc(13,6,1.5,WHITE); save(i.finish(),"textures/gui/button.png")
print("ok")
