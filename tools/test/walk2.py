"""Слой 2 по файлам мира: python3 walk2.py мир1 [мир2]. Сравнивает карты двух сидов и ищет пеший путь в залы, норы и вверх по Органу."""
import sys,zlib,struct,glob,os,collections
def nbt(b):
    p=0
    def rd(f,n):
        nonlocal p
        v=struct.unpack_from('>'+f,b,p);p+=n;return v[0]
    def s():
        nonlocal p
        n=rd('H',2);v=b[p:p+n].decode('utf8','replace');p+=n;return v
    def val(t):
        nonlocal p
        if t in(1,2,3,4,5,6): return rd(*[('b',1),('h',2),('i',4),('q',8),('f',4),('d',8)][t-1])
        if t==7: n=rd('i',4);v=b[p:p+n];p+=n;return v
        if t==8: return s()
        if t==9: u=rd('b',1);n=rd('i',4);return [val(u) for _ in range(n)]
        if t==10:
            o={}
            while 1:
                u=rd('b',1)
                if u==0: return o
                k=s();o[k]=val(u)
        n=rd('i',4);f,w=('i',4) if t==11 else('Q',8);v=struct.unpack_from(f'>{n}{f}',b,p);p+=n*w;return v
    rd('b',1);s();return val(10)
def load(w,layer=2):
    C={}
    for f in glob.glob(w+f'/dimensions/deepwell/layer_{layer}/region/*.mca'):
        b=open(f,'rb').read()
        for i in range(1024):
            o=int.from_bytes(b[i*4:i*4+3],'big')*4096
            if not o: continue
            n=int.from_bytes(b[o:o+4],'big');c=nbt(zlib.decompress(b[o+5:o+4+n]))
            if c['Status'].endswith('full'): C[c['xPos'],c['zPos']]={s['Y']:s['block_states'] for s in c['sections'] if 'block_states' in s}
    return C
def getter(C):
    M={}
    def g(x,y,z):
        k=(x>>4,z>>4,y>>4);q=M.get(k)
        if q is None:
            s=C.get(k[:2],{}).get(k[2])
            if s is None: q=['minecraft:void']*4096
            else:
                P=[e['Name'] for e in s['palette']];d=s.get('data')
                if not d: q=P*4096
                else:
                    n=max(4,(len(P)-1).bit_length());m=(1<<n)-1;per=64//n;q=[P[d[i//per]>>i%per*n&m] for i in range(4096)]
            M[k]=q
        return q[(y&15)*256+(z&15)*16+(x&15)]
    return g
FREE={'minecraft:'+i for i in('air','cave_air')}|{'deepwell:'+i for i in('lantern_shroom','string_grass','sporer','plume','amber_buds')}
def walk(g,a,goal,limit=400000):
    f=lambda x,y,z:g(x,y,z) in FREE
    x,y,z=a
    while f(x,y-1,z): y-=1
    while not(f(x,y,z) and f(x,y+1,z)): y+=1
    Q=collections.deque([(x,y,z,0)]);S={(x,y,z)};best=y
    while Q and len(S)<limit:
        x,y,z,n=Q.popleft();best=max(best,y)
        if goal(x,y,z): return f'путь есть, {n} шагов'
        for i,j in((1,0),(-1,0),(0,1),(0,-1)):
            X,Z=x+i,z+j
            for Y in(y+1,y,y-1,y-2,y-3):
                if f(X,Y,Z) and f(X,Y+1,Z) and not f(X,Y-1,Z) and g(X,Y-1,Z) not in('minecraft:water','minecraft:void') and (Y<=y or f(x,y+2,z)) and (Y>=y or all(f(X,k,Z) for k in range(Y,y+2))):
                    if (X,Y,Z) not in S: S.add((X,Y,Z));Q.append((X,Y,Z,n+1))
                    break
    return f'НЕТ ПУТИ, обошли {len(S)}, выше всего {best}'
if __name__=='__main__':
    A=load(sys.argv[1])
    if len(sys.argv)>2:
        B=load(sys.argv[2]);k=[i for i in A if i in B];print('общих чанков',len(k),'разных',sum(A[i]!=B[i] for i in k))
    g=getter(A);near=lambda a,r:lambda x,y,z:abs(x-a[0])<=r and abs(y-a[1])<=3 and abs(z-a[2])<=r
    print('зал древних:',walk(g,(-262,150,380),near((-235,116,380),1)))
    print('нора, из логова наружу:',walk(g,(-334,87,183),lambda x,y,z:y>=102 and all(g(x,k,z)=='minecraft:air' for k in range(y+2,y+30))))
    if os.path.exists(sys.argv[1]+'/dimensions/deepwell/layer_1/region'): print('слой 1, Опора до свода:',walk(getter(load(sys.argv[1],1)),(83,160,150),lambda x,y,z:y>=462))
    print('Орган до свода:',walk(g,(-460,150,395),lambda x,y,z:y>=462))
