"""python3 tools/mech_sheet.py -> previews/mech_builds.png: разные сборки, меню, посадка, кабина."""
import sys,subprocess;sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import view_mech as V,mech_menu as Me,numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter as F,ImageChops as Ch
V.compile();Me.menu(480,270,2,'/tmp/m1.png',(0,2,1,0),(1,1,0,0),('7B3FD6','2B2E38','FF4FD8'))
font=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
def man(x,z):
    o=[]
    def b(x0,y0,z0,x1,y1,z1,c):
        k=11.1/32
        x0,x1,y0,y1,z0,z1=x+x0*k,x+x1*k,y0*k,y1*k,z+z0*k,z+z1*k
        f=[((x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0),(0,0,-1)),((x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1),(0,0,1)),((x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0),(-1,0,0)),((x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1),(1,0,0)),((x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1),(0,1,0))]
        for q in f: o.append([v for p in q[:4] for v in p]+[11/64,19/64]*4+list(q[4])+[0]+[v/255 for v in c])
    b(-4,24,-4,4,32,4,(200,150,120));b(-4,12,-2,4,24,2,(60,170,190));b(-8,12,-2,-4,24,2,(200,150,120));b(4,12,-2,8,24,2,(200,150,120));b(-3.9,0,-2,0,12,2,(60,60,130));b(0,0,-2,3.9,12,2,(54,54,120))
    return np.array(o,'f4')
def bg(w,h):
    y=np.linspace(0,1,h)[:,None,None];a=np.array([20,22,36])*(1-y)+np.array([46,50,78])*y
    return Image.fromarray(np.broadcast_to(a,(h,w,3)).astype('u1').copy())
def cell(s,w,h,m=True):
    q=V.quads(s)
    if m: q=np.vstack([q,man(*s.get('man',(-27,-14)))])
    if 'at' in s: M,Rm=V.eye(s,w,h)
    else: M,Rm=V.ortho(s,w,h)
    a,b=V.draw(q,M,Rm,w,h);t=bg(w,h);t.paste(a,(0,0),a);return Ch.screen(t,b.convert('RGB').filter(F.GaussianBlur(8)).point(lambda v:v*.8))
W=1920;im=Image.new('RGB',(W,1530),(14,15,24));d=ImageDraw.Draw(im)
D=[((1,1,0,0),'7B3FD6','2B2E38','FF4FD8',{},'Рыцарь · средний · кулаки · две ноги'),
((0,2,2,2),'C8323C','2B2E38','FFB52E',dict(raise0=60,bend0=12),'Дракон · танк · буры · гусеницы'),
((2,0,1,1),'F2F4F8','2A62A8','5CF2FF',{},'Циклоп · лёгкий · клинки · четыре лапы'),
((0,1,1,0),'2B2E38','8E2430','FF4646',dict(raise0=120,out0=26,bend0=30,raise1=30,bend1=30,jaw=.8,lean=6,step=.06,stride=.9),'Дракон · средний · клинки · две ноги'),
((2,2,0,0),'F2B632','2B2E38','5CF2FF',dict(raise0=86,bend0=2,out0=0,raise1=36,bend1=104,twistHit=-20,piston0=1,grip=1),'Циклоп · танк · кулаки · две ноги'),
((0,0,0,1),'2F9E5B','D9A441','B8FF4A',dict(step=.2,stride=1,jaw=.5),'Дракон · лёгкий · кулаки · четыре лапы'),
((1,2,1,2),'AEB6C2','26357E','5A78FF',{},'Рыцарь · танк · клинки · гусеницы'),
((1,0,2,0),'E86AAE','F2F4F8','5CF2FF',dict(raise0=78,raise1=70,bend0=8,bend1=10,lean=5),'Рыцарь · лёгкий · буры · две ноги')]
for i,(p,a,t,n,ps,l) in enumerate(D):
    c=cell(dict(parts=p,armor=a,trim=t,neon=n,pose=ps,yaw=152,pitch=11,zoom=6.3,cy=27),480,460);x,y=i%4*480,i//4*460
    im.paste(c,(x,y));w=d.textlength(l,font=font(17));d.text((x+240-w/2,y+430),l,font=font(17),fill=(226,230,244))
im.paste(Image.open('/tmp/m1.png').convert('RGB'),(0,940));d.text((16,1488),'Меню ангара (макет: шрифт в игре другой)',font=font(17),fill=(150,158,180))
b=cell(dict(parts=(1,1,0,0),pose=dict(hatch=1,slide=1,drop=1),yaw=150,pitch=10,zoom=7.6,cy=27,man=(0,-15.5)),370,540);im.paste(b,(970,940));d.text((986,1488),'Посадка на лифте через грудь',font=font(17),fill=(150,158,180))
c=cell(dict(parts=(1,1,0,0),inside=1,at=(0,22+3+9.97,0),pitch=10,fov=78,pose=dict(raise0=86,bend0=2,out0=-2,raise1=40,bend1=90,out1=8)),570,540,False);im.paste(c,(1350,940));d.text((1366,1488),'Вид из кабины',font=font(17),fill=(150,158,180))
im.save(V.R+'/previews/mech_builds.png');print(im.size)
