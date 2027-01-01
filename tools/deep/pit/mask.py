"""Форма бездны на острове: python3 mask.py -> deepwell_pit.bin (расстояние до берега по блокам, + внутри)"""
from map import *
from scipy import ndimage as nd
L=np.load('lake.npy');b=top(80)+Y0
clean=np.array([bool(re.search(r'leaves|log|grass$|flower|petals|lily|bush|sugar',n)) for n in names])
def ground():
    S=~skip[V[:,:80-Y0]]&~clean[V[:,:80-Y0]];return S.shape[1]-1-S[:,::-1].argmax(1)+Y0
G=ground();c=nd.binary_closing(L,nd.generate_binary_structure(2,1),iterations=14)
M=nd.binary_fill_holes(L|(c&(G<=74)));M=nd.binary_opening(M,iterations=3);l,n=nd.label(M);M=l==np.bincount(l[l>0]).argmax()
M=nd.binary_dilation(M,iterations=2)&(G<=76)|M
D=np.where(M,nd.distance_transform_edt(M),-nd.distance_transform_edt(~M)+1)
D=nd.gaussian_filter(D,1.2)
x0,x1,z0,z1=-240,48,-56,192;s=D[x0-X0:x1-X0,z0-Z0:z1-Z0];np.clip(np.round(s*2)+20,0,255).astype(np.uint8).tofile('deepwell_pit.bin')
x,z=np.where(M);print('cells',M.sum(),'lake',L.sum(),'x',x.min()+X0,x.max()+X0,'z',z.min()+Z0,z.max()+Z0,'centre',x.mean()+X0,z.mean()+Z0)
nat=collections.Counter()
for y in range(63,90): 
    k=V[:,y-Y0][M];q=np.bincount(k,minlength=len(names));
    for t in np.nonzero(q)[0]: nat[names[t]]+=q[t]
print('63..89 inside',nat.most_common(30))
# сухое ровное место для могил и сундуков
SS=~skip[V[:,:170]]&~clean[V[:,:170]];H=SS.shape[1]-1-SS[:,::-1].argmax(1)+Y0;R=(D<-5)&(D>-30);best=[]
for a,c2 in np.argwhere(R):
    w=H[a-3:a+4,c2-2:c2+3]
    if w.size==35 and w.max()-w.min()<=1 and w.min()>62 and all('grass_block' in names[t] or 'stone' in names[t] or 'dirt' in names[t] for t in V[range(a-3,a+4),[H[i,c2]-Y0 for i in range(a-3,a+4)],c2]): best.append((abs(a+X0+168)+abs(c2+Z0-154),a+X0,int(H[a,c2]),c2+Z0))
[print(e) for e in be if 'gravestone' in e[0] and M[e[1]-X0,e[3]-Z0]];best.sort(key=lambda b:(b[2]>72,b[0]));print('shore',best[:3],best[len(best)//2] if best else None)
P=Image.open('low.png').convert('RGB');A=np.asarray(P).copy();E=M^nd.binary_erosion(M);A[np.kron(E.T,np.ones((3,3),bool))]=(255,0,0);Image.fromarray(A).crop((60,60,1000,860)).save('chk.png')
