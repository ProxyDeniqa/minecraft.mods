import os,random,shutil
from PIL import Image
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
B=ROOT+'/kairossuit/src/main/resources/assets/kairossuit/textures/'
os.makedirs(B+'entity',exist_ok=True);os.makedirs(B+'item',exist_ok=True)
P=dict(K='10131f',N='1b2036',B='2a3154',I='3b4576',J='4a5690',P='e9ebf6',Q='d6daec',R='c6cbe2',S='a7afcd',T='8b93b4',U='727a9c',V='8566ff',v='6a4be0',L='a78fff',M='62f2cb',m='3fd9b0',n='8dffe0',W='e4fff7',D='44367f',E='4e4090',F='392d6c',G='0b0d16',H='141829')
rgb=lambda c:tuple(int(P[c][i:i+2],16) for i in(0,2,4))+(255,)
# 8x8 patch per material: 16 slots, SuitGeometry material number - 1 = slot
im=Image.new('RGBA',(64,32),(0,0,0,0));rg=random.Random(9)
def patch(i,f):
    for y in range(8):
        for x in range(8): im.putpixel((i%8*8+x,i//8*8+y),rgb(f(x,y)))
pick=lambda w:lambda x,y:rg.choice(w)
patch(0,pick('PPPPPPPPPQQ'));patch(1,pick('SSSSSTTU'));patch(2,pick('NNNNNBKN'));patch(3,pick('IIIIBIJ'))
patch(4,lambda x,y:'B' if (x+(y//2%2)*2)%4<2 and y%2==0 else 'N')
patch(5,pick('DDDDDDEF'));patch(6,pick('GGGGGH'));patch(7,pick('MMMMnMm'));patch(8,pick('VVVVLVv'));patch(9,pick('WWWWWn'));patch(10,lambda x,y:'W' if (x+y)%8==1 else 'n' if (x+y)%8 in(0,2) else 'M')
im.save(B+'entity/nanosuit.png')
I=['................','.......WW.......','......WMMm......','.....VWMMm......','....vVWMMmV.....','....vVMMMmVv....','...QvVMMMmVvQ...','..QPQVMWMmVQPS..','..PPNvMWMmvNPS..','..QPNNmMmmNNPS..','..SQPNNmmNNPQS..','...SQPNNNNPQS...','....SQPPPPQS....','.....SSSSSS.....','................','................']
o=Image.new('RGBA',(16,16),(0,0,0,0))
for y,r in enumerate(I):
    for x,c in enumerate(r):
        if c!='.':o.putpixel((x,y),rgb(c))
o.save(B+'item/nano_core.png')
