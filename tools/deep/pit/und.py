import numpy as np,re,collections
from map import *
from scipy import ndimage as nd
b=top(80);i,k=np.indices(b.shape);W=np.array(['water' in n for n in names]);lake=(b+Y0==62)&W[V[i,b,k]]
lab,n=nd.label(lake);L=lab==np.bincount(lab[lab>0]).argmax();np.save('lake.npy',L)
xs,zs=np.where(L);print('lake cells',L.sum(),'x',xs.min()+X0,xs.max()+X0,'z',zs.min()+Z0,zs.max()+Z0)
wet=W[V];sol=~skip[V]&~wet
col=np.where(L)
sub=V[col[0],:,col[1]] # n,y
u=62-Y0;f=np.zeros(len(sub),int);S=sol[col[0],:,col[1]]
for q in range(len(sub)): f[q]=np.where(S[q,:u])[0].max()+Y0
print('floor y pct',np.percentile(f,[0,5,25,50,75,95,100]))
over=S[:,u+2:];ys=np.where(over)
print('above lake: cells',over.any(1).sum(),'y range',ys[1].min()+63+1,ys[1].max()+64);print(collections.Counter((ys[1]+64)//5*5).most_common(8))
c=collections.Counter()
for t in range(len(names)):
    pass
B=sub[:,:u];cnt=np.bincount(B.ravel(),minlength=len(names));print('below:',[(names[t],int(cnt[t])) for t in cnt.argsort()[::-1][:45] if cnt[t]])
A=sub[:,u+2:];cnt=np.bincount(A.ravel(),minlength=len(names));print('above:',[(names[t],int(cnt[t])) for t in cnt.argsort()[::-1][:25] if cnt[t]])
r=collections.defaultdict(list)
for e,x,y,z in be:
    if 0<=x-X0<L.shape[0] and 0<=z-Z0<L.shape[1] and L[x-X0,z-Z0]: r[e].append((x,y,z))
for e,v in r.items(): print(e,len(v),v[:6],'y',min(p[1] for p in v),max(p[1] for p in v))
