"""python3 tools/mech_sheet10.py -> previews/mech2_stage4.png: титаны, логово, отрыв трофея, чужая деталь на роботе, трофейная сборка (настоящие модели, блоки по LairPlan и шейдеры мода; цвета блоков логова примерные)."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
pk=lambda p:sum(v<<4*i for i,v in enumerate(p));hx=lambda p,c,l=1:'%x:%d,%s'%(pk(p),V.levels(l),c)
sg=lambda v:v-(1<<32) if v>>31 else v # Java читает со знаком
def wild(p,l,tr,c): return sg(V.levels(l)|sum(1<<24+s for s in tr)),c   # уровни и какие слоты - трофеи
def ti(p,l,tr,c): return '%x:%d/%s'%(pk(p),wild(p,l,tr,c)[0],c.replace(',','/'))
IR='F2F4F8,C05A20,5CF2FF';VI='7B3FD6,2B2E38,FF4FD8';RU='9A8573,3E4A3A,FFB52E';RU2='A67E62,2B2E38,FF4646';RU3='8C8E78,5E3C28,B8FF4A'
C=lambda c:dict(zip(('armor','trim','neon'),c.split(',')))
W=1920;R0=430;CH=394;im=Image.new('RGB',(W,R0+3*CH+4),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=18): d.text((x+(w-d.textlength(l,font=font(s)))/2,y),l,font=font(s),fill=(226,230,244))
old=V.levels;V.levels=lambda v:v[0] if isinstance(v,tuple) else old(v)
D=[((0,2,0,0,1,1,1,1),3,(0,2,5),RU2,'Хозяин логова: 3 трофея'),((2,2,2,3,0,3,1,3),3,(2,3,5),RU3,'Хозяин логова'),((3,1,3,1,0,2,1,2),3,(0,2,3),RU,'Хозяин логова'),((1,0,4,1,0,1,0,0),1,(),RU,'Бродячий титан'),((3,1,1,0,2,0,0,4),2,(2,),RU2,'Бродячий, один трофей')]
G=[dict(parts=p,lv=(wild(p,l,t,c)[0],),yaw=148,pitch=9,zoom=4.5,cy=27,**C(c)) for p,l,t,c,_ in D]
V.sheet(G,'/tmp/t10.png',5,384,394,(104,140,186));im.paste(Image.open('/tmp/t10.png'),(0,0))
for i,x in enumerate(D): cap(i*384,400,384,x[4],16)
A,B,E=[ti(*D[i][:4]) for i in(0,1,2)];ME=hx((1,1,0,0,0,0,0,0),IR,2);p1=(1,1,0,0,0,1,1,0);M2=hx(p1,IR,2)
S=[(f"lair,1,{IR},40,24,27,-21,0,5.5,0,48,seed=5,t={A},d=0,a=спит,solo=1",'Логово: свалка в кратере, титан спит'),(f"lair,1,{IR},40,4,9.5,-10,-1,8.5,2,72,seed=8,t={B},d=0,a=покой,solo=1",'Подошёл на 17 блоков - проснулся'),(f"duel,{hx((1,1,1,0,0,0,1,0),IR,3)},27,11,4.2,.5,-.5,3.3,4.2,52,t={A},d=8.2",'Титан бьёт сам, без пилота'),
(f"duel,{M2},30,12,4.6,-1.5,-.5,3.2,5,52,t={E},d=9,off=2",'Оторвал титану руку: это трофей'),(f"duel,{M2},40,6,4.2,8.6,0,3.3,0,50,g=1/{E},a=покой",'Поднял - поставил себе, прямо в бою'),(f"duel,{hx(p1,VI,2)},40,6,4.2,8.6,0,3.3,0,50,g=1/{E},g=2/{A},g=0/{B},a=покой",'Детали с трёх титанов сразу'),
(f"duel,{hx((3,1,2,0,0,0,0,0),VI,2)},19,-6,4.2,8,0,3.2,.5,52,g=1/{A},a=покой",'Руки разные: каждая бьёт по-своему'),(f"duel,{pk((0,2,3,0,1,1,1,1)):x}:{sg(old(3)|sum(1<<24+s for s in(0,2,4,5,7)))},{VI},40,7.5,5.4,10.5,0,3.8,0,52",'После ангара: трофеи навсегда, золотая оправа'),(f"duel,{M2},36,11,5,-1.5,-.5,2.4,5.5,52,t={B},d=9,off=9",'Без ног и головы титан ползёт')]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/s10.png','3','640x360']+[a for a,_ in S],check=True,stderr=None if '-v' in sys.argv else subprocess.DEVNULL);K=Image.open('/tmp/s10.png').convert('RGB')
for i,(_,l) in enumerate(S):
    x,y=i%3*640,i//3;im.paste(K.crop((x,y*360,x+640,y*360+360)),(x,R0+y*CH));cap(x,R0+y*CH+365,640,l)
os.makedirs(V.R+'/previews',exist_ok=True);im.save(V.R+'/previews/mech2_stage4.png');print(im.size)
