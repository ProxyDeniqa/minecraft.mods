"""python3 tools/mech_sheet16.py -> previews/mech2_1_4.png: кланы титанов по биомам и вид издалека."""
import sys,os;T=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,T);os.environ['LC_ALL']='C.UTF-8'
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',20)
S=[('Льды: снег и тайга в снегу',(3,2,1,1,0,0,1,2),'C4D2DA','5CF2FF',(118,146,176),dict(frost=.9)),('Пески: пустыня, саванна',(2,2,3,2,0,3,2,1),'C8AE80','FFB52E',(150,122,86),{}),('Чаща: джунгли, болото',(0,2,4,3,0,1,1,4),'84946A','B8FF4A',(62,84,58),{}),
 ('Прибой: океан, берег, реки',(1,2,5,0,0,1,0,3),'6C9088','3DFFC0',(38,82,112),{}),('Бездна: только из порталов',(1,2,1,0,3,0,1,4),'4A4258','D05CFF',(34,24,48),dict(spread=1)),('Обычные ржавые: всё остальное',(0,1,0,0,0,2,0,1),'9A8573','FF4646',(61,69,97),{})]
im=Image.new('RGB',(1920,2*600),(14,15,24));d=ImageDraw.Draw(im)
for i,(l,p,a,n,bg,po) in enumerate(S):
    x,y=i%3*640,i//3*600;V.sheet([dict(parts=p,lv=3,armor=a,trim='5E3C28',neon=n,yaw=150,pitch=10,zoom=8.2,cy=29,pose=po)],'/tmp/s16.png',1,640,560,bg);im.paste(Image.open('/tmp/s16.png'),(x,y));d.text((x+(640-d.textlength(l,font=f))/2,y+566),l,font=f,fill=(226,230,244))
im.save(V.R+'/previews/mech2_1_4.png');print(im.size)
