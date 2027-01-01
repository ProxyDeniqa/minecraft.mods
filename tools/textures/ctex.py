import os;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import random
from PIL import Image
A=ROOT+'/dragonphone/src/main/resources/assets/dragonphone/textures/'
P=dict(a='9a5cf0',b='7b3fd6',c='6330b4',d='4a2390',e='331a66',f='1f1240',k='120b26',j='2a2340',J='3d3558',s='c9b8f2',S='e8deff',t='a98be0',m='ff4fd8',M='ffb0f0',n='d828b0',q='5cf2ff',Q='d4fcff',r='28b8dc',h='b05cff',H='e09cff',g='cfc4e6',G='8f82b0')
rgb=lambda c:tuple(int(P[c][i:i+2],16) for i in(0,2,4))+(255,)
im=Image.new('RGBA',(64,64),(0,0,0,0));rg=random.Random(9)
def put(x,y,rows,t=im):
    for j,r in enumerate(rows):
        for i,c in enumerate(r):
            if c!='.': t.putpixel((x+i,y+j),rgb(c))
def plates(lt,main,lo,line,dot,cuts):
    g=[[main]*16 for _ in range(16)]
    for x0,y0,x1,y1 in cuts:
        for y in range(y0,y1):
            for x in range(x0,x1):
                g[y][x]=line if y==y1-1 or x==x1-1 else lt if y==y0 or x==x0 else (lo if rg.random()<.12 else main)
        if x1-x0>4 and y1-y0>4: g[y0+1][x0+1]=dot
    return [''.join(r) for r in g]
put(0,0,plates('a','b','c','e','t',[(0,0,7,6),(7,0,16,4),(7,4,12,10),(12,4,16,10),(0,6,7,12),(0,12,10,16),(7,10,16,12),(10,12,16,16)]))
put(16,0,plates('d','e','f','k','c',[(0,0,10,5),(10,0,16,8),(0,5,5,12),(5,5,10,12),(10,8,16,16),(0,12,10,16)]))
put(32,0,['JJJJJJJJ','jjjjjjjj','kkkkkkkk','JjJjJjJj','jjjjjjjj','kkkkkkkk','JJJJJJJJ','kkkkkkkk'])
put(40,0,['mMMm','mMMm','mmmm','nmmn']);put(52,0,['qQQq','QQQQ','qQQq','rqqr'])
put(44,0,['tsst','atta','tssa','atta','tsst','btta','atab','btta','atta','baab','btab','baab','abba','bccb','bbcb','cbbc'])
put(48,0,['SgSg','gSgG','gGgS','GgGg']);put(56,0,['kkkkkkkk','kfffffjk','kfmmmmfk','kfffffjk','kfjffjfk','kfmmmmfk','kfffffjk','kkkkkkkk'])
g=[]
for y in range(32):     # hologram: pixel lattice with holes, solid bright rim
    r=''
    for x in range(8):
        c='.'
        if x in(0,7): c='h'
        elif y%8==0: c='h'
        elif (x+y)%4==0 or (x-y)%4==0: c='c' if y<18 else 'b'
        elif y%8 in(3,4) and rg.random()<.25: c='m'
        elif y<4: c='d'
        if y>=30: c='M' if y==31 else 'm'
        r+=c
    g.append(r)
put(0,16,g);im.save(A+'entity/nox.png')
I=['................','....kkkkkkkk....','...kaabbbbcck...','...kaffffffck...','...kfkkkkkkfk...','...kfmkkkkmfk...','...kfammmmbfk...','...kfqQqqQqfk...','...kfbaaaacfk...','...kfkbaackfk...','...kfkkbckkfk...','...kbffffffck...','...kbqbmmbqck...','...kbbbccccck...','....kkkkkkkk....','................']
o=Image.new('RGBA',(16,16),(0,0,0,0));put(0,0,I,o);o.putpixel((12,0),rgb('q'));o.putpixel((12,1),rgb('J'));o.save(A+'item/cyber_phone.png')
