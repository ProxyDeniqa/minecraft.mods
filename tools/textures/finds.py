"""Чертёж и обломок: плоские предметы 16 на 16, как ванильные. python3 tools/textures/finds.py"""
import os,json
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))));A=R+'/mechforge/src/main/resources/assets/mechforge/'
def draw(name,rows,pal):
    im=Image.new('RGBA',(16,16),(0,0,0,0))
    assert len(rows)==16 and all(len(r)==16 for r in rows),name
    for y,r in enumerate(rows):
        for x,c in enumerate(r):
            if c!='.': im.putpixel((x,y),pal[c]+(255,))
    im.save(A+f'textures/item/{name}.png');json.dump({'parent':'minecraft:item/generated','textures':{'layer0':'mechforge:item/'+name}},open(A+f'models/item/{name}.json','w'),indent=2)
# старая бумага, на ней синим робот, углы завернулись
draw('blueprint',['................','..ddddddddddd...','.dppppppppppLd..','.dpppbbbpppppd..','.dpppbwbpppppd..','..dppbbbppppsd..','..dpbbbbbpppsd..','..dpbpbpbppsd...','..dpbpbpbppsd...','..dppbbbpppsd...','.dpppbpbpppppd..','.dpppbpbpprrpd..','.dppbbpbbprrpd..','.dLpppppppppsd..','..ddddddddddd...','................'],
 dict(d=(96,72,44),p=(214,190,142),L=(236,218,176),s=(178,150,102),b=(52,92,150),w=(120,190,230),r=(170,60,44)))
# гнутая пластина с зеленью и болтами
draw('scrap',['................','.........ddd....','.......ddccod...','.....ddccccod...','...ddcchccgod...','..dcchcccggod...','..dchccbcggod...','..dcccccccod....','.dcccgccccod....','.dccggccbood....','.doggccooddi....','..dogcoodd.ii...','..dooood....i...','...dddd.........','................','................'],
 dict(d=(74,42,30),c=(190,104,72),h=(226,142,104),o=(142,74,50),g=(96,164,136),b=(64,64,72),i=(150,156,166)))
