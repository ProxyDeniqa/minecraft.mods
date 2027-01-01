"""python3 tools/mech_sheet11.py -> previews/mech2_stage6.png: ноги по земле (было и стало) и лёгкая графика рядом с полной. Рельеф: hill=up|side|bumps|edge, flat=1 - как раньше; light=1 и номера кадров в LIGHT - лёгкая графика."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
from PIL import Image,ImageDraw,ImageFont;R=os.path.dirname(T)
font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
IR='F2F4F8,C05A20,5CF2FF';VI='7B3FD6,2B2E38,FF4FD8';RE='C8323C,2B2E38,FFB52E'
hx=lambda p:'%x:0'%sum(v<<4*i for i,v in enumerate(p))
def two(a): return [a+',flat=1',a]
S=[];L=[]
def add(shots,names):
    S.extend(shots);L.extend(names)
W=[(f"idle,{hx((1,1,0,1,0,0,0,1))},{IR},30,-3.5,7.4,8.8,0,6.6,0,52,hill=side",'Четыре лапы'),(f"idle,{hx((1,1,0,0,0,0,0,1))},{IR},30,1.5,5,8.2,0,4.9,0,52,hill=edge",'Две ноги на краю'),
(f"idle,{hx((1,1,0,2,0,0,0,1))},{RE},30,-3,7.4,8.8,0,6.6,0,52,hill=side",'Гусеницы'),(f"idle,{hx((3,1,4,3,0,0,1,1))},{VI},30,-3.5,7.4,9.2,0,6.4,0,52,hill=side",'Паук')]
for a,n in W: add(two(a),[n+': было',n+': стало'])
E=[(f"beam,{hx((0,1,0,1,0,0,0,0))},{VI},150,-13,8,-3,0,5,14,64",'Луч дракона'),(f"s_orbit,{hx((1,1,0,0,0,0,0,0))},{IR},60,-14,9,-8,0,7,16,70",'Орбитальный удар'),(f"s_meteors,{hx((1,2,1,0,0,0,0,1))},{RE},48,-14,9,-6,0,5,14,70",'Метеориты'),(f"s_tempest,{hx((3,1,0,1,0,0,0,3))},{IR},48,-14,9,-4,0,5,12,70",'Гроза')]
k=len(S);add([a for a,_ in E],[n+', полная' for _,n in E]);add([a+',light=1' for a,_ in E],[n+', лёгкая' for _,n in E])
env=dict(os.environ,LIGHT=','.join(str(k+4+i) for i in range(4)))
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/s11.png','4','480x320']+S,check=True,env=env,stderr=None if '-v' in sys.argv else subprocess.DEVNULL);F=Image.open('/tmp/s11.png').convert('RGB')
im=Image.new('RGB',(1920,4*352),(14,15,24));d=ImageDraw.Draw(im)
for i,l in enumerate(L):
    x,y=i%4*480,i//4;im.paste(F.crop((x,y*320,x+480,y*320+320)),(x,y*352));d.text((x+(480-d.textlength(l,font=font(16)))/2,y*352+326),l,font=font(16),fill=(226,230,244))
im.save(R+'/previews/mech2_stage6.png');print(im.size)
