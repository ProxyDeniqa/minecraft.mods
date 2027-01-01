import os;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import random
from PIL import Image
B=ROOT+'/seraphwings/src/main/resources/assets/seraphwings/textures/'
P=dict(k='15111a',K='221a27',b='33262f'.replace('2f','3a'),B='4b3850',h='6a5069', m='3c0c1b',M='561122',r='741829',R='92202f', e='c93a24',o='f2662c',y='ffa347',Y='ffd27a')
rgb=lambda c:tuple(int(P[c][i:i+2],16) for i in(0,2,4))+(255,)
im=Image.new('RGBA',(64,64),(0,0,0,0));rg=random.Random(6)
def put(x,y,rows):
    for j,r in enumerate(rows):
        for i,c in enumerate(r): im.putpixel((x+i,y+j),rgb(c))
put(0,0,[('KBbk' if j%5 else 'bhBK') if j<12 else 'BhhB' if j<14 else ('KBbk' if j%4 else 'KbbK') for j in range(24)])
put(8,0,['kbbk','KbBK','bBhb','BhhB','eooe','oyyo','yYYy','YYYY'])
def web(x0,w,veins):
    g=[['M']*w for _ in range(24)]
    for y in range(24):
        for x in range(w):
            t=y/23+rg.uniform(-.09,.09)
            g[y][x]='m' if t<.28 else 'M' if t<.58 else 'r' if t<.80 else 'R'
    for x in range(w): g[20][x]='R' if (x*5)%3 else 'e';g[21][x]='e';g[22][x]='o' if x%4 else 'e';g[23][x]='y' if (x*3)%4 else 'o'
    for x,y,dx,n in veins:               # darker veins branching towards the edge
        f=x
        for k in range(n):
            if 0<=int(f)<w and y+k<20: g[y+k][int(f)]='m' if (y+k)>8 else 'k'
            f+=dx
    put(x0,0,[''.join(r) for r in g])
web(16,16,[(8,2,0,17),(8,8,-.5,10),(8,11,.5,8),(4,13,-.3,6),(12,14,.3,6)])
web(32,24,[(6,1,.15,18),(15,1,-.12,18),(7,9,-.5,9),(14,8,.5,10),(11,12,0,7)])
im.save(B+'entity/devil_wings.png')
I=['.o..............','.kh.............','.kBh............','kbrkh...........','kRrrkk..........','kRRrrrk.........','kRkRrrkk........','kRkRrkrrk.......','kokRkrrrk.......','k.kokRkrk.......','...kokRkk.......','...k.koRk.......','.....k.ok.......','.......kk.......','................','................']
o=Image.new('RGBA',(16,16),(0,0,0,0))
for y,r in enumerate(I):
    r=r[:9]
    for x,c in enumerate(r[:8]):
        if c!='.':o.putpixel((x,y+1 if y<15 else y),rgb(c));o.putpixel((15-x,y+1 if y<15 else y),rgb(c))

