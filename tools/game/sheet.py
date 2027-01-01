import sys
from PIL import Image
c=int(sys.argv[1]);w=int(sys.argv[2]);h=w*9//16;n=sys.argv[3:]
s=Image.new('RGB',(w*c,h*-(-len(n)//c)))
for i,x in enumerate(n):
    try:s.paste(Image.open(f'/tmp/shots/{x}.png').convert('RGB').resize((w,h)),(i%c*w,i//c*h))
    except Exception as e:print(e)
s.save('/tmp/sheet.jpg',quality=80)
