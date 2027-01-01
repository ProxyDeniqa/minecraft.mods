"""python3 tools/mech_sheet5.py -> previews/mech2_engine.png: движок 2.0 настоящими шейдерами (в игру ещё не подключён)."""
import subprocess,os;T=os.path.dirname(os.path.abspath(__file__))
from PIL import Image,ImageDraw,ImageFont
hx=lambda p,l:'%x:%d'%(sum(v<<4*i for i,v in enumerate(p)),sum((l-1)<<3*i for i in range(7)))
A=hx((0,1,0,0,1,1,1),4)+',7B3FD6,2B2E38,FF4FD8';B=hx((1,1,2,0,0,2,1),4)+',F2F4F8,2A62A8,5CF2FF';D=hx((2,2,2,2,0,3,2),4)+',C8323C,2B2E38,FFB52E';V=hx((0,1,1,1,3,3,2),5)+',2B2E38,4A2390,9A6BFF'
S=[(f'phys,{A},24,-20,7,20,0,5,0,62','Робот разлетается на детали'),(f'phys,{A},140,-17,10,17,0,1,0,62','Детали лежат по законам физики'),(f'fix,{A},178,-17,8,17,0,4,0,62','И слетаются обратно'),
   (f'hole,{V},60,-19,6,-3,0,6,8,68','Ядро Бездны: чёрная дыра'),(f'ice,{B},40,-22,8,20,0,3,0,62','Ядро Льда: ледяной век'),(f'storm,{B},33,-20,8,20,0,7,2,68','Ядро Грозы: молнии'),
   (f'sky,{A},48,-24,8,-6,2,9,13,70','Ядро Импульса: удар с орбиты'),(f'quake,{D},36,-20,9,4,2,2,12,66','Приём буров: сейсмоволна'),(f'hook,{A},34,-15,6,3,-1,4,8,64','Приём кулаков: гарпун на цепи')]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/e.png','3','640x360']+[a for a,_ in S],check=True,stderr=subprocess.DEVNULL)
F=Image.open('/tmp/e.png').convert('RGB');im=Image.new('RGB',(1920,3*394),(14,15,24));d=ImageDraw.Draw(im);f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',18)
for i,(_,l) in enumerate(S):
    x,y=i%3*640,i//3;im.paste(F.crop((x,y*360,x+640,y*360+360)),(x,y*394));d.text((x+(640-d.textlength(l,font=f))/2,y*394+365),l,font=f,fill=(226,230,244))
im.save(os.path.dirname(T)+'/previews/mech2_engine.png');print(im.size)
