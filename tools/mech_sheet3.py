"""python3 tools/mech_sheet3.py -> previews/mech_stage3.png: уровни деталей 1-5, чипы, меню с «+», эффекты прокачки (настоящие шейдеры)."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T)
src=open(T+'/mech_sheet.py').read();src=src[:src.index("W=1920;im=")];src=src[:src.index("Me.menu(")]+src[src.index("\nfont="):];exec(src)
C=('7B3FD6','2B2E38','FF4FD8');Me.menu(480,270,2,'/tmp/m1.png',(0,1,0,0,1,1,1),(0,1,0,0,1,1,1),C,lv=(3,2,4,2,2,3,5),mouse=(120,40),show=(4,2,4,2,2,3,5))
W=1920;R1=(430,380,380);H=sum(R1)+30+390+580;im=Image.new('RGB',(W,H),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=17,c=(226,230,244)): d.text((x+(w-d.textlength(l,font=font(s)))/2,y),l,font=font(s),fill=c)
ROW=[((0,1,0,0,0,1,0),'7B3FD6','2B2E38','FF4FD8',5.6,31),((1,0,1,1,0,2,1),'F2F4F8','2A62A8','5CF2FF',5.2,27),((2,2,2,2,0,3,2),'C8323C','2B2E38','FFB52E',5.2,26)]
y=0
for (p,a,t,n,z,cy),h in zip(ROW,R1):
    for l in range(1,6): im.paste(cell(dict(parts=p,armor=a,trim=t,neon=n,lv=l,yaw=146,pitch=10,zoom=z,cy=cy,pose=dict(tailRise=12,tailCurl=-70)),384,h,False),((l-1)*384,y))
    y+=h
for l,q in enumerate(('Уровень 1','2: вторая броня','3: светящиеся дорожки','4: шипы и лезвия','5: силовые части')): cap(l*384,y+5,384,q)
y+=30
hx=lambda p,l:'%x:%d'%(sum(v<<4*i for i,v in enumerate(p)),V.levels(l))
F3=[('chip,'+hx((0,1,0,0,0,1,0),3)+',7B3FD6,2B2E38,FF4FD8,28,-12,6.5,14,0,4.5,1,56','Чипы с врагов летят к роботу'),('up2,'+hx((1,1,0,0,0,1,1),(2,2,5,2,1,2,2))+',F2F4F8,2A62A8,5CF2FF,25,-7,7,15,0,5,0,56','Прокачка: ток из ядра бьёт в деталь'),('shock,'+hx((1,1,0,0,1,0,1),5)+',7B3FD6,2B2E38,FF4FD8,70,-23,12,23,0,6,0,60','Купол рыцаря 5 уровня: 17 блоков')]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/f3.png','3','640x360']+[a for a,_ in F3],check=True);im.paste(Image.open('/tmp/f3.png').convert('RGB'),(0,y))
for i,(_,l) in enumerate(F3): cap(i*640,y+365,640,l)
y+=390;im.paste(Image.open('/tmp/m1.png').convert('RGB'),(0,y));cap(0,y+546,960,'Меню ангара: мышь на «+» у головы (макет, шрифт в игре другой)',15)
subprocess.run([sys.executable,T+'/textures/chip.py'],check=True);im.paste(Image.open('/tmp/chips.png').resize((960,320)),(960,y))
for i,l in enumerate(('Чип: любые враги','Редкий чип: сильные враги','Ядро: боссы')): cap(960+i*320,y+330,320,l)
for i,l in enumerate(('9 чипов = редкий чип, 9 редких = ядро','Одна деталь до 5 уровня: 33 чипа, 12 редких, 1 ядро','Уровень остаётся, если сменить вариант детали')): cap(960,y+400+i*36,960,l,19,(174,180,204))
os.makedirs(V.R+'/previews',exist_ok=True);im.save(V.R+'/previews/mech_stage3.png');print(im.size)
