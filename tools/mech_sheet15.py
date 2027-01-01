"""python3 tools/mech_sheet15.py [ПУТЬ_К_СТАРОМУ_НАБОРУ] -> previews/mech2_panels.png: пластины было и стало. Левая половина рисуется старым набором, если он есть, иначе берётся previews/panels_before.png."""
import sys,os,subprocess;T=os.path.dirname(os.path.abspath(__file__));os.environ['LC_ALL']='C.UTF-8'
OLD='--old' in sys.argv
if len(sys.argv)>1 and not OLD: subprocess.run([sys.executable,'-c',"import sys;sys.argv=['x','--old',%r];sys.path.insert(0,%r);exec(open(%r).read(),dict(__file__=%r,__name__='x'))"%(T+'/../previews/panels_before.png',sys.argv[1]+'/tools',__file__,__file__)],check=True)
if not OLD: sys.path.insert(0,T)
import view_mech as V;from PIL import Image,ImageDraw,ImageFont
V.compile();I=dict(armor='F2F4F8',trim='C05A20',neon='5CF2FF')
S=[dict(parts=(1,1,0,0),yaw=148,pitch=10,zoom=15.5,cy=41,**I),dict(parts=(0,2,1,1,3,3,2,1),lv=2,yaw=150,zoom=14,cy=34,armor='7B3FD6',trim='2B2E38',neon='FF4FD8'),dict(parts=(0,2,0,0,0,0,0,1),lv=3,yaw=150,zoom=9,cy=30,armor='9A8573',trim='5E3C28',neon='FF4646')]
o=sys.argv[2] if OLD else '/tmp/s15.png';V.sheet(S,o,1,900,560)
if not OLD:
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26);im=Image.new('RGB',(1800,1680+48),(14,15,24));d=ImageDraw.Draw(im)
    for i,(p,l) in enumerate(((V.R+'/previews/panels_before.png','Было'),(o,'Стало'))): im.paste(Image.open(p),(i*900,48));d.text((i*900+(900-d.textlength(l,font=f))/2,8),l,font=f,fill=(226,230,244))
    im.save(V.R+'/previews/mech2_panels.png');print(im.size)
