"""python3 tools/textures/marine.py - иконка подводного набора: винт в медном кольце и гарпун."""
import os
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ART=['................', '............www.', '...cccccc..wssw.', '..cCCCCCCcwsswb.', '.cCdddddwsswCc..', 'cCddtddwsswdCcb.', 'cCdttdwssbddCCc.', 'cCddtwsbbttdCCcb', 'cCdddsbottttCCcb', 'cCdtttobbtddCCcb', 'cCttttbsddddCCcb', '.cCdtbsddtdCCcb.', '..cCsbddttdCccb.', '...sbCCCCCCccb..', '..kb.ccccccbb...', '..k...bbbbb.....']
P={'w': (236, 240, 246), 's': (168, 174, 186), 'b': (58, 34, 26), 'c': (150, 76, 40), 'C': (216, 128, 78), 'd': (34, 36, 48), 't': (232, 154, 98), 'o': (92, 242, 255), 'k': (98, 70, 44)}
im=Image.new('RGBA',(16,16));[im.putpixel((x,y),P[c]+(255,)) for y,r in enumerate(ART) for x,c in enumerate(r) if c!='.'];im.save(R+'/mechforge/src/main/resources/assets/mechforge/textures/item/marine_kit.png')
