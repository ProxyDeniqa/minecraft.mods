exec(open('/root/w/after.py').read().split("import subprocess")[0].replace("exec(src)","exec(src) if 0 else None"))
from collections import deque
def reach(size,high,step,s):
    from scipy.ndimage import maximum_filter
    B=maximum_filter(S,size=(size,1,size)) if size>1 else S
    x,y,z=s[0]-X0,s[1]-Y0,s[2]-Z0
    while B[x,y:y+high,z].any(): y+=1
    Q=deque([(x,y,z)]);seen={(x,y,z)}
    while Q:
        a,b,c=Q.popleft()
        for i,j in((1,0),(-1,0),(0,1),(0,-1)):
            A,C=a+i,c+j
            if not(3<=A<397 and 3<=C<365): continue
            for d in sorted(range(-step,step+1),key=abs):
                q=b+d
                if not B[A,q:q+high,C].any() and B[A,q-1,C]:
                    if (A,q,C) not in seen: seen.add((A,q,C));Q.append((A,q,C))
                    break
    return seen
for nm,a in(('foot',(1,2,1)),('robot',(3,7,2))):
    s=reach(*a,(-190,127,156));print(nm,len(s))
    e=sorted([(q+Y0,x+X0,z+Z0) for x,q,z in s if -9<F[x,z]<1.5]);print(e[:3])
    # самые низкие места по секторам берега
    best={}
    for y,x,z in e:
        t=(np.arctan2(z-63,x+98)+1.2)/(2*np.pi)%1;best.setdefault(int(t*20),(y,x,z))
    print(sorted(best.items()))
P=reach(1,2,1,(-190,127,156));T=reach(1,2,1,(14,64,52));print(len(P),len(T),(-190-X0,127-Y0,156-Z0) in T)
from scipy.spatial import cKDTree
a=np.array(list(P));b=np.array([t for t in T if t[1]+Y0>=63 ]);d,i=cKDTree(a).query(b)
for k in d.argsort()[:8]: print(d[k],(b[k]+[X0,Y0,Z0]).tolist(),(a[i[k]]+[X0,Y0,Z0]).tolist())
for y in range(78,61,-1): print(y,''.join('#' if S[x-X0,y-Y0,48-Z0] else '.' for x in range(5,40)))
