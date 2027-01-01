"""Текстуры блоков бездны 16x16. T[имя] = массив 16x16x5: RGBA и свечение. python3 -I не нужен, свой код."""
import numpy as np
from math import *
def hx(s): return [tuple(int(c[i:i+2],16) for i in (0,2,4)) for c in s.split()]
# цвета слоёв
BONE=hx('857b68 a1977f b8ae96 cac1aa dad3be e9e4d5'); SAGE=hx('62705b 7a8a6f 92a086 aab69c c2cbb3 dbe0cd')
OCHRE=hx('6d4c29 8a6538 a98149 c29d62 d8b985 e8d3a8'); AMBER=hx('9c4a0c d97c14 ffae2e ffe491')
COAL=hx('10141d 181e2b 222a3b 2e384d 3e4a62 56647e'); PORC=hx('727e8d 98a4b0 bac4cc d5dce1 eaeff1 fbfdfd')
VERD=hx('173a38 24564f 367668 519683 7cb7a0 b0d9c3'); TURQ=hx('0b7f86 17c3bd 6ff5e6 d6fff8')
SOOT=hx('0f1f22 162c30 1f3c40 2c5254 42706e 6b9c94'); CLAY=hx('7d654b 97795a b0916e c4a886 d3bc9c e3d2b8')
import os
# варианты гаммы слоя 2: GAMMA=A|B|C|D. Порядок: камень, фарфор, крона, свет, мох, кора, ил, вода, руда
GAM={
'A':('131a33 1a2445 233058 2f3f70 40528a 6277ab','8d8b8a b2afab d2cec7 e8e4dc f6f3ec ffffff','a19c96 c3beb6 dfdad1 efebe3 f9f6f0 ffffff','d98a3a ffc36b ffe3a6 fff7dc','161c2c 1f283c 2b374f 3b4a64 54657f 8595aa','8a8d98 aeb0b8 cbccd1 dfdfe1 eeedea faf8f2','1b1d2b 25283a 32364c 42475f 565c77 757c98','0f1a3a 162550 223568 3a5290'),
'B':('17120f 211a15 2e251d 3e3227 524335 70604c','6f675c 948a7b b5aa98 d2c8b5 e6decd f5efe2','3c2a17 5e4322 86622f ab8240 cda75c ecd08e','b9b29a e6e2cc f7f5e6 ffffff','1a1c12 25281a 343823 474c30 62683f 8a8f5c','0f0b09 1a1410 271e18 362a21 47382c 5f4d3d','1b1511 271f19 372c23 483a2e 5d4c3c 7d6a55','14150f 20221a 303328 4a4e3c'),
'C':('1f1e22 2b2a2f 3a383f 4c4951 625e67 827d87','8c8083 ae a1a3'.replace('ae a1a3','aea1a3')+' cdc0c0 e2d6d4 f0e7e3 fbf5f1','6e4249 965d63 bb7f80 d6a19c e9c3ba f7e0d6','d9695a ff9c83 ffc9b0 fff0e2','2c2a2c 3a3738 4c4747 625b59 7e7470 a5988f','17161a 212025 2e2c32 3e3b43 514d57 6b6671','2a2323 382f2e 493d3b 5c4e4a 74635d 94827a','2a2a33 383742 4d4a57 6f6872'),
'D':('0d0d0e 151516 1f1f21 2c2c2f 3d3d41 58585d','74767a 989a9e bbbdc0 d6d8da ebecec fbfbfb','7f8184 a3a5a8 c4c6c8 dddfe0 eff0f0 ffffff','8f1014 d81f22 ff4a3c ffb09a','3a3c3e 4d5052 63676a 7d8285 9ca1a4 c2c6c8','0a0a0b 121213 1b1b1d 27272a 353539 49494e','131314 1d1d1f 29292c 37373a 48484c 646469','08080a 101013 1b1b20 303038')}
G2=os.environ.get('GAMMA','C') # C - выбор Деницы
SILT=hx('1c1a24 26232f 322e3c 3f3a4a 504a5c 6a6478');WA2=hx('0d1f2b 123040 1a4553 257078');BL=hx('0a0c12 12161f 1b212d 262e3c 354050 4c5a6c')
if G2: COAL,PORC,VERD,TURQ,SOOT,BL,SILT,WA2=map(hx,GAM[G2])
T={}
def blank(): return np.zeros((16,16,5),np.uint8)
def paint(ix,pal):
    a=blank(); p=np.array(pal,np.uint8); a[...,:3]=p[np.clip(ix,0,len(pal)-1).astype(int)]; a[...,3]=255; return a
def px(a,x,y,c,g=0,wrap=True):
    x,y=int(floor(x)),int(floor(y))
    if wrap: x%=16;y%=16
    elif not(0<=x<16 and 0<=y<16): return
    a[y,x]=(*c,255,255*bool(g))
def noise(r,fx,fy):
    g=r.random((fy,fx)); y,x=np.mgrid[0:16,0:16]; u=x*fx/16; v=y*fy/16; i=u.astype(int); j=v.astype(int); a=u-i; b=v-j
    f=lambda J,I:g[J%fy,I%fx]
    n=(f(j,i)*(1-a)+f(j,i+1)*a)*(1-b)+(f(j+1,i)*(1-a)+f(j+1,i+1)*a)*b
    return n.ravel().argsort().argsort().reshape(16,16)/255
def R(s): return np.random.default_rng(s)
def cells(r,n,sx=1,sy=1):
    p=r.random((n,2))*16; y,x=np.mgrid[0:16,0:16]+.5; d=[]
    for q in p:
        dx=abs(x-q[0]);dx=np.minimum(dx,16-dx)*sx;dy=abs(y-q[1]);dy=np.minimum(dy,16-dy)*sy;d.append(np.hypot(dx,dy))
    d=np.array(d);o=np.sort(d,0);return d.argmin(0),o[1]-o[0]
def shards(r,n,pal,sx,sy,gap=.9,lo=2,hi=4):
    i,e=cells(r,n,sx,sy);t=r.integers(lo,hi+1,n)[i];up=np.roll(i,1,0)!=i;dn=np.roll(i,-1,0)!=i
    t=np.where(up,t+1,np.where(dn,t-1,t));return paint(np.where(e<gap,0,t),pal)
X,Y=np.meshgrid(np.arange(16),np.arange(16))
W1=np.round(1.3*np.sin(2*pi*X/16)+.7*np.sin(4*pi*X/16+1)).astype(int)
BAND=np.array([4,4,3,3,2,3,4,5,4,3,3,1,2,3,4,4])
def windstone(s):
    n=noise(R(s),3,8);return BAND[(Y+W1)%16]+(n>.84)*1-(n<.14)*1
def edges(ix,hi=1,lo=1):
    ix=ix.copy();ix[0]+=hi;ix[:,0]+=hi;ix[-1]-=lo;ix[:,-1]-=lo;return ix
def humstone(s):
    r=R(s);n=noise(r,4,4);ix=2+(n>.72)*1-(n<.22)*1
    for cx,cy,rad in {0:[(7.5,7.5,7)],1:[(5,6,4.6),(12.5,12.5,2.6)],2:[(10,9,5.2)],3:[(3.5,12,2.6)]}[s%4]:
        d=np.hypot(X-cx,Y-cy)
        ix=np.where((d<=rad),2,ix)
        for k in np.arange(rad,0,-2.3): ix=np.where(abs(d-k)<.5,np.where((X+Y)<cx+cy,4,1),ix)
        ix=np.where(d<.8,4,ix)
    return ix
def bricks(ix,pal,rows,dark):
    ix=ix.copy();y=0
    for h,js in rows:
        ix[y]+=1;ix[y+h-1]=dark
        for j in js: ix[y:y+h,j]=dark;ix[y:y+h-1,(j+1)%16]+=1
        y+=h
    return paint(ix,pal)
def combed(s,pal,n=34,base=2):
    r=R(s);a=paint(base+(noise(r,3,6)>.6)*1-(noise(r,3,6)<.22)*1,pal)
    for k in range(n):
        x,y=r.random(2)*16;L=r.integers(4,8);c=pal[r.choice([1,3,3,4,4,5])];b=r.random()*1.6-.5
        for i in range(L): px(a,x+i,y+b*sin(i/L*pi),c)
    return a
def fringe(low,top,s,deep=3):
    r=R(s);a=low.copy()
    for x in range(16):
        d=deep+[0,1,2,1,0,2,3,1,0,1,3,2,0,1,2,1][(x+s*5)%16]
        for y in range(d): px(a,x+(y>2),y,top[(1 if y>=d-1 else 3 if (x*7+y*3+s)%5 else 4)])
    return a
def log(s,pal,mode):
    r=R(s);col=np.array([2,3,3,4,3,2,3,4,4,3,2,1,3,3,4,3])
    ix=col[(X+np.round(1.2*np.sin(2*pi*Y/16)).astype(int))%16] if mode=='twist' else col[X]
    n=noise(r,8,3);return ix+(n>.86)*1-(n<.16)*1
def rings(pal,bark):
    d=np.maximum(abs(X-7.5),abs(Y-7.5))*.55+np.hypot(X-7.5,Y-7.5)*.45
    a=paint(np.where(np.floor(d*.95)%2==0,4,3)-(d<1.4)*1,pal);m=(X%15==0)|(Y%15==0);a[m]=bark[m];return a
def planks(s,pal,nail=None):
    r=R(s);ix=np.zeros((16,16),int)
    for b in range(4):
        t=r.integers(2,4);n=noise(r,2,16);ix[b*4:b*4+4]=t+(n[b*4:b*4+4]>.68)*1-(n[b*4:b*4+4]<.2)*1;ix[b*4]+=1;ix[b*4+3]=0
        j=[4,12,7,15][b];ix[b*4:b*4+3,j]=0
    a=paint(ix,pal)
    if nail:
        for b in range(4):
            for q in (2,-3): px(a,[4,12,7,15][b]+q,b*4+1,nail)
    return a
def holes(a,s,cut): a[noise(R(s),8,8)<cut]=0;return a
def stroke(a,pts,c,g=0,w=1):
    for (x0,y0),(x1,y1) in zip(pts,pts[1:]):
        n=int(max(abs(x1-x0),abs(y1-y0))*2)+1
        for i in range(n+1):
            for k in range(w): px(a,x0+(x1-x0)*i/n+k,y0+(y1-y0)*i/n,c,g,False)
# ---------- слой 1
for i in range(4):
    T[f'windstone{i}']=paint(windstone(i+1),BONE)
    n=noise(R(40+i),4,4);T[f'windstone_top{i}']=paint(3+(n>.7)*1-(n<.25)*1+(noise(R(50+i),4,7)>.9),BONE)
    T[f'felt_top{i}']=combed(60+i,SAGE)
T['windstone_chipped']=shards(R(7),11,BONE,.75,1.25)
T['windstone_smooth']=paint(edges(3+(BAND[(Y+W1)%16]>4)*1),BONE)
T['windstone_bricks']=bricks(np.clip(BAND[(Y+W1)%16],2,4),BONE,[(5,[3,]),(5,[11]),(6,[6])],0)
n=noise(R(9),4,4);T['clay']=paint(2+(n>.6)*1+(n>.88)*1-(n<.2)*1,CLAY)
for x,y,l in [(2,3,3),(9,7,4),(4,12,3),(12,13,2)]:
    for i in range(l): px(T['clay'],x+i,y,BONE[5]);px(T['clay'],x+i,y+1,CLAY[1])
for i in range(3): T[f'felt_side{i}']=fringe(T['clay'],SAGE,i)
n=noise(R(12),8,8);T['mica_sand']=paint(3+(n>.6)*1-(n<.25)*1,hx('a8936e bba57f cdb993 dbcaa8 e8dbc0 fffdf2'))
for x,y in [(2,2),(9,1),(13,6),(5,8),(10,11),(1,13),(14,14)]: px(T['mica_sand'],x,y,(255,255,250));px(T['mica_sand'],x+1,y+1,(214,226,214))
SW=hx('8b7657 b39f7f cdbd9f ded1b7 ebe2cf f6f1e4')
T['sail_log']=paint(log(3,SW,'twist'),SW)
for x,y,l in [(3,2,4),(10,8,5),(6,13,3)]:
    for i in range(l): px(T['sail_log'],x+i,y+i*.4,OCHRE[2]);
T['sail_log_top']=rings(SW,T['sail_log']);T['sail_planks']=planks(5,SW)
CL=hx('b08a4e c9ab74 dcc79a eadcb9 f3ebd2 fbf7e8')
for i in range(3):
    n=noise(R(70+i),3,3);a=paint(3+(n>.55)*1,CL)
    for x in (2,7,12): stroke(a,[(x+(i-1),0),(x+(i-1)+1,6),(x+(i-1),11),(x+(i-1),15)],CL[2])
    for y in (3,8,14):
        for x in range(16): 
            if (x+y+i)%5: px(a,x,y+(x%8>4),CL[5] if x%3 else CL[4])
    T[f'sail{i}']=a
a=T['sail0'].copy()
for x in range(16):
    d=11+[0,1,3,4,3,1,0,0,2,4,3,2,0,1,2,1][x];a[d:,x]=0
    for y in range(d-6,d): px(a,x,y,OCHRE[3+(y<d-4)-(y>d-2)])
    px(a,x,d-1,AMBER[1])
T['sail_hem']=a
KN=hx('4b3826 63492f 7d5f3e 967550 ad8d66 c4a981')
a=paint(log(8,KN,'')-0,KN)
for cx,cy,q in [(5,5,3),(12,12,2.3)]:
    d=np.hypot(X-cx,(Y-cy)*.8)
    for k,c in ((q,1),(q-1,4),(q-2,0)): a[abs(d-k)<.55]=(*KN[c],255,0)
T['knot_log']=a;T['knot_log_top']=rings(KN,a);T['knot_planks']=planks(11,KN)
T['knot_leaves']=holes(combed(80,hx('46553f 5d6f51 758864 8da079 a7b792 c5cfae'),44),81,.2)
a=blank()
for x,h,b in [(3,6,2),(6,1,4),(9,4,3),(11,8,3),(5,9,-2)]:
    stroke(a,[(x+1,15),(x+1,h+5),(x+b*.6+1,h+2)],SAGE[1])
    for k in range(6): stroke(a,[(x+b*k/5+1,h+5-k),(x+b*k/5+2+(k%2),h+5-k)],[BONE[5],(255,253,244)][k%2])
T['plume']=a
a=blank()
for x,h,b in [(7,3,0),(3,8,-1),(11,6,2),(8,10,3)]:
    stroke(a,[(7,15),(x,h+2)],SAGE[0]);
    for dx,dy,c in [(0,0,2),(1,0,1),(0,1,2),(1,1,1),(0,-1,3),(-1,0,2),(-1,1,1),(0,2,0)]: px(a,x+dx,h+dy,AMBER[c],1,False)
T['amber_buds']=a
a=blank()
for x,o in ((4,0),(11,3)):
    stroke(a,[(x+sin((y+o)/16*2*pi)*1.8,y) for y in range(16)],SAGE[0],0,2)
    for y in (2,8,13):
        yy=(y+o)%16;xx=x+sin((yy+o)/16*2*pi)*1.8;q=1 if y%2 else -1
        for i,(dx,dy) in enumerate([(1,0),(2,0),(3,-1),(3,-2),(2,1),(4,-1)]): px(a,xx+dx*q+(q>0),yy+dy,SAGE[2+i%3])
T['anchor_vine']=a
a=T['windstone1'].copy()
for x,y,w in [(2,3,5),(9,1,4),(8,7,6),(3,11,4),(11,12,4)]:
    for i in range(w): px(a,x+i,y-i//2,(255,255,248));px(a,x+i,y+1-i//2,(206,222,214));px(a,x+i,y+2-i//2,OCHRE[1])
    px(a,x,y+1,AMBER[1])
T['wind_mica_ore']=a
a=T['windstone2'].copy()
for i in range(-3,19):
    y=4+i*.45+1.4*sin(i*.7)
    for k in range(6): 
        if 0<=i<16: px(a,i,y+k,[OCHRE[0],OCHRE[4],OCHRE[3],OCHRE[2],OCHRE[1],OCHRE[0]][k] if (i+k)%4 or k in(0,5) else OCHRE[0],0,False)
T['cable_ore']=a
BR=hx('3d3226 5a4932 7b6645 9c8459 bba274 d9c596')
ix=np.full((16,16),4);ix=edges(ix,1,1);ix[2:14,2:14]=3;ix[2,2:14]=2;ix[2:14,2]=2;ix[13,3:14]=5;ix[3:14,13]=5
a=paint(ix,BONE)
for i in range(4): 
    for x,y in ((4+i,7-i+1),(8+i,5+i),(4+i,8+i),(8+i,11-i)): px(a,x,y,BR[2])
px(a,7,7,AMBER[1]);px(a,8,7,AMBER[2]);px(a,7,8,AMBER[2]);px(a,8,8,AMBER[1]);T['ancient_plate']=a
f=np.array([1,3,4,2,1,3,5,4,3,2,1,3,4,3,2,1]);ix=f[X].copy();T['ancient_column']=paint(ix,BONE)
for y,c in ((0,5),(1,3),(14,3),(15,1)): T['ancient_column'][y,:,:3]=BR[c]
d=np.maximum(abs(X-7.5),abs(Y-7.5));T['ancient_column_top']=paint(np.where(d>6.6,2,np.where(d>5.5,4,np.where(d>3.5,3,np.where(d>2.5,1,4)))),BONE)
a=blank();m=((X-Y)%8<2)|((X+Y+1)%8<2);a[m]=(*BR[3],255,0);m2=((X-Y)%8==1);a[m2]=(*BR[1],255,0);a[((X+Y+1)%8==0)]=(*BR[4],255,0)
m=(X<2)|(Y<2)|(X>13)|(Y>13);a[m]=(*BR[2],255,0);a[(X==0)|(Y==0)]=(*BR[4],255,0);a[(X==15)|(Y==15)]=(*BR[0],255,0);T['ancient_grate']=a
ix=np.array([1,4,3,2])[(Y+(X//3))%4];T['drum_side']=paint(ix,OCHRE);T['drum_side'][:2,:,:3]=BR[3];T['drum_side'][14:,:,:3]=BR[1]
d=np.hypot(X-7.5,Y-7.5);a=paint(np.where(d>6.5,3,np.where(d>5.3,1,np.where((abs(X-7.5)<1)|(abs(Y-7.5)<1),4,0))),BR);a[d<2.2]=(*BR[5],255,0);a[d<1]=(*BR[0],255,0);T['drum_end']=a
T['water1']=paint(3+(noise(R(90),2,5)>.7)*1-(noise(R(91),2,5)<.25)*1,hx('5a8a86 6b9c96 7aaca3 8bbbb0 a2ccbf b9dccd'))
# ---------- слой 2
for i in range(4):
    T[f'humstone{i}']=paint(humstone(i+4),COAL)
    r=R(160+i);n=noise(r,4,4);a=paint(1+(n>.5)*1+(n>.82)*1,SOOT)
    for k in range(20): x,y=r.integers(0,16,2);px(a,x,y,SOOT[4]);px(a,x,y+1,SOOT[0])
    for k in range(3): x,y=r.integers(0,16,2);px(a,x,y,VERD[3])
    T[f'moss_top{i}']=a
T['humstone_chipped']=shards(R(17),11,COAL,1,1,.8,2,3)
T['humstone_smooth']=paint(edges(np.where(abs(np.hypot(X-7.5,Y-7.5)-5)<.5,3,2)),COAL)
T['humstone_bricks']=bricks(2+(noise(R(18),4,4)>.7)*1,COAL,[(8,[7]),(8,[15])],0)
for cx,cy in((3,3),(11,3),(3,11),(11,11)):
    for i,j in((0,-1),(1,0),(0,1),(-1,0)): px(T['humstone_bricks'],cx+i,cy+j,COAL[4])
n=noise(R(19),5,5);T['silt']=paint(2+(n>.6)*1-(n<.25)*1,SILT)
for x,y in((3,4),(11,2),(7,9),(13,12),(2,13)): px(T['silt'],x,y,PORC[1]);px(T['silt'],x+1,y,PORC[0])
for i in range(3): T[f'moss_side{i}']=fringe(T['silt'],SOOT,i,2)
T['porcelain_crumb']=shards(R(23),26,PORC,1,1.1,.55,1,3)
for x,y in((3,3),(10,6),(5,12)): px(T['porcelain_crumb'],x,y,VERD[2] if G2=='C' else (70,120,170));px(T['porcelain_crumb'],x+1,y,VERD[3] if G2=='C' else (110,155,195))
a=paint(log(24,BL,'')-0,BL)
for x,y0,y1 in((4,2,7),(11,8,14),(8,0,3)): stroke(a,[(x,y0),(x+1,(y0+y1)/2),(x,y1)],BL[0] if G2 else TURQ[1],not G2)
T['bell_log']=a;T['bell_log_top']=rings(BL if G2 else hx('0a0c12 12161f 1f3a40 2b5557 3b7672 5ea39a'),a);T['bell_planks']=planks(25,BL[1:]+[(110,128,146)],VERD[3])
n=noise(R(26),4,3);ix=np.array([1,2,3,4,3,2,2,1])[X%8]+(n>.75)*1;a=paint(ix,VERD);
if G2=='A':
    for x,y in [(x,(4+[0,1,2,1,0,-1,-2,-1][x%8])%16) for x in range(16)]+[(x,(12+[0,-1,-2,-1,0,1,2,1][x%8])%16) for x in range(16)]+[(3,8),(4,7),(5,8),(4,9),(11,8),(12,7),(13,8),(12,9)]: px(a,x,y,(52,84,160))
T['cup']=a
a=a.copy()
for x in range(16):
    d=11+[0,1,2,3,3,2,1,0][x%8]
    for y in range(d-4,d): px(a,x,y,TURQ[max(0,min(3,y-d+4))] if y>d-4 else VERD[4],y>d-(3 if G2 else 4))
    a[d:,x]=0
T['cup_rim']=a
d=np.hypot(X-7.5,Y-7.5);a=paint(np.where(d<3,3,np.where(d<5.5,2,np.where((X+Y)%3==0,0,1))),TURQ);a[...,4]=255;T['cup_heart']=a
TB=VERD;col=np.array([1,2,3,4,5,4,3,3,2,2,1,1,2,3,4,2]);a=paint(col[X],TB)
for y in(0,8): a[y,:,:3]=np.array(TB)[1];a[(y+1)%16,:,:3]=np.array(PORC)[3];a[(y+2)%16,:,:3]=np.array(PORC)[1]
T['tube_log']=a;T['tube_in']=paint(np.zeros((16,16),int)+(Y<3)*1,[(12,26,28),VERD[1]]);T['tube_planks']=planks(27,VERD,PORC[4])
a=blank()
stroke(a,[(7,15),(7,7)],PORC[3],0,2);stroke(a,[(12,15),(12,11)],PORC[2])
for y,x0,x1,c in((2,6,9,2),(3,4,11,1),(4,3,12,1),(5,2,13,2),(6,2,13,3)): stroke(a,[(x0,y),(x1,y)],TURQ[c],1)
for y,c in((9,1),(10,3)): stroke(a,[(10,y),(14,y)],TURQ[c],1)
for x in(3,6,9,12): px(a,x,7,TURQ[0],1)
T['lantern_shroom']=a
a=blank()
for x,h in((1,6),(3,2),(5,8),(7,1),(9,5),(11,0),(13,7),(14,3)): stroke(a,[(x,15),(x,h)],PORC[1] if x%3 else VERD[3]);px(a,x,h,TURQ[2],1,False)
T['string_grass']=a
a=blank();stroke(a,[(7,15),(7,10)],VERD[2],0,2)
for y,x0,x1 in((4,5,10),(5,4,11),(6,3,12),(7,3,12),(8,3,12),(9,4,11),(10,5,10)):
    for x in range(x0,x1+1): px(a,x,y,PORC[2 if x<x0+2 else 4 if x<x1-2 else 1])
for x,y in((6,6),(9,7),(7,8),(5,8)): px(a,x,y,TURQ[1],1)
for x,y in((3,2),(7,1),(11,2),(13,0),(5,0)): px(a,x,y,TURQ[2],1)
stroke(a,[(4,13),(7,15)],VERD[3]);stroke(a,[(12,12),(8,15)],VERD[3]);T['sporer']=a
a=T['humstone3'].copy();CU=hx({'A':'6e4a1e 9c6f30 d3a254 ffe0a0','D':'2a2a2c 48484b 8f1014 ff4a3c'}.get(G2,'6b3320 a85a34 dd8a55 ffc495'))
for cx,cy,q in((4,4,2.6),(11,6,2.2),(6,12,2.4),(13,13,1.8)):
    d=np.hypot(X-cx,Y-cy);m=abs(d-q)<.6;a[m&(X+Y<cx+cy)]=(*CU[3],255,0);a[m&(X+Y>=cx+cy)]=(*CU[1],255,0);px(a,cx,cy,CU[2]);px(a,cx-1,cy-1,TURQ[1],1)
T['ringing_copper_ore']=a
a=T['humstone3'].copy();s=shards(R(31),12,PORC,1,1,.8,1,3);m=noise(R(32),3,3)>.55;a[m]=s[m];T['grey_porcelain_ore']=a
ix=edges(np.full((16,16),4),1,2);a=paint(ix,PORC);BLU,B2=((122,58,62),(202,140,134)) if G2=='C' else ((58,112,160),(120,165,198))
d=np.hypot(X-7.5,Y-7.5);a[abs(d-5)<.5]=(*BLU,255,0);a[abs(d-2)<.6]=(*B2,255,0)
for x,y in((1,1),(14,1),(1,14),(14,14),(2,1),(1,2),(13,1),(14,2),(1,13),(2,14),(13,14),(14,13)): px(a,x,y,B2)
T['ancient_tile']=a
CP=VERD if G2 else hx('1c3f3c 2c625a 418577 63a68f 8fc7ae c7ead6')
a=paint(np.array([1,2,3,4,5,4,3,3,2,2,2,1,1,2,3,2])[X],CP)
for y in(0,1,2,13,14,15): a[y,:,:3]=np.array(CU)[np.array([2,1,1,0])[(X[0]//4)%4]] if y in(1,14) else np.array(CU)[1 if y in(0,13) else 0]
T['pipe']=a;T['pipe_in']=paint(np.zeros((16,16),int),[(10,20,22)])
BZ=hx('5a3a22 7d5631 a57a47 c9a062 e4c58a f7e6b8')
a=paint(np.array([1,2,3,4,5,4,3,3,2,3,3,2,2,1,1,1])[X],BZ);a[3,:,:3]=BZ[0];a[12,:,:3]=BZ[0];a[13,:,:3]=np.array(VERD)[4]
for x in(2,7,12): px(a,x,7,VERD[4]);px(a,x+1,8,VERD[4]);px(a,x,9,VERD[3])
T['bell']=a
T['water2']=paint(1+(noise(R(95),2,5)>.72)*1,WA2)
def door(pl,met,gl):
    out=[]
    for half in(0,1):
        a=T[pl].copy();a=np.rot90(a).copy();a[:,0]=a[:,15]=(*met[1],255,0);a[(0 if half==0 else 15)]=(*met[1],255,0)
        if half==0:
            for y in range(3,11):
                for x in range(4,12): a[y,x]=(*gl[(x+y)%5==0],255,0) if 4<x<11 and 3<y<10 and x!=8 else (*met[2],255,0)
        else:
            for x in range(16): a[8,x]=(*met[2],255,0)
            px(a,13,2,met[4]);px(a,13,3,met[3])
        out.append(a)
    return out
T['sail_door_t'],T['sail_door_b']=door('sail_planks',BR,[CL[2],CL[4]]);T['knot_door_t'],T['knot_door_b']=door('knot_planks',BR,[AMBER[1],AMBER[2]])
T['bell_door_t'],T['bell_door_b']=door('bell_planks',VERD,[TURQ[0],TURQ[1]]);T['tube_door_t'],T['tube_door_b']=door('tube_planks',PORC,[COAL[2],COAL[4]])
T['man']=paint(X*0,[(48,52,66)]);T['man_s']=paint(X*0,[(176,66,48)]);T['man_h']=paint((Y<6)*1,[(230,188,152),(82,56,40)])

# ---------- энергия
def _lump(shape,pal,shine):
    """Кусок 16x16 по строкам: число = цвет."""
    a=blank()
    for y,row in enumerate(shape):
        for x,c in enumerate(row):
            if c!='.': a[y,x]=(*pal[int(c)],255,255*(int(c)>=shine))
    return a
_A=hx('5c2c08 9c4a0c c86a10 f08c1c ffb63c ffe491')
T['amber_item']=_lump(['................','................','.......000......','.....0011200....','....012234310...','...01234454310..','...01345543320..','..013454433210..','..01344333221100','..01233222111230','...0122211012450','...0011100123431','....000.01234320','........01232100','.........00000..','................'],_A,4)
_C=hx('3a1a12 6b3320 a85a34 dd8a55 ffc495 fff0e2')
T['ringing_copper_item']=_lump(['................','................','.....000000.....','...0033443300...','..003442244300..','..034420024430..','.0342001100243..','.034201331024300','.034201331024320','.0332001100233210','..0332000023321.','..0233211233210.','...02233332210..','....001222100...','......00000.....','................'],_C,5) if 0 else blank()
a=T['ringing_copper_item'];d=np.hypot(X-7.5,(Y-7.8)*1.08)
for lo,hi in((4.1,6.6),(0,2.1)):
    m=(d>=lo)&(d<=hi);k=np.clip(3-((X-7.5)+(Y-7.8))*.32,1,4).astype(int)
    a[m]=np.concatenate([np.array(_C)[k][m],np.full((m.sum(),2),(255,0))],1)
    e=(m&((d>hi-.75)|((lo>0)&(d<lo+.6))));a[e]=(*_C[0],255,0)
m=(abs(X-Y)<1)&(d>2.1)&(d<4.2);a[m]=(*_C[2],255,0);a[4,4]=a[4,5]=(*_C[5],255,255)
a=T['amber_buds'].copy();m=a[...,4]>0;a[m]=0
for x,h in((7,5),(3,10),(11,8),(8,12)): px(a,x,h+1,SAGE[2]);px(a,x+1,h+1,SAGE[3])
T['amber_buds_picked']=a
for k in range(4): # сердце столба: рама из бронзы, внутри янтарь, горит настолько, насколько полон
    a=T['ancient_plate'].copy();a[1:15,3:13,:3]=BR[1];a[1:15,3]=(*BR[4],255,0);a[1:15,12]=(*BR[0],255,0);a[2:14,4:12,:3]=BR[0]
    for y in range(2,14):
        on=(13-y)//4<k
        for x in range(5,11): px(a,x,y,(AMBER[3] if 6<x<9 else AMBER[2] if 5<x<10 else AMBER[1]) if on else ((74,48,26) if 6<x<9 else (58,38,22)),on)
    for y in(1,5,9,14): a[y,3:13]=(*BR[3],255,0)
    T[f'charge_post{k}']=a
