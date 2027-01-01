"""python3 tools/mech_sheet9.py -> previews/mech2_stage3.png: Ворон, Пушки, Клешни, Паук: уровни 1, 3, 5 и всё в деле (настоящие шейдеры и модели мода)."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
hx=lambda p,c,l=3:'%x:%d,%s'%(sum(v<<4*i for i,v in enumerate(p)),V.levels(l),c)
IR='F2F4F8,C05A20,5CF2FF';VI='7B3FD6,2B2E38,FF4FD8';GR='2F9E5B,2B2E38,B8FF4A';RE='C8323C,2B2E38,FFB52E'
W=1920;R0=470;CH=394;im=Image.new('RGB',(W,R0+3*CH+4),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=18): d.text((x+(w-d.textlength(l,font=font(s)))/2,y),l,font=font(s),fill=(226,230,244))
top=[];C=lambda c:dict(zip(('armor','trim','neon'),c.split(',')))
A=dict(raise0=80,bend0=4,out0=4,raise1=24,bend1=58);G=dict(raise0=70,bend0=22,out0=30,grip=.1,raise1=30,bend1=60)
top+=[dict(parts=(3,1,3,3,0,0,1,0),lv=l,yaw=140,pitch=10,zoom=4.7,cy=24,pose=A,**C(IR)) for l in(1,3,5)]
top+=[dict(parts=(3,0,4,0,0,0,1,4),lv=l,yaw=146,pitch=8,zoom=4.7,cy=26,pose=G,**C(VI)) for l in(1,3,5)]
V.sheet(top,'/tmp/t9.png',6,320,430,(104,140,186));im.paste(Image.open('/tmp/t9.png'),(0,0))
for i,l in enumerate(('Ворон, пушки, паук: ур. 1','уровень 3','уровень 5','Ворон, клешни: ур. 1','уровень 3','уровень 5')): cap(i*320,438,320,l,15)
S=[(f"scream,{hx((3,1,0,0,0,0,1,0),IR)},28,-13,6.4,5,0,3.2,9,66",'ПКМ · Ворон: крик отбрасывает и глушит'),(f"shoot,{hx((3,1,3,0,0,0,1,0),IR)},29,-12,6,1,0,3.4,8,64",'ЛКМ · Пушки: плазма на 40 блоков'),(f"claws,{hx((3,0,4,0,0,0,1,1),RE)},65,-7,4.6,9,0,3.4,2.6,56",'ЛКМ · Клешни: каждый удар сильнее'),
(f"climb,{hx((3,1,4,3,0,0,1,3),IR)},38,-11,9,-4,0,11,0,54",'Паук: лезет по стенам'),(f"s_volley,{hx((2,1,3,3,0,0,1,0),RE)},20,-13,8,-3,0,3,9,66",'1 · Пушки: залп, 6 зарядов веером'),(f"s_grab,{hx((3,1,4,0,0,0,1,2),VI)},29,-10,5,8,0,5,1.4,62",'1 · Клешни: захват и бросок'),
(f"s_web,{hx((3,1,3,3,0,0,1,3),IR)},20,-15,6,3,0,3.6,4,58",'2 · Паук: брюшко стреляет паутиной'),(f"s_web,{hx((3,1,3,3,0,0,1,3),GR)},48,-9,9,3,.5,0,13,64",'2 · Паутина: враги вязнут 7 секунд'),(f"tear9,{hx((3,1,4,3,0,0,1,1),RE)},70,-8,5,12,0,1.4,-1,60",'Новые детали тоже отрываются')]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/s9.png','3','640x360']+[a for a,_ in S],check=True,stderr=None if '-v' in sys.argv else subprocess.DEVNULL);F=Image.open('/tmp/s9.png').convert('RGB')
for i,(_,l) in enumerate(S):
    x,y=i%3*640,i//3;im.paste(F.crop((x,y*360,x+640,y*360+360)),(x,R0+y*CH));cap(x,R0+y*CH+365,640,l)
im.save(V.R+'/previews/mech2_stage3.png');print(im.size)
