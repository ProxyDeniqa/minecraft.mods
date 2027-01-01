"""python3 tools/textures/scale.py - иконка чешуи дракона Края."""
import os
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ART=["................",".......kk.......","......kddk......",".....kdlldk.....","....kdlhddmk....","...kdlhddddmk...","..kdlhddddddmk..","..kdlddddmddmk..","..kdldddmddmmk..","..kdddddddmmpk..","...kddmddmmpk...","...kdddmmmppk...","....kdmmmppk....",".....kmmppk.....","......kppk......",".......kk......."]
P=dict(k=(18,13,26),d=(52,42,70),l=(84,70,110),h=(134,114,166),m=(92,48,136),p=(168,88,222))
im=Image.new("RGBA",(16,16));[im.putpixel((x,y),P[c]+(255,)) for y,r in enumerate(ART) for x,c in enumerate(r) if c!="."];im.save(R+"/mechforge/src/main/resources/assets/mechforge/textures/item/dragon_scale.png")
