import os;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from PIL import Image
B=ROOT+'/seraphwings/src/main/resources/assets/seraphwings/textures/'
# warm light, cool shadow: white, pearl, lavender shades, champagne, gold
P={'w':'ffffff','p':'f7f5fb','c':'dfe1f3','v':'bfc4e4','h':'fdf3d8','g':'fbe3a4','G':'f6cb6c','D':'ecb14a'}
rgb=lambda c:tuple(int(P[c][i:i+2],16) for i in(0,2,4))+(255,)
im=Image.new('RGBA',(64,64),(0,0,0,0))
def put(x,y,rows):
    for j,r in enumerate(rows):
        for i,c in enumerate(r): im.putpixel((x+i,y+j),rgb(c))
# long feathers 4x24; three amounts of gold (body side -> wing tip)
base=['cvvc','cvvc','ccvc','cpcc','cpcc','cppc']
body=['cwpw','cwpw','cwwp','cwpw','cwpw','cwwp']
W=['cwpw','cwpw','cwwp']
G=[W*3+['cwpp','chhp','hhhh'],
   W*2+['cwpw','cwpp','chpp','hhph','hggh','gggg'],
   W+['cwpw','cwpp','chpp','hhph','hhgh','hggh','gGgg','GGGG','GDDG']]
for v,t in enumerate(G): put(v*4,0,base+body+t)
# medium feathers 4x10 and small ones 4x8
put(12,0,['vccv','cccc','cppc','pwpw','wwpw','wwpw','wwww','wwww','pwwp','cppc'])
put(16,0,['cppc','pwwp','wwpw','wwpw','wwww','wwww','wwww','pwwp'])
put(20,0,['wwpwwwpw','wpwwwwww','wwwwpwwp','pwwwwwww','wwwpwwpw','wpwwwwww','wwwwwpww','pwwwwwwp'])
im.save(B+'entity/wings.png')
I=['................', '.vv..........vv.', 'vwwv........vwwv', 'vwwwv......vwwwv', 'vpwwwv....vwwwpv', '.vpwwwv..vwwwpv.', 'Ghwpwwv..vwwpwhG', 'Gghwpww..wwpwhgG', '.Gghwpw..wpwhgG.', '.Ggghwp..pwhggG.', '..Ggghw..whggG..', '..DGggh..hggGD..', '...DGgg..ggGD...', '....DGg..gGD....', '.....DD..DD.....', '................']
o=Image.new('RGBA',(16,16),(0,0,0,0))
for y,r in enumerate(I):
    for x,c in enumerate(r):
        if c!='.':o.putpixel((x,y),rgb(c))

