"""python3 tools/mech_sheet6.py -> previews/mech2_stage1.png: ядра, 5 ультимейтов, 9 приёмов (настоящие шейдеры, поза и модели мода), меню с подсказкой."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T)
import view_mech as V,mech_menu as Me;from PIL import Image,ImageDraw,ImageFont
os.environ['LC_ALL']='C.UTF-8';V.compile()
font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
hx=lambda p,c,l=3:'%x:%d,%s'%(sum(v<<4*i for i,v in enumerate(p)),V.levels(l),c)
A=hx((1,1,0,0,0,0,1,0),'7B3FD6,2B2E38,FF4FD8');F=hx((0,2,0,0,0,0,2,1),'2B2E38,8E2430,FF4646');I=hx((1,1,2,0,0,0,1,2),'F2F4F8,2A62A8,5CF2FF');S=hx((2,0,1,1,0,3,0,3),'3450B8,2B2E38,FFE94A')
B=hx((0,1,1,0,0,0,2,4),'AEB6C2,4A2390,9A6BFF');K=hx((0,2,2,2,0,0,2,1),'E8742C,2B2E38,FFB52E');Q=hx((0,0,1,1,0,2,0,3),'2F9E5B,2B2E38,B8FF4A');P=hx((1,1,1,0,0,0,1,2),'F2F4F8,2A62A8,5CF2FF')
S6=[(f's_orbit,{A},52,-19,7,-9,1,7,12,68','4 · Импульс: орбитальный удар'),(f's_meteors,{F},48,-20,8,-5,0,7,10,66','4 · Пламя: метеоритный дождь'),(f's_ice_age,{I},34,-21,9,17,0,3,0,62','4 · Лёд: ледяной век'),
 (f's_tempest,{S},40,-19,8,19,0,8,1,66','4 · Гроза: 14 молний'),(f's_black_hole,{B},62,-15,6,0,1,5.5,13,66','4 · Бездна: чёрная дыра'),(f's_harpoon,{A},26,-13,6,3,0,3.6,7,64','1 · Кулаки: гарпун на цепи'),
 (f's_dash,{P},20,-13,6,6,0,4,11,64','1 · Клинки: рывок-рассечение'),(f's_quake,{K},36,-17,8,2,1,2.5,8,64','1 · Буры: сейсмоволна'),(f's_leap,{A},37,-19,8,30,0,8,14,64','2 · Две ноги: метеорный прыжок'),
 (f's_pounce,{Q},24,-14,5,15,0,3.5,8,62','2 · Четыре лапы: бросок хищника'),(f's_siege,{K},22,-10,6,12,0,3.5,0,60','2 · Гусеницы: осада на упорах'),(f's_phantom,{S},24,-9,6,12,0,4.4,0,60','3 · Лёгкий торс: фантом, виден только неон'),
 (f's_shield,{I},33,-15,7,17,0,4.5,1,62','3 · Средний торс: щит'),(f's_rockets,{K},34,-20,8,-3,1,6,9,68','3 · Танк: 8 ракет')]
W=1920;TOP=470;CH=394;im=Image.new('RGB',(W,TOP+5*CH+6),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=18,c=(226,230,244)): d.text((x+(w-d.textlength(l,font=font(s)))/2,y),l,font=font(s),fill=c)
C=dict(armor='5C6472',trim='2B2E38',neon='FF4FD8')
V.sheet([dict(parts=(1,1,0,0,0,0,1,k),lv=3,yaw=148,pitch=11,zoom=6.4,cy=27,pose=dict(charge=1),**C) for k in range(5)],'/tmp/top.png',5,384,430,(24,26,42));im.paste(Image.open('/tmp/top.png'),(0,0))
for k,l in enumerate(('Импульс: возвращает энергию','Пламя: поджигает','Лёд: 5-й удар морозит','Гроза: ток скачет','Бездна: тянет и чинит')): cap(k*384,438,384,l,17)
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/s6.png','3','640x360']+[a for a,_ in S6],check=True,stderr=subprocess.DEVNULL);G=Image.open('/tmp/s6.png').convert('RGB')
for i,(_,l) in enumerate(S6):
    x,y=i%3*640,i//3;im.paste(G.crop((x,y*360,x+640,y*360+360)),(x,TOP+y*CH));cap(x,TOP+y*CH+365,640,l)
Me.menu(480,270,3,'/tmp/m6.png',(1,1,0,0,0,0,1,4),(1,1,0,0),('7B3FD6','2B2E38','FF4FD8'),lv=2,mouse=(82,200));im.paste(Image.open('/tmp/m6.png').convert('RGB').resize((640,360)),(1280,TOP+4*CH));cap(1280,TOP+4*CH+365,640,'Ангар: слот ядра и подсказка (макет)')
os.makedirs(V.R+'/previews',exist_ok=True);im.save(V.R+'/previews/mech2_stage1.png');print(im.size)
