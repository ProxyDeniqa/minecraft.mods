"""python3 tools/mech_sheet2.py -> previews/mech_stage2.png: крылья, хвосты, моторы, оружие головы (настоящие шейдеры), меню."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T)
src=open(T+'/mech_sheet.py').read();exec(src[:src.index("W=1920;im=")].replace("(0,2,1,0),(1,1,0,0),('7B3FD6'","(0,1,0,0,1,1,2),(1,1,0,0),('7B3FD6'"))
subprocess.run(['javac','-nowarn','-cp',V.C,'-d',V.C,V.J+'client/MechMotion.java',V.T+'/view/MotionDump.java'],check=True,stderr=subprocess.DEVNULL)
hx=lambda p:'%x'%sum(v<<4*i for i,v in enumerate(p))
def moved(parts,what,tick):
    o=subprocess.run(['java','-cp',V.C,'com.proxydeniqa.mechforge.client.MotionDump',str(int(hx(parts),16)),what,str(tick)],capture_output=True,text=True).stdout.strip();return dict(x.split('=') for x in o.split())
W=1920;H1=430;im=Image.new('RGB',(W,H1+30+780+560),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=17): d.text((x+(w-d.textlength(l,font=font(s)))/2,y),l,font=font(s),fill=(226,230,244))
A=[((1,1,0,0,1,1,1),'7B3FD6','2B2E38','FF4FD8','fly',52,140,8,'Планер · булава · турбина'),((0,2,2,2,2,1,2),'C8323C','2B2E38','FFB52E','fly',58,150,10,'Турбины · булава · реактор'),((2,0,1,1,3,2,1),'F2F4F8','2A62A8','5CF2FF','fly',50,145,8,'Плазма · секира · турбина'),((1,1,0,0,1,3,2),'AEB6C2','26357E','5A78FF','idle',90,-32,14,'Сложенные крылья · жало · реактор')]
for i,(p,a,t,n,w,k,y,pi,l) in enumerate(A):
    c=cell(dict(parts=p,armor=a,trim=t,neon=n,pose=moved(p,w,k),yaw=y,pitch=pi,zoom=4.1,cy=30),480,H1,False);im.paste(c,(i*480,0));cap(i*480,H1+5,480,l)
F6=[('beam,'+hx((0,1,0,0,0,1,2))+',C8323C,2B2E38,FFB52E,24,-11,7,10,0,7,4,58','Дракон: зарядка и выстрел'),('beam,'+hx((0,1,0,0,0,1,2))+',C8323C,2B2E38,FFB52E,176,-16,8,4,1,6.4,12,62','Луч разгорается и прожигает гору'),('laser,'+hx((2,0,2,0,2,0,2))+',F2F4F8,2A62A8,5CF2FF,60,-16,8,4,1,6.4,12,62','Циклоп: тонкий дальний лазер'),
('shock,'+hx((1,1,0,0,1,0,1))+',7B3FD6,2B2E38,FF4FD8,37,-17,9,17,0,5,0,60','Рыцарь: удар разряда'),('shock,'+hx((1,1,0,0,1,0,1))+',7B3FD6,2B2E38,FF4FD8,70,-19,10,19,0,6,0,60','Купол тока держит врагов'),('sting,'+hx((1,1,0,0,0,3,0))+',2F9E5B,2B2E38,B8FF4A,22,-13,7,13,0,5.6,4,58','Жало бьёт через голову')]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/f6.png','3','640x360']+[a for a,_ in F6],check=True)
g=Image.open('/tmp/f6.png').convert('RGB');y0=H1+30
for i,(_,l) in enumerate(F6): x,y=i%3*640,i//3*390;im.paste(g.crop((x,i//3*360,x+640,i//3*360+360)),(x,y0+y));cap(x,y0+y+364,640,l)
y0+=780;im.paste(Image.open('/tmp/m1.png').convert('RGB'),(0,y0));cap(0,y0+538,960,'Меню ангара: 7 слотов (макет, шрифт в игре другой)',15)
for i,(p,w,k,y,l) in enumerate([((0,2,0,0,0,1,1),'tail',27,-120,'Булава: замах перед ударом по кругу'),((2,1,0,1,0,0,2),'idle',60,-25,'Мотор: реактор')]):
    c=cell(dict(parts=p,armor='2B2E38' if i else 'E8742C',trim='8E2430' if i else '2B2E38',neon='FF4646' if i else '5CF2FF',pose=moved(p,w,k),yaw=y,pitch=20 if not i else 10,zoom=5.6,cy=26),480,530,False);im.paste(c,(960+i*480,y0));cap(960+i*480,y0+536,480,l)
im.save(V.R+'/previews/mech_stage2.png');print(im.size)
