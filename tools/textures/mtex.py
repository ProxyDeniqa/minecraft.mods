import os;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
# Текстура деталей робота, 256 на 256: два пикселя на единицу модели, то есть 16 на блок, как в ванили. Серое красится в игре: броня, вставки, неон.
# Координаты участков в Rig.Mat - в единицах модели (0..128), здесь в пикселях (вдвое больше).
import random
from PIL import Image
A=ROOT+'/mechforge/src/main/resources/assets/mechforge/textures/';rg=random.Random(4);N=512
im=Image.new('RGBA',(N,N),(0,0,0,0))
def px(x,y,c):
    if isinstance(c,(int,float)): c=(c,c,c)
    im.putpixel((x,y),tuple(max(0,min(255,int(v))) for v in c)+(255,))
def fill(u,v,w,h,f): # участок в единицах модели, f(x,y) в пикселях от его угла
    for y in range(h*2):
        for x in range(w*2):
            c=f(x,y)
            if c is not None: px(u*2+x,v*2+y,c)
def rim(x,y,n=16): # место в плитке n на n: край участка яркий, стык двух плиток внутри него тише
    a,b=x%n,y%n;top=a==0 or b==0;low=a==n-1 or b==n-1;edge=x==0 or y==0 or x==31 or y==31
    return 2 if top and edge and not low else -2 if low and edge else 1 if top else -1 if low else 0
def iron(x,y): # как железный блок: широкие полосы разной яркости, светлый верх и тёмный низ
    v=(238,234,226,230,222,216,222,228)[(y+3*(x//16))%8]+rg.choice((-4,0,0,0,0,4));r=rim(x,y)
    return {2:252,1:240,0:v,-1:198,-2:178}[r]
BL=[[rg.random() for _ in range(11)] for _ in range(11)]
def netherite(x,y): # как незеритовый блок: тёмный, с пятнами по 3 пикселя и рамкой
    v=52+13*(BL[y//3][x//3]>.6)-7*(BL[y//3][x//3]<.2)+rg.choice((-4,0,0,0,4));r=rim(x,y);v={2:80,1:64,0:v,-1:40,-2:34}[r]
    if r==0 and (x%16 in(1,14) or y%16 in(1,14)): v=v*.86
    return (v*1.05,v*.97,v*1.02)
def copper(x,y): # как резная медь: плитки 8 на 8
    a,b=x%8,y%8;v=198+rg.choice((-14,-6,0,0,0,6))-(9 if (x//8+y//8)%2 else 0)+(4 if b<4 else -4)
    return 236 if a==0 or b==0 else 144 if a==7 or b==7 else v
CUTS=[(0,0,10,5),(10,0,16,8),(0,5,5,12),(5,5,10,12),(10,8,16,16),(0,12,10,16)]
def plates(x0,y0,main,cuts,tint):
    for a,b,c,d in cuts:
        k=main*rg.choice((.94,1,1,1.07))
        for y in range(b,d):
            for x in range(a,c): px(x0+x,y0+y,tuple((main*.7 if y==d-1 or x==c-1 else k*1.13 if y==b or x==a else k*(.92 if rg.random()<.14 else 1))*t for t in tint))
        if c-a>4 and d-b>4: px(x0+a+1,y0+b+1,tuple(main*.62*t for t in tint)); px(x0+c-3,y0+d-3,tuple(main*.62*t for t in tint))
fill(0,0,16,16,iron);fill(16,0,16,16,netherite);fill(32,0,16,16,copper)
for i in range(4): plates(96+16*(i%2),16*(i//2),52,CUTS if i in(0,3) else [(16-c,b,16-a,d) for a,b,c,d in CUTS],(1,1.02,1.18))
fill(0,16,8,8,lambda x,y:tuple(v*k for v,k in zip((1,1.03,1.16),((70,92,80,58,40,24)[y%6],)*3)))                 # joint rings
fill(8,16,8,8,lambda x,y:255 if 0<x<15 and 0<y<15 or rg.random()<.4 else 214)                                     # neon
fill(8,24,8,8,lambda x,y:(216,196,184,176,190,184,170,146)[y%8]+rg.choice((-3,0,0,3)))                               # полоска вместо неона
def steel(x,y): # шлифованная сталь: редкие косые блики
    v=170+20*((x+y)%11==0)+8*((x+y)%11==1)-10*(x%8==7)+rg.randint(-6,6); return (v,v*1.02,v*1.08)
fill(16,16,16,16,steel)
def tread(x,y):
    v=(74,68,60,56,46,40,28,22,66,60,52,48,40,34,24,18)[y]*(.55 if x%10==0 else .8 if x%10==9 else 1); return (v,v,v*1.1)
fill(32,16,16,8,tread)
fill(32,24,16,8,lambda x,y:((222,168,42) if rg.random()<.85 else (204,150,34)) if (x+y)//8%2==0 else (38,36,42) if rg.random()<.85 else (46,44,52)) # hazard
fill(48,16,8,8,lambda x,y:(30,28,40) if x in(0,15) or y in(0,15) else (44,40,60) if x%5==0 or y%5==0 else (62,56,82) if (x+y)%3 else (54,48,72))   # seat
fill(56,16,8,8,lambda x,y:((96,98,110) if x%16 else (70,72,84)) if y%4==0 else (60,61,72) if y%4==1 else (24,24,30))                                # grill
# экраны: 1 = светится, остальное тёмный фон. Рисунок задан крупно, вдвое мельче его делает сглаживание лесенок (Scale2x)
def screen(x0,y0,w,h,rows):
    at=lambda x,y:rows[y][x] if 0<=y<len(rows) and 0<=x<len(rows[y]) else '.'
    for y in range(h):
        for x in range(w):
            p,a,b,c,d=at(x,y),at(x,y-1),at(x+1,y),at(x-1,y),at(x,y+1)
            four=(a if c==a and c!=d and a!=b else p,b if a==b and a!=c and b!=d else p,c if d==c and d!=b and c!=a else p,d if b==d and b!=a and d!=c else p)
            for i,q in enumerate(four): px((x0+x)*2+i%2,(y0+y)*2+i//2,{'#':255,'+':150,'.':34 if i//2 else 38,',':58}[q])
screen(0,32,16,12,['................','......##........','.....####.......','.+.+######+.+...','.+.########.+...','...##.##.##.....','...##.##.##.....','......##........','.....#..#.......','....##..##......','...###..###.....','................'])
screen(16,32,12,12,['............','...+++++....','..+..,..+...','.+...,...+..','.+..,#,..+..','.+,,###,,+..','.+..,#,..+..','.+.#.,...+..','..+..,..+...','...+++++....','............','.##.#.###...'])
screen(28,32,12,12,['............','.#########..','............','.######.....','............','.########...','............','.####.......','............','.+.#.+##.+..','.+###+##++..','............'])
# дорожки платы для деталей с третьего уровня: линия в один пиксель, рисуется поверх брони, пустое место прозрачное
def track(points,pads):
    for (x0,y0),(x1,y1) in zip(points,points[1:]):
        n=max(abs(x1-x0),abs(y1-y0))
        for i in range(n+1): px(x0+(x1-x0)*i//n,96+y0+(y1-y0)*i//n,214)
    for x,y in pads:
        for i in range(4): px(x+i%2,96+y+i//2,240)
track([(5,4),(5,6),(12,13),(23,13),(27,17),(27,26)],[(4,3),(27,26)]);track([(7,24),(7,28),(10,28)],[(7,23),(10,28)])
# титаны: ржавчина с мхом (красится бронёй) и трофей (чёрный металл с золотыми жилами, своим цветом)
def noise(seed):
    r=random.Random(seed);G=[[r.random() for _ in range(9)] for _ in range(9)]
    def at(x,y):
        a,b=int(x)%8,int(y)%8;u,v=x-int(x),y-int(y);return (G[b][a]*(1-u)+G[b][a+1]*u)*(1-v)+(G[b+1][a]*(1-u)+G[b+1][a+1]*u)*v
    return at
rt=random.Random(11);NA=noise(11);NB=noise(12)
def rusty(x,y):
    n=NA(x/5.2,y/5.2)*.7+NB(x/2.3,y/2.3)*.3+rt.uniform(-.06,.06);v=(226,220,212,216,208,200,208,214)[y%8]+rt.choice((-5,0,0,4));c=(v,v,v)
    if n>.52: c=(236,140,78) if n<.6 else (206,102,52) if n<.7 else (172,78,40)
    elif n<.3: c=(150,196,96) if n<.25 else (176,204,140)
    k={2:1.12,1:1.04,0:1,-1:.8,-2:.64}[rim(x,y)];return tuple(i*k for i in c)
VEIN=set()
for line in ([(4,2),(8,8),(10,12),(14,15),(16,20),(21,23),(23,28)],[(14,15),(12,18),(8,20),(6,23)],[(14,15),(19,13),(23,9),(26,4)]):
    for (x0,y0),(x1,y1) in zip(line,line[1:]):
        n=max(abs(x1-x0),abs(y1-y0));VEIN|={(x0+round((x1-x0)*i/n),y0+round((y1-y0)*i/n)) for i in range(n+1)}
def gilded(x,y):
    if x in(0,31) or y in(0,31): return (232,178,72) if y==0 or x==0 else (136,88,30)
    if x in(1,30) or y in(1,30): return (164,112,40) if y==1 or x==1 else (30,26,34)
    if (x,y) in VEIN: return (255,206,96) if (x+y)%3 else (214,150,52)
    v=40+rt.choice((-6,0,0,0,6))-(8 if (x-1,y) in VEIN or (x,y-1) in VEIN else 0);return (v,v*.94,v*1.12)
def gold(x,y):
    v=.86+rt.choice((-.06,0,0,0,.05))+(.05 if y%16<8 else -.03);r=rim(x,y);return {2:(236,192,100),1:(208,156,72),0:(176*v,122*v,48*v),-1:(122,80,30),-2:(104,64,24)}[r]
fill(16,48,16,16,rusty);fill(32,48,16,16,gilded);fill(48,48,16,16,gold)
# медь с зеленью (красится: зелёные пятна и остатки рыжего) и иней: редкий и густой, пустое прозрачное
rp=random.Random(23);PA=noise(23);PB=noise(24)
def patina(x,y):
    a,b=x%8,y%8;n=PA(x/4.8,y/4.8)*.75+PB(x/2.1,y/2.1)*.25+rp.uniform(-.06,.06)
    k=(236 if a==0 or b==0 else 144 if a==7 or b==7 else 198+rp.choice((-12,0,0,8)))/198;c=(236,168,120) if n>.6 else (176,226,206) if n<.44 else (200,204,186);return tuple(q*k for q in c)
fill(48,32,16,16,patina)
def rime(u,v,w,h,part):
    G=noise(int(part*100));fill(u,v,w,h,lambda x,y:rp.choice(((226,238,248),(240,247,252),(206,224,240))) if G(x/2.2,y/2.2)*.6+rp.random()*.5+(.18 if min(x,y,2*w-1-x,2*h-1-y)==0 else 0)>1.02-part*.8 else None)
rime(40,32,8,16,.34);rime(48,24,16,8,.8)
# чешуя дракона Края: ряды чешуек 8 на 6 со сдвигом, фиолетовая кромка снизу
def scales(x,y,g=random.Random(31)):
    row=y//5;a=(x+4*(row%2))%8;b=y%5;edge=(b==4 and 1<a<6) or (b==3 and a in(1,6)) or (b<3 and a in(0,7))
    v=1+g.choice((-.07,0,0,.07));return (96,52,138) if edge and b>=3 else (22,17,30) if edge else (62*v,50*v,82*v) if b==0 and 2<a<5 else (44*v,36*v,58*v)
fill(0,24,8,8,scales)
# ПЛАСТИНЫ: по 8 вариантов 32 на 32. Rig.panel берёт края плитки и выбрасывает середину, если грань меньше.
# Поэтому деталь рисовать ТОЛЬКО у края или угла (до 9 пикселей от него) либо полосой во всю длину: в середине её разрежет.
def sheet(u,v,seed,base,cool,warm,edge,dip,own=(1,1,1),wear=.3,dirt=1):
    # base - серый тон, edge и dip - блик сверху и слева, тень снизу и справа, cool/warm - оттенок тени и света
    g=random.Random(seed)
    for k in range(8):
        blot=noise(seed*10+k);H=[[0.]*32 for _ in range(32)];mark={}
        for y in range(32):
            for x in range(32):
                e=min(x,y,31-x,31-y);t=0
                if y==0: t=edge
                elif x==0: t=edge*.7
                elif y==31: t=-dip
                elif x==31: t=-dip*.75
                elif y==1 or x==1: t=edge*.28
                elif y==30 or x==30: t=-dip*.42
                else:
                    t=.09 if y<9 else -.11 if y>22 else 0                              # свет сверху, тень внизу
                    n=blot(x/3.6,y/2.7);t+=(.055 if n>.66 else -.065 if n<.33 else 0)*dirt       # пятна металла, а не шум
                    if g.random()<.05: t+=g.choice((-.07,.06))
                H[y][x]=t
        def dot(x,y,t): H[y][x]=t
        def rivet(x,y): dot(x,y,edge*.95);dot(x+1,y,-dip*.35);dot(x,y+1,-dip*.35);dot(x+1,y+1,-dip*.95)
        def seam(y): # шов во всю ширину: тёмная канавка и блик под ней
            for x in range(1,31): dot(x,y,-dip*.95);dot(x,y+1,edge*.42)
        def upright(x):
            for y in range(1,31): dot(x,y,-dip*.95);dot(x+1,y,edge*.42)
        def vent(x0,y0): # решётка из трёх щелей
            for i in range(3):
                for x in range(x0,x0+6): dot(x,y0+i*2,-dip*1.15);dot(x,y0+i*2+1,edge*.35)
        if k in(3,5,6): # нулевой вариант чистый: он для мелких граней
            for x in(3,27):
                for y in(3,27): rivet(x,y)
        if k in(1,5): seam(8)
        if k in(2,6): upright(7)
        if k==4:
            for x in range(3,29): dot(x,3,-dip*.6);dot(x,28,edge*.45)                     # утопленная панель
            for y in range(3,29): dot(3,y,-dip*.6);dot(28,y,edge*.45)
        if k==7: seam(23);rivet(3,26);rivet(27,26);rivet(3,3)
        if k==1: vent(3,23)
        if k==3: vent(23,4)
        for _ in range(int(wear*24)): # облупленная кромка: светлый скол и тень под ним
            q=g.randint(2,28);side=g.randrange(4);x,y=((q,1),(1,q),(q,30),(30,q))[side];l=g.randint(1,3)
            for i in range(l):
                a,b=(min(30,x+i),y) if side in(0,2) else (x,min(30,y+i));dot(a,b,edge*.8)
        for y in range(32):
            for x in range(32):
                t=H[y][x];c=base*(1+t);h=warm if t>0 else cool;f=min(1,abs(t)*2.2)
                px(u*2+k*32+x,v*2+y,tuple(c*o*(1+(q-1)*f) for o,q in zip(own,h)))
sheet(0,64,41,204,(.84,.90,1.10),(1.03,1.0,.95),.25,.54,dirt=.9)                                      # броня: красится, белая остаётся светлой
sheet(0,80,42,66,(.92,.86,1.10),(1.10,.98,.92),.72,.56,(1.04,.97,1.02))                     # незерит
sheet(0,96,43,186,(.80,.84,1.06),(1.04,1.0,.90),.40,.56,dirt=1.3)                                    # медные вставки
sheet(0,112,44,54,(.9,.92,1.12),(.98,1.0,1.10),.55,.52,(1,1.03,1.18),.12)                   # тёмная механика
def lamp(k,x,y,c): px(k*32+x,224+y,c);px(k*32+x,225+y,tuple(v*.45 for v in c))
lamp(2,3,4,(255,176,64));lamp(6,28,4,(255,92,72))
# ржавая броня титанов: те же пластины, поверх ржавчина от кромок и потёки
for k in range(4):
    A1=noise(70+k);B1=noise(80+k);g=random.Random(90+k)
    for y in range(32):
        for x in range(32):
            r=im.getpixel(((0,3,5,7)[k]*32+x,128+y))[:3];t=sum(r)/636.;e=min(x,y,31-x,31-y)
            n=A1(x/4.6,y/4.6)*.7+B1(x/2,y/3.4)*.3+.10*(e<3)+g.uniform(-.05,.05)
            c=(224,214,206) if n<.5 else (228,142,84) if n<.58 else (190,96,50) if n<.7 else (136,62,36)
            if n<.33: c=(146,186,96)
            px(128+k*32+x,y,tuple(q*t for q in c))
# кланы титанов: те же пластины, поверх то, что на них наросло
def clan(u,v,seed,kinds,paint):
    for k in range(kinds):
        A1=noise(seed+k);B1=noise(seed+20+k);g=random.Random(seed+40+k)
        for y in range(32):
            for x in range(32):
                r=im.getpixel(((0,3,5,7)[k]*32+x,128+y))[:3];t=sum(r)/636.;n=A1(x/4.6,y/4.6)*.7+B1(x/2,y/2.6)*.3+g.uniform(-.05,.05)
                px(u*2+k*32+x,v*2+y,tuple(q*t for q in paint(x,y,n,min(x,y,31-x,31-y),g)))
def sand(x,y,n,e,g): # стёрта песком до металла, снизу намело
    return (236,206,150) if y>27-n*8 else (246,238,222) if e<2 and n>.45 else (206,160,104) if n<.34 else (226,210,184) if (y+int(n*6))%5 else (208,188,156)
def moss(x,y,n,e,g): # мох от верхней кромки, висят плети
    return (112,166,64) if n+.02*(10-y)>.62 else (78,122,46) if n+.02*(10-y)>.55 else (200,210,176) if n>.36 else (170,142,96)
def ice(x,y,n,e,g): # наледь по кромкам и трещины льда
    return (236,250,255) if e<3 and n>.36 else (150,208,240) if abs(n-.5)<.022 else (212,232,244) if n>.42 else (182,202,220)
def sea(x,y,n,e,g): # зелёная медь, ракушки и водоросли
    return (238,214,196) if g.random()<.035 else (120,200,176) if n>.56 else (70,128,104) if n<.32 else (196,206,196)
def cursed(x,y,n,e,g): # чёрный металл порталов с фиолетовыми трещинами
    return (214,120,255) if abs(n-.5)<.024 else (150,90,190) if abs(n-.5)<.05 else (150,140,168) if e<2 else (104,96,124)
clan(0,0,200,4,ice);clan(64,16,210,4,sand);clan(64,32,220,4,moss);clan(64,48,230,4,sea);clan(16,48,240,1,cursed)
# РАБОЧИЙ (client/Worker.java): ряд от u=128. Здесь пиксель - единица модели. Металл ровный, пятна по 3 пикселя, кромка мягкая: как железный блок
def vanilla(u,v,seed,base,own=(1,1,1),edge=.10,dip=.20,spots=.05,wood=0):
    g=random.Random(seed)
    for k in range(8):
        B=[[g.choice((-1,-.5,0,0,0,.5,1)) for _ in range(12)] for _ in range(17)]
        for y in range(32):
            for x in range(32):
                t=B[y//2][x//3]*spots+round(g.gauss(0,.5))*.028
                if wood: t=((0,.05,-.02,.03,-.05,.02,.0,-.3)[y%8]+round(g.gauss(0,.6))*.03+(-.12 if g.random()<.05 else 0))
                if y==0: t+=edge
                elif x==0: t+=edge*.6
                elif y==31: t-=dip
                elif x==31: t-=dip*.6
                elif y==30: t-=dip*.35
                if not wood and k in(3,6) and x in(2,29) and y in(2,29): t-=.24    # заклёпка в один пиксель
                px(u*2+k*32+x,v*2+y,tuple(base*(1+t)*o for o in own))
vanilla(128,0,301,184);vanilla(128,16,302,138);vanilla(128,32,303,82,(.93,.98,1.08),.16,.26,.07);vanilla(128,48,304,50,(.92,.96,1.1),.18,.26,.07)
vanilla(128,64,305,235,edge=.08);vanilla(128,80,306,132,(1.12,.80,.46),.12,.3,wood=1)
def dab(i,c,s=.05,line=0):
    g=random.Random(400+i);fill(128+8*i,96,8,8,lambda x,y:tuple(v*(1+g.choice((-s,0,0,s))-(line if y%4==3 else 0)) for v in c))
dab(0,(226,166,40),.06);dab(1,(158,40,36),.08,.12);dab(2,(74,54,36));dab(3,(228,226,214),.04);dab(4,(200,34,24),.08)
dab(5,(255,232,140),.03);dab(6,(150,138,104),.05);dab(7,(255,158,52),.05);dab(8,(255,246,206),.02);dab(9,(206,232,240),.03);dab(10,(186,42,36),.05);dab(11,(112,110,106),.1)
os.makedirs(A+'entity',exist_ok=True);im.save(A+'entity/mech.png')
