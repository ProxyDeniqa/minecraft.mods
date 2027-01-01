exec(open('/root/w/up.py').read().split("def reach")[0])
import heapq
s=(19-X0,73-Y0,49-Z0);Q=[(0,s,None)];par={}
while Q:
    c,n,p=heapq.heappop(Q)
    if n in par: continue
    par[n]=p
    a,b,z=n
    if b+Y0>=112: break
    for i,j in((1,0),(-1,0),(0,1),(0,-1)):
        A,C=a+i,z+j
        if not(3<=A<397 and 3<=C<365): continue
        for d in(1,0,-1):
            q=b+d;m=(A,q,C)
            if m in par: continue
            w=.05+int(S[A,q,C])+int(S[A,q+1,C])+3*int(not S[A,q-1,C])
            if d==1: w+=int(S[a,b+2,z])
            if d==-1: w+=int(S[A,q+2,C])
            heapq.heappush(Q,(c+w,m,n))
print('cost',c);path=[];
while n: path.append(n);n=par[n]
path=path[::-1];cut=set();fill=set()
for k,(a,b,z) in enumerate(path):
    for y in(b,b+1): 
        if S[a,y,z]: cut.add((a+X0,y+Y0,z+Z0))
    if not S[a,b-1,z]: fill.add((a+X0,b-1+Y0,z+Z0))
    if k+1<len(path):
        A,B2,C=path[k+1]
        if B2>b and S[a,b+2,z]: cut.add((a+X0,b+2+Y0,z+Z0))
        if B2<b and S[A,B2+2,C]: cut.add((A+X0,B2+2+Y0,C+Z0))
print(len(path),'end',[int(v) for v in(path[-1][0]+X0,path[-1][1]+Y0,path[-1][2]+Z0)]);print('cut',[tuple(int(v) for v in c) for c in sorted(cut)]);print('fill',[tuple(int(v) for v in c) for c in sorted(fill)])
