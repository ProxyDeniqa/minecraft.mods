import numpy as np,pickle,re,collections
from PIL import Image,ImageDraw
z=np.load('/root/w/v.npz');V,have=z['V'],z['have'];names,be=pickle.load(open('/root/w/n.pkl','rb'))
X0,Z0,Y0=-272,-96,-64
C=[('water',(52,88,170)),('lava',(255,120,20)),('grass_block',(98,130,62)),('cherry_leaves',(235,170,205)),('leaves',(60,100,45)),('snow',(235,240,245)),('dirt',(125,92,64)),('sand',(215,205,150)),('deepslate',(75,75,80)),('stone|andesite|gravel|tuff',(125,125,128)),('quartz|white|calcite',(245,235,220)),('log|planks',(130,95,60))]
def col(n):
    for k,c in C:
        if re.search(k,n): return c
    return (170,60,170)
cols=np.array([col(n) for n in names],np.uint8)
skip=np.array([bool(re.search(r':(air|cave_air|void_air|torch|short_grass|tall_grass|pink_petals|.*flower.*|light|barrier|fern|dandelion|poppy)$',n)) or n=='?' for n in names])
def top(lim):
    S=~skip[V[:,:lim-Y0]];h=S.shape[1]-1-S[:,::-1].argmax(1);h[~S.any(1)]=0;return h
def pic(lim,f):
    h=top(lim);i,k=np.indices(h.shape);im=cols[V[i,h,k]].astype(float);sh=1+np.clip(h-np.roll(h,1,1),-4,4)*.07;im*=sh[...,None];im[~have]=20
    P=Image.fromarray(np.clip(im,0,255).astype(np.uint8).transpose(1,0,2)).resize((h.shape[0]*3,h.shape[1]*3),0);d=ImageDraw.Draw(P)
    for x in range(-250,128,50): d.line([((x-X0)*3,0),((x-X0)*3,2000)],fill=(0,0,0));d.text(((x-X0)*3+2,2),str(x),fill=(255,255,0))
    for q in range(-50,272,50): d.line([(0,(q-Z0)*3),(2000,(q-Z0)*3)],fill=(0,0,0));d.text((2,(q-Z0)*3+2),str(q),fill=(255,255,0))
    for x,q in((18,-19),(-9,115),(-168,154),(-182,18)): d.ellipse([(x-X0)*3-6,(q-Z0)*3-6,(x-X0)*3+6,(q-Z0)*3+6],outline=(255,0,0),width=3)
    P.save(f);return h
if __name__=='__main__':
    a=pic(320,'/root/w/top.png');b=pic(80,'/root/w/low.png')
    w=np.array(['water' in n for n in names]);print('top water by y',{y:int(((b+Y0)==y).__and__(w[V[np.indices(b.shape)[0],b,np.indices(b.shape)[1]]]).sum()) for y in range(55,72)})
    print(collections.Counter(e[0] for e in be).most_common(25))
