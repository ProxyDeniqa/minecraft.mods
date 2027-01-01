"""python3 tools/mech_sheet8.py -> previews/mech2_stage2.png: робот ломается по частям, настоящими шейдерами мода."""
import subprocess,os;T=os.path.dirname(os.path.abspath(__file__));os.environ['LC_ALL']='C.UTF-8'
from PIL import Image,ImageDraw,ImageFont
hx=lambda p,l:'%x:%d'%(sum(v<<4*i for i,v in enumerate(p)),sum((l-1)<<3*i for i in range(8)))
A=hx((0,1,0,0,1,1,1,0),3)+',7B3FD6,2B2E38,FF4FD8';B=hx((1,1,1,0,3,2,1,2),3)+',F2F4F8,2A62A8,5CF2FF';D=hx((2,2,2,2,0,0,2,1),3)+',C8323C,2B2E38,FFB52E'
S=[(f'tear4,{B},17,5,5,11,1.5,3.4,0,58','Удар в левую руку: деталь отлетает'),(f'tear1,{A},24,-4,6,12,0,4.6,-1,58','Без головы: нет луча и радара'),(f'tear8,{A},62,-7,4,11,0,2.2,1,54','Без ног робот ползёт на руках'),
   (f'tear48,{B},58,9,8,-12,0,2,-1,66','Крылья лежат, полёта нет'),(f'weld4,{B},88,7,6,12,2,2.6,-1,62','Клавиша G: деталь летит обратно'),(f'tear15,{D},80,-9,7,12,-1,1.2,-3,64','Всё оторвано, но робот ещё жив')]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/e.png','3','640x360']+[a for a,_ in S],check=True)
F=Image.open('/tmp/e.png').convert('RGB');im=Image.new('RGB',(1920,2*394),(14,15,24));d=ImageDraw.Draw(im);f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',18)
for i,(_,l) in enumerate(S):
    x,y=i%3*640,i//3;im.paste(F.crop((x,y*360,x+640,y*360+360)),(x,y*394));d.text((x+(640-d.textlength(l,font=f))/2,y*394+365),l,font=f,fill=(226,230,244))
im.save(os.path.dirname(T)+'/previews/mech2_stage2.png');print(im.size)
