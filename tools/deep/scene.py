"""Блоки -> грани -> картинка. Модели в формате Minecraft (from, to, грани), чтобы потом писать их в JSON."""
import numpy as np,ctypes,subprocess,cv2,os
from math import *
from tex import T
H=os.path.dirname(os.path.abspath(__file__));so='/tmp/quads.so'
subprocess.check_call(['gcc','-O3','-march=native','-ffast-math','-shared','-fPIC',H+'/quads.c','-o',so,'-lm']);L=ctypes.CDLL(so)
NAMES=list(T);ID={n:i for i,n in enumerate(NAMES)};ATLAS=np.ascontiguousarray(np.stack([T[n] for n in NAMES]))
DT=np.dtype([('p','f4',12),('uv','f4',8),('sh','f4',4),('n','f4',3),('t','i4')])
D={'e':(1,0,0),'w':(-1,0,0),'u':(0,1,0),'d':(0,-1,0),'s':(0,0,1),'n':(0,0,-1)}
def box(a,b,tex,uvfit=True): return ('box',a,b,tex)
def cube(side,top=None,bot=None): return [box((0,0,0),(16,16,16),dict(e=side,w=side,s=side,n=side,u=top or side,d=bot or top or side))]
def one(t): return {k:t for k in D}
def cross(t): return [('x',t)]
def tub(t,i,a=3,h=16): # полая труба
    b=16-a;return [box((a,0,a),(b,h,b),dict(e=t,w=t,s=t,n=t)),box((a+2,h-.01,a+2),(b-2,h,b-2),dict(u=i)),box((a,h-1,a),(b,h,a+2),dict(u=t)),box((a,h-1,b-2),(b,h,b),dict(u=t)),box((a,h-1,a),(a+2,h,b),dict(u=t)),box((b-2,h-1,a),(b,h,b),dict(u=t))]
def bell(k):
    c=8;w=lambda r:(c-r*k,c+r*k);o=[]
    for r,y0,y1 in((6,2,4),(5,4,8),(4,8,11.5),(2.5,11.5,13)): 
        a,b=w(r);top=16;o.append(box((a,top-(14-y0)*k,a),(b,top-(14-y1)*k,b),one('bell')))
    a,b=w(1);o.append(box((a,16-k,a),(b,16,b),one('pipe')));a,b=w(1.4);o.append(box((a,16-13.4*k,a),(b,16-11*k,b),one('bell')));return o
def stairs(t): return [box((0,0,0),(16,8,16),one(t)),box((0,8,0),(16,16,8),one(t))]
def slab(t): return [box((0,0,0),(16,8,16),one(t))]
def fence(t): return [box((6,0,6),(10,16,10),one(t)),box((10,12,7),(16,15,9),one(t)),box((10,6,7),(16,9,9),one(t))]
def fence2(t): return [box((6,0,6),(10,16,10),one(t)),box((0,12,7),(6,15,9),one(t)),box((0,6,7),(6,9,9),one(t))]
B={}
for o in range(0,16,4):
    for e in range(o+4,17,4):
        for t in('sail0','sail1','sail2','sail_hem'): B[f'{t}@{o}_{e}']=[box((o,0,0),(e,16,16),one(t))]
for i in range(4):
    B[f'windstone{i}']=cube(f'windstone{i}',f'windstone_top{i}');B[f'humstone{i}']=cube(f'humstone{i}')
    B[f'felt{i}']=cube(f'felt_side{i%3}',f'felt_top{i}','clay');B[f'moss{i}']=cube(f'moss_side{i%3}',f'moss_top{i}','silt')
for n in 'windstone_chipped windstone_smooth windstone_bricks clay mica_sand sail_planks knot_planks knot_leaves ancient_plate humstone_chipped humstone_smooth humstone_bricks silt porcelain_crumb bell_planks tube_planks cup cup_heart ringing_copper_ore grey_porcelain_ore ancient_tile'.split(): B[n]=cube(n)
B['wind_mica_ore']=cube('wind_mica_ore','windstone_top0');B['cable_ore']=cube('cable_ore','windstone_top0')
for n in('sail_log','knot_log','bell_log'):
    s,t=n,n+'_top';B[n]=cube(s,t);B[n+'_x']=[box((0,0,0),(16,16,16),dict(e=t,w=t,s=s+'~',n=s+'~',u=s+'~',d=s+'~'))];B[n+'_z']=[box((0,0,0),(16,16,16),dict(e=s+'~',w=s+'~',s=t,n=t,u=s,d=s))]
B['yard']=[box((3,0,0),(9,6,16),dict(e='sail_log~',w='sail_log~',s='sail_log_top',n='sail_log_top',u='sail_log',d='sail_log'))]
B['twig']=[box((6,0,6),(10,16,10),one('bell_log'))]
B['cup_rim']=[box((0,0,0),(16,16,16),dict(e='cup_rim',w='cup_rim',s='cup_rim',n='cup_rim'))]
B['ancient_grate']=[box((0,0,7),(16,16,9),one('ancient_grate'))]
B['ancient_column']=cube('ancient_column','ancient_column_top');B['drum']=[box((0,0,0),(16,16,16),dict(e='drum_side',w='drum_side',s='drum_end',n='drum_end',u='drum_side',d='drum_side'))]
B['tube_log']=tub('tube_log','tube_in');B['pipe']=tub('pipe','pipe_in',2)
for i,k in enumerate((.5,.75,1.12)): B[f'bell{i}']=bell(k)
for n in('plume','amber_buds','lantern_shroom','string_grass','sporer'): B[n]=cross(n)
B['anchor_vine']=[box((0,0,.6),(16,16,1),dict(s='anchor_vine',n='anchor_vine'))]
B['water1']=[box((0,0,0),(16,14,16),dict(u='water1',e='water1',s='water1',w='water1',n='water1'))];B['water2']=[box((0,0,0),(16,14,16),one('water2'))]
B['man_b']=[box((4,0,5),(12,16,11),one('man'))];B['man_t']=[box((4,8,4),(12,16,12),one('man_h')),box((3,0,5),(13,8,11),one('man_s'))]
for w in('sail','knot','bell','tube'):
    p=w+'_planks';B[w+'_stairs']=stairs(p);B[w+'_fence']=fence(p);B[w+'_fence2']=fence2(p);B[w+'_slab']=slab(p)
    for h in 'tb': B[f'{w}_door_{h}']=[box((0,0,11),(16,16,14),{**one(p),'s':f'{w}_door_{h}','n':f'{w}_door_{h}'})]
FULL={n for n,m in B.items() if len(m)==1 and m[0][0]=='box' and m[0][1]==(0,0,0) and m[0][2]==(16,16,16) and n not in('knot_leaves','cup_rim') and len(m[0][3])==6}
def mesh(w):
    o=[];solid={p for p,n in w.items() if n in FULL}
    for (X,Y,Z),n in w.items():
        for m in B[n]:
            if m[0]=='x':
                for a,b in(((.1,.1),(.9,.9)),((.1,.9),(.9,.1))):
                    P=[(X+a[0],Y+1,Z+a[1]),(X+b[0],Y+1,Z+b[1]),(X+b[0],Y,Z+b[1]),(X+a[0],Y,Z+a[1])];o.append((np.ravel(P),(0,0,16,0,16,16,0,16),(1.05,)*4,(0,1,0),ID[m[1]]))
                continue
            _,a,b,tx=m;x0,y0,z0=a;x1,y1,z1=b
            for f,t in tx.items():
                d=D[f];full=n in FULL
                if full and (X+d[0],Y+d[1],Z+d[2]) in solid: continue
                if n[:5]=='water' and w.get((X+d[0],Y+d[1],Z+d[2]),'')==n: continue
                if f in'ew':
                    x=x1 if f=='e' else x0;za,zb=(z1,z0) if f=='e' else (z0,z1);P=[(x,y1,za),(x,y1,zb),(x,y0,zb),(x,y0,za)];u=(16-z1,16-z0) if f=='e' else(z0,z1);v=(16-y1,16-y0)
                elif f in'sn':
                    z=z1 if f=='s' else z0;xa,xb=(x0,x1) if f=='s' else (x1,x0);P=[(xa,y1,z),(xb,y1,z),(xb,y0,z),(xa,y0,z)];u=(x0,x1) if f=='s' else(16-x1,16-x0);v=(16-y1,16-y0)
                else:
                    y=y1 if f=='u' else y0;P=[(x0,y,z0),(x1,y,z0),(x1,y,z1),(x0,y,z1)];u=(x0,x1);v=(z0,z1)
                uv=(u[0],v[0],u[1],v[0],u[1],v[1],u[0],v[1])
                if t[-1]=='~': t=t[:-1];uv=sum(((c,e) for e,c in zip(uv[::2],uv[1::2])),())
                sh=[1.28 if n[:4]=='sail' and '@' in n else 1.]*4
                if full:
                    for k,q in enumerate(P):
                        s=[(1 if c>8 else -1) for c in q];ax=[i for i in range(3) if d[i]==0];c0=[X+d[0],Y+d[1],Z+d[2]];A=list(c0);A[ax[0]]+=s[ax[0]];C=list(c0);C[ax[1]]+=s[ax[1]];E=list(A);E[ax[1]]+=s[ax[1]]
                        i,j,l=tuple(A) in solid,tuple(C) in solid,tuple(E) in solid;sh[k]=[1,.84,.7,.56][3 if i and j else i+j+l]
                o.append((np.array([(X+q[0]/16,Y+q[1]/16,Z+q[2]/16) for q in P]).ravel(),uv,sh,d,ID[t]))
    a=np.zeros(len(o),DT)
    for i,r in enumerate(o): a[i]=r
    return a
def render(w,W,H_,eye,at,fov,ss=2,sun=(.5,.75,.42),lit=(.62,.58,.5),amb=(.56,.58,.62),fog=(0,0,0),f=(1e6,2e6),bloom=1.):
    q=mesh(w);eye=np.array(eye,'f4');at=np.array(at,'f4');F=at-eye;F/=np.linalg.norm(F);Rr=np.cross(F,(0,1,0));Rr/=np.linalg.norm(Rr);U=np.cross(Rr,F)
    sun=np.array(sun,'f4');sun/=np.linalg.norm(sun);p=q['p'].reshape(-1,3);c=(p.min(0)+p.max(0))/2;rad=np.linalg.norm(p.max(0)-p.min(0))/2
    w2,h2=W*ss,H_*ss;out=np.zeros((h2,w2,4),np.uint8);gl=np.zeros((h2,w2,3),np.uint8);P=lambda v:np.ascontiguousarray(np.array(v,'f4')).ctypes.data_as(ctypes.c_void_p);fl=ctypes.c_float
    keep=[np.ascontiguousarray(np.array(v,'f4')) for v in(eye,Rr,U,F,sun,c,lit,amb,fog)];k=[v.ctypes.data_as(ctypes.c_void_p) for v in keep]
    L.draw(q.ctypes.data_as(ctypes.c_void_p),len(q),ATLAS.ctypes.data_as(ctypes.c_void_p),k[0],k[1],k[2],k[3],fl(h2/2/tan(radians(fov)/2)),w2,h2,k[4],k[5],fl(rad),k[6],k[7],k[8],fl(f[0]),fl(f[1]),out.ctypes.data_as(ctypes.c_void_p),gl.ctypes.data_as(ctypes.c_void_p))
    o=out.astype(np.uint16);o[...,:3]=o[...,:3]*(o[...,3:]//255);o=cv2.resize(o.astype(np.uint8),(W,H_),interpolation=cv2.INTER_AREA)
    g=cv2.resize(gl,(W//4,H_//4),interpolation=cv2.INTER_AREA);g=cv2.addWeighted(cv2.GaussianBlur(g,(0,0),2.5),.55*bloom,cv2.GaussianBlur(g,(0,0),8),.6*bloom,0);return o,cv2.resize(g,(W,H_))
