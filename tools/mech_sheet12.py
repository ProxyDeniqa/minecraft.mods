"""python3 tools/mech_sheet12.py -> previews/mech2_finds.png: медь зеленеет, иней, остовы роботов (wreck=зерно в MechFilm), предметы."""
import sys,subprocess,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
W=1920;im=Image.new('RGB',(W,470+394+230),(14,15,24));d=ImageDraw.Draw(im)
def cap(x,y,w,l,s=17): d.text((x+(w-d.textlength(l,font=font(s)))/2,y),l,font=font(s),fill=(226,230,244))
P=(1,1,0,0,0,1,1,0);A=dict(armor='F2F4F8',neon='5CF2FF')
R=[('C05A20',0,'Новая медь'),('AE7657',0,'2 дня игры'),('86957A',0,'4 дня'),('4FA587',0,'6 дней'),('C05A20',.35,'Первый иней'),('C05A20',1,'Минута в снегах')]
V.sheet([dict(parts=P,lv=2,yaw=146,pitch=18,zoom=4.6,cy=26,trim=t,pose=dict(frost=f),**A) for t,f,_ in R],'/tmp/t12.png',6,320,430,(104,140,186));im.paste(Image.open('/tmp/t12.png'),(0,0))
for i,x in enumerate(R): cap(i*320,438,320,x[2])
C='F2F4F8,C05A20,5CF2FF';S=[(f"idle,10001011:0,{C},20,{x},{y},0,0,5.5,11,58,wreck={s},solo=1",l) for s,x,y,l in ((int(sys.argv[1]) if len(sys.argv)>1 else 2,9,11,'Упал на спину'),(int(sys.argv[2]) if len(sys.argv)>2 else 1,10,12,'Ушёл в землю по грудь'),(int(sys.argv[3]) if len(sys.argv)>3 else 3,10,11,'Остались ноги'))]
subprocess.run(['bash',T+'/fx_preview/mech.sh','/tmp/s12.png','3','640x360']+[a for a,_ in S],check=True,stderr=subprocess.DEVNULL);F=Image.open('/tmp/s12.png').convert('RGB');im.paste(F,(0,470))
for i,(_,l) in enumerate(S): cap(i*640,470+366,640,l)
I=V.R+'/mechforge/src/main/resources/assets/mechforge/textures/item/'
for i,(n,l) in enumerate((('blueprint','Старый чертёж: открывает деталь в ангаре'),('scrap','Обломок: чинит робота, в печке 2 меди'))):
    t=Image.open(I+n+'.png').resize((160,160),0);x=i*960+400;im.paste(t,(x,470+394+20),t);cap(i*960,470+394+190,960,l)
im.save(V.R+'/previews/mech2_finds.png');print(im.size)
