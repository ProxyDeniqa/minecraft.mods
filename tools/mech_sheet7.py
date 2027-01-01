"""python3 tools/mech_sheet7.py -> previews/mech2_stage1_5.png: ванильный вид, рост рядом с игроком, кабина изнутри, меню."""
import sys,os,subprocess;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T)
import view_mech as V,mech_menu as Me;from PIL import Image,ImageDraw,ImageFont
os.environ['LC_ALL']='C.UTF-8';V.compile();font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',18)
im=Image.new('RGB',(1920,1010),(30,34,46));d=ImageDraw.Draw(im)
def cap(x,y,w,l): d.text((x+(w-d.textlength(l,font=font))/2,y),l,font=font,fill=(226,230,244))
Z=6.2;B=dict(yaw=148,pitch=8,zoom=Z,cy=27)
V.sheet([dict(parts=(1,0,0,0,0,0,0,0),armor='F2F4F8',trim='C05A20',neon='5CF2FF',**B),dict(parts=(2,1,1,1,0,2,1,3),lv=3,armor='AEB6C2',trim='C05A20',neon='FFE94A',**B),
 dict(parts=(0,2,2,2,0,0,2,1),lv=5,armor='5C6472',trim='D9A441',neon='FF7A30',**B),dict(parts=(1,1,0,0,2,1,1,4),lv=2,armor='7B3FD6',trim='2B2E38',neon='FF4FD8',**{**B,'zoom':5})],'/tmp/t.png',4,480,470,(104,140,186));im.paste(Image.open('/tmp/t.png'),(0,0))
# игрок ростом 1.8 блока: 1 блок = 8 пикселей модели
x,y=30,int(235+27*Z);h=1.8*8*Z;d.rectangle((x,y-h,x+h*.28,y),fill=(70,110,170));d.rectangle((x+1,y-h,x+h*.27,y-h*.75),fill=(190,140,105));d.text((x-8,y+6),'игрок',font=font,fill=(255,255,255))
for k,l in enumerate(('Новый игрок: железо и медь','Циклоп, лапы, гроза','Дракон, танк, 5 уровень','Твоя фиолетовая, крылья')): cap(k*480,474,480,l)
W=22+3+1.62*8
V.sheet([dict(parts=(1,1,0,0),inside=1,at=(0,W,0),fov=80,yaw=0,pitch=14,armor='F2F4F8',trim='C05A20',neon='5CF2FF',pose=dict(raise0=75,raise1=75,bend0=20,bend1=20))],'/tmp/i.png',1,850,478,(104,140,186));im.paste(Image.open('/tmp/i.png'),(20,502));cap(20,983,850,'Вид из кабины')
Me.menu(480,270,3,'/tmp/m.png',(1,1,0,0,0,0,1,1),(1,0,0,0),('F2F4F8','C05A20','5CF2FF'),lv=2);im.paste(Image.open('/tmp/m.png').convert('RGB').resize((850,478),Image.LANCZOS),(1050,502));cap(1050,983,850,'Ангар: цвета верстака, ячейки с ценой (макет)')
os.makedirs(V.R+'/previews',exist_ok=True);im.save(V.R+'/previews/mech2_stage1_5.png')
