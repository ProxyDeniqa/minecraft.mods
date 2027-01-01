"""python3 tools/mech_sheet14.py -> previews/mech2_1_3.png: робот для Края: ранец в полёте, торс из чешуи, чешуя."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
W=1920;C=36;im=Image.new('RGB',(W,1080+2*C),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=18): d.text((x+(w-d.textlength(l,font=font(s)))/2,y+6),l,font=font(s),fill=(226,230,244))
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/f14.png','2','960x540','dash,00040031:0,2B2E38,4A2390,D05CFF,56,6,9.5,-9,0,11.2,0,58','dash,00040031:0,2B2E38,4A2390,D05CFF,64,8,12,-9,0,11,1,58'],check=True,stderr=subprocess.DEVNULL);im.paste(Image.open('/tmp/f14.png').convert('RGB'),(0,0))
cap(0,540,960,'Ранец: полёт вперёд');cap(960,540,960,'Рывок в сторону на Z: урон не проходит')
N=dict(armor='2B2E38',trim='4A2390',neon='D05CFF');I=dict(armor='F2F4F8',trim='C05A20',neon='5CF2FF');y=540+C
V.sheet([dict(parts=(1,3,1,0,4),yaw=150,pitch=10,zoom=9.4,cy=27,**N),dict(parts=(1,3,1,0,4),yaw=325,pitch=14,zoom=9.4,cy=27,**N),dict(parts=(1,3,0,0,4),yaw=150,pitch=10,zoom=9.4,cy=27,**I)],'/tmp/s14.png',3,480,540,(46,42,66));im.paste(Image.open('/tmp/s14.png'),(0,y))
t=Image.open(V.R+'/mechforge/src/main/resources/assets/mechforge/textures/item/dragon_scale.png').resize((320,320),0);im.paste(t,(1520,y+110),t)
for i,l in enumerate(('Торс из чешуи и ранец','Сзади','Чешуя в обычных цветах','Чешуя: 5 штук за дракона')): cap(i*480,y+540,480,l,17)
im.save(V.R+'/previews/mech2_1_3.png');print(im.size)
