"""Четыре гаммы слоя 2 одной картинкой: python3 tools/deep/gammas.py выход.png"""
import sys,os,subprocess
from PIL import Image,ImageDraw,ImageFont
G={'A':('Гжель и свечи','кобальт, белый фарфор, тёплый огонь',((56,68,104),(18,22,40)),(42,52,82),(.80,.74,.64),(.58,.62,.74)),
'B':('Старая колокольня','тёмная бронза, олива, лунный свет',((92,84,66),(26,22,17)),(62,55,43),(.80,.74,.60),(.70,.66,.58)),
'C':('Пепел и раковина','графит, пыльная роза, коралл',((150,126,124),(58,52,58)),(112,96,98),(.72,.62,.58),(.68,.64,.66)),
'D':('Тушь и алый','чёрное, серебро, один красный',((196,198,200),(92,94,98)),(150,152,155),(.66,.66,.66),(.66,.67,.70))}
if len(sys.argv)>2:
    k=sys.argv[2];os.environ['GAMMA']=k;import sheet,tex
    n,s,sky,fog,lit,amb=G[k];f,kw,_=sheet.SC[2];kw.update(fog=fog,lit=lit,amb=amb,bloom=1.5 if k=='A' else 1.,f=(55,190));sheet.SC[2]=(f,kw,sky)
    im=Image.fromarray(sheet.scene(2,900)).convert('RGB');d=ImageDraw.Draw(im);F=sheet.fnt
    d.rectangle((0,0,1500,92),(18,18,20));d.text((24,46),f'{k}. {n}',(250,248,242),F(46,1),anchor='lm');d.text((1476,48),s,(190,188,182),F(27),anchor='rm')
    for i,c in enumerate((tex.COAL[2],tex.SOOT[2],tex.BL[2],tex.VERD[3],tex.TURQ[1])): d.rectangle((24+i*70,112,86+i*70,174),c,(255,255,255),2)
    im.save(sys.argv[1])
else:
    I=Image.new('RGB',(1500,3630))
    for i,k in enumerate(G):
        subprocess.check_call([sys.executable,__file__,f'/tmp/g{k}.png',k]);I.paste(Image.open(f'/tmp/g{k}.png'),(0,i*910))
    I.save(sys.argv[1])
