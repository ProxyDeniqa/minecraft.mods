import sys,zlib,gzip,numpy as np,pickle,collections
sys.path.insert(0,'/root/kit/mods-kit/tools/test')
from walk2 import nbt
X0,X1,Z0,Z1=-272,128,-96,272;Y0,Y1=-64,320
names=['?'];ids={'?':0};V=np.zeros((X1-X0,Y1-Y0,Z1-Z0),np.uint16);have=np.zeros((X1-X0,Z1-Z0),bool);be=[];sec=set();st=collections.Counter()
for rx in(-1,0):
  for rz in(-1,0):
    try:b=open(f'/root/w/r.{rx}.{rz}.mca','rb').read()
    except FileNotFoundError: continue
    for i in range(1024):
        cx,cz=rx*32+i%32,rz*32+i//32
        if not(X0<=cx*16<X1 and Z0<=cz*16<Z1): continue
        o=int.from_bytes(b[i*4:i*4+3],'big')*4096
        if not o: continue
        n=int.from_bytes(b[o:o+4],'big');t=b[o+4]
        c=nbt(zlib.decompress(b[o+5:o+4+n]) if t==2 else gzip.decompress(b[o+5:o+4+n]) if t==1 else b[o+5:o+4+n])
        st[c['Status']]+=1;ax,az=cx*16-X0,cz*16-Z0;have[ax:ax+16,az:az+16]=True
        be+=[(e['id'],e['x'],e['y'],e['z']) for e in c.get('block_entities',[])]
        for s in c['sections']:
            y=s['Y']*16-Y0
            if 'block_states' not in s or not 0<=y<384: continue
            P=[]
            for e in s['block_states']['palette']:
                k=e['Name']+('|w' if e.get('Properties',{}).get('waterlogged')=='true' else '')
                if k not in ids: ids[k]=len(names);names.append(k)
                P.append(ids[k])
            P=np.array(P,np.uint16);d=s['block_states'].get('data')
            if d is None: a=np.full(4096,P[0])
            else:
                w=max(4,(len(P)-1).bit_length());per=64//w;D=np.array(d,np.uint64)
                a=P[((D[:,None]>>(np.arange(per,dtype=np.uint64)*np.uint64(w)))&np.uint64((1<<w)-1)).reshape(-1)[:4096].astype(int)]
            V[ax:ax+16,y:y+16,az:az+16]=a.reshape(16,16,16).transpose(2,0,1)
np.savez_compressed('/root/w/v.npz',V=V,have=have);pickle.dump((names,be),open('/root/w/n.pkl','wb'))
print(st,len(names),len(be))
