"""python3 tools/mech_sheet13.py -> previews/mech2_1_2.png: пиксели было и стало, окраска, магниты, подводный набор, музыка в кабине, три фазы титана."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
W=1920;rows=(500,400,540,440);C=36;im=Image.new('RGB',(W,sum(rows)+C*4),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=19): d.text((x+(w-d.textlength(l,font=font(s)))/2,y+6),l,font=font(s),fill=(226,230,244))
I=dict(armor='F2F4F8',trim='C05A20',neon='5CF2FF');BG=(61,69,97)
def put(shots,x,y,w,h,bg=BG): V.sheet(shots,'/tmp/s13.png',len(shots),w,h,bg);im.paste(Image.open('/tmp/s13.png'),(x,y))
y=0;im.paste(Image.open(V.R+'/previews/pixels_before.png'),(0,y));put([dict(parts=(1,1,0,0),yaw=148,pitch=10,zoom=18,cy=44,**I)],960,y,960,500);y+=500
cap(0,y,960,'Самые первые: 8 пикселей на блок');cap(960,y,960,'Сейчас: 16 на блок');y+=C
D=[('9BC53D','2B2E38','5CF2FF','Лаймовый'),('E8742C','2B2E38','5CF2FF','Оранжевый'),('3E8FE0','F2F4F8','5CF2FF','Голубой, вставки белым'),('E86AAE','4A2390','5CF2FF','Розовый, вставки фиолетовым')]
put([dict(parts=(1,1,0,0),yaw=150,pitch=10,zoom=7.2,cy=27,armor=a,trim=t,neon=n) for a,t,n,_ in D],0,y,480,400);y+=400
for i,q in enumerate(D): cap(i*480,y,480,'Краситель: '+q[3],17)
y+=C
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/f13.png','1','960x540','s_hurl,00000511:0,F2F4F8,C05A20,5CF2FF,26,5.5,4.6,-10,0,5,3,58'],check=True,stderr=subprocess.DEVNULL);im.paste(Image.open('/tmp/f13.png').convert('RGB'),(0,y))
put([dict(parts=(1,1,0,0),yaw=322,pitch=14,zoom=11,cy=29,pose=dict(marine=1,screw=20,raise0=26,raise1=20),**I),dict(parts=(1,1,0,0),yaw=196,pitch=12,zoom=11,cy=33,pose=dict(marine=1),**I)],960,y,480,540,(24,66,104));y+=540
cap(0,y,960,'Магниты: вырвали блоки из земли, сейчас швырнут');cap(960,y,960,'Подводный набор: два винта, гарпун на плече, сонар кораблей');y+=C
B=dict(armor='9A8573',trim='5E3C28',lv=3,yaw=150,pitch=9,zoom=6.4,cy=30)
put([dict(parts=(0,2,0,0,2,1,1,1),neon='FF4646',**B),dict(parts=(0,2,0,0,2,1,1,1),neon='FF7A30',pose=dict(fury=.5,gone=112,lean=8,raise0=60,raise1=30),**B),dict(parts=(0,2,0,0,2,1,1,1),neon='FFE3B0',pose=dict(fury=1,gone=116,charge=1,lean=-6,raise0=70),**B)],0,y,480,440)
put([dict(parts=(1,1,0,0),inside=1,at=(0,22+3+12.96,0),yaw=16,pitch=30,fov=62,pose=dict(music=1,time=13),**I)],1440,y,480,440,(120,160,205));y+=440
for i,l in enumerate(('Титан, фаза 1','Фаза 2: сбросил крылья и хвост','Фаза 3: без руки, ядро раскрыто','Кабина: пластинка крутится')): cap(i*480,y,480,l,17)
im.save(V.R+'/previews/mech2_1_2.png');print(im.size)
