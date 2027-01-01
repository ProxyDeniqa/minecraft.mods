import os;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from PIL import Image
import os
B=ROOT+'/seraphwings/src/main/resources/assets/seraphwings/textures/'
P=dict(w='fffdf2',h='fff0b8',g='ffd864',G='f2b43e', k='17121d',K='2a2030',b='43313f',B='66495a', e='d8432a',o='ff7a34',y='ffc06a', r='5e1022',R='8a1a2e',q='3d0a18',
 s='d9b77a',S='a8844a',l='7ddc7a',v='bfb6ff',V='8f7bf0',d='4a1020',m='7b1c30',n='c9cf9a',N='8d9a5c',t='6b4a2c')
rgb=lambda c:tuple(int(P[c][i:i+2],16) for i in(0,2,4))+(255,)
im=Image.new('RGBA',(64,64),(0,0,0,0))
def put(x,y,rows):
    for j,r in enumerate(rows):
        for i,c in enumerate(r): im.putpixel((x+i,y+j),rgb(c))
put(0,0,['hgwh','gghg','ghgg','GgGg']);put(4,0,['wwhw','whww','wwwh','hwww'])
put(8,0,['KbBK','kKbk','KbbK','kKKk','KbBK','kKbk','kbbK','kKKk','bebe','eoeo','oyyo','yyyy'])
put(12,0,['qrRr','qqrq','rRRr','qrrq','qrRr','qqrq','rRRr','qrrq','rRRr','rRRr','eRRe','ReeR','eooe','oooo','oyyo','yyyy'])
im.save(B+'entity/race.png')
def icon(n,I):
    o=Image.new('RGBA',(16,16),(0,0,0,0))
    for y,r in enumerate(I):
        for x,c in enumerate(r):
            if c!='.':o.putpixel((x,y),rgb(c))
    o.save(B+f'item/{n}.png')
icon('angel_seed',['................','......GGGG......','.....G....G.....','......GGGG......','................','.......hh.......','......hwwh......','.....hwwwwh.....','.....gwwwhg.....','....ghwwwhgG....','....gwwwhhgG....','....ghwwhggG....','.....ghhggG.....','......gGGG......','................','................'])
icon('devil_seed',['................','....y......y....','....e......e....','....be....eb....','.....bk..kb.....','......kddk......','.....kdmmdk.....','.....dmeomd.....','....kdmoymdk....','....kmmeoemk....','....kdmmemdk....','....kddmmddk....','.....kdmmdk.....','......kkkk......','................','................'])
icon('mortal_seed',['................','................','........ll......','.......lNl......','.......N........','......tt........','.....tnnt.......','....tnnnnt......','....tnnnNt......','...tnnnnNNt.....','...tnnnNNSt.....','...tnnNNNSt.....','....tNNNSt......','.....tttt.......','................','................'])
