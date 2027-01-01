import sys;src=open('/root/w/load.py').read().replace('/root/w/r.','/root/g/run/wpit/region/r.').replace('/root/w/v.npz','/root/w/v2.npz').replace('/root/w/n.pkl','/root/w/n2.pkl')
exec(src)
from collections import deque
import re
from PIL import Image
sys.path.insert(0,'/root/w');sys.argv=['x']
m=open('/root/w/map.py').read().split("if __name__")[0].replace('v.npz','v2.npz').replace('n.pkl','n2.pkl');exec(m)
D=(np.fromfile('/root/w/deepwell_pit.bin',np.uint8).reshape(288,248)-20.)/2;gx,gz=-240-X0,-56-Z0
F=np.full((V.shape[0],V.shape[2]),-10.);F[gx:gx+288,gz:gz+248]=D
W=np.array(['water' in n and '|w' not in n for n in names]);La=np.array(['lava' in n for n in names])
I=(F>0);print('water in pit y<60:',int(W[V[:,8:124]].transpose(0,2,1)[I].sum()),'lava',int(La[V[:,8:124]].transpose(0,2,1)[I].sum()))
S=~skip[V]&~W[V]&~La[V]&~np.array([n in('deepwell:dark',) for n in names])[V]
open_=(~S[:,8:125].transpose(0,2,1)[I]).mean();print('open share',open_)
# пеший и робот: 3 на 3, высота 7, ступень 2
def go(size,high,step,start):
    r=size//2
    from scipy.ndimage import maximum_filter
    B=maximum_filter(S,size=(size,1,size)) if size>1 else S
    x,y,z=start;x-=X0;y-=Y0;z-=Z0
    free=lambda a,b,c:not B[a,b:b+high,c].any()
    while y<300 and not free(x,y,z): y+=1
    Q=deque([(x,y,z,0)]);seen={(x,y,z)};best=y
    while Q:
        a,b,c,n=Q.popleft();best=max(best,b)
        if b+Y0>=GOAL: return 'вышел наверх, шагов',n,(a+X0,b+Y0,c+Z0)
        for i,j in((1,0),(-1,0),(0,1),(0,-1)):
            A,C=a+i,c+j
            if not(r<=A<S.shape[0]-r and r<=C<S.shape[2]-r): continue
            for d in list(range(step,-1,-1))+[-1,-2,-3]:
                q=b+d
                if q>1 and free(A,q,C) and B[A,q-1,C] and (d<=0 or free(a,q,c)):
                    if (A,q,C) not in seen: seen.add((A,q,C));Q.append((A,q,C,n+1))
                    break
    return 'не вышел, выше всего',best+Y0,len(seen)
import subprocess
GOAL=64;f=[float(v) for v in subprocess.run(['java','-cp','/tmp/m','F'],capture_output=True,text=True).stdout.split()];f=[int(np.floor(v)) for v in f[:3]];print('foot',f)
print('foot walk',go(1,2,1,f));print('robot',go(3,7,2,f))
for GOAL in (90,105,120): print(GOAL,"пеший",go(1,2,1,f),"робот",go(3,7,2,f))
k=75-Z0
for n,A in(('x',V[:,:,75-Z0]),('z',V[-100-X0,:,:].T)):
    im=cols[A].astype(np.uint8);im[skip[A]]=(170,195,225);im[np.array(['dark'==n2.split(':')[-1] for n2 in names])[A]]=0
    Image.fromarray(im.transpose(1,0,2)[::-1]).resize((A.shape[0]*3,A.shape[1]*3),0).crop((0,150,A.shape[0]*3,A.shape[1]*3)).save(f'/root/w/s{n}.png')
Image.fromarray(np.hstack([np.array(Image.open(f'/root/w/s{n}.png'))[:,:1190] for n in 'xz'])[::1]).resize((1500,630)).save('/root/w/chk.png')
