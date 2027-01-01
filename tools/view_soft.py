#!/usr/bin/env python3
"""Просмотр робота без видеокарты и на Windows (вместо view_mech.py): python tools/view_soft.py out.png "parts:levels:left" [ракурс поле=число ...] [-- ракурс поле=число ...]
parts - десятичное число из Build.parts(), 0 вместо него = Build.START. ракурс = поворот,наклон[,масштаб[,высота центра]]. inside=1 нельзя."""
import sys,os,subprocess,tempfile,math,numpy as np
from PIL import Image
R=os.path.dirname(os.path.dirname(os.path.abspath(__file__)));J=R+'/mechforge/src/main/java/com/proxydeniqa/mechforge/';C=tempfile.gettempdir()+'/mech_soft';os.makedirs(C,exist_ok=True)
F=[J+f'{n}.java' for n in 'Build Legacy MechTuning Limbs Boarding Upgrade Price Titans LairPlan Patina Skill Flight'.split()]+[J+f'client/{n}.java' for n in 'Rig Decor Worker Frames Heads Hands Backs MechPose MechGeometry'.split()]+[R+'/tools/view/MDump.java']
p=subprocess.run(['javac','-encoding','UTF-8','-nowarn','-d',C]+F,capture_output=True,text=True,encoding='utf8',errors='replace')
if p.returncode: sys.exit(p.stderr[:4000])
T=np.asarray(Image.open(R+'/mechforge/src/main/resources/assets/mechforge/textures/entity/mech.png').convert('RGBA')).astype('f4');N=T.shape[0]
def rot(y,x):
    y,x=math.radians(y),math.radians(x);return np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])@np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
def draw(build,view,pose,w=640,h=640,ss=2):
    b=build.split(':');b[0]=b[0] if b[0]!='0' else str(0|1<<4|2<<8|5<<16);build=':'.join(b if len(b)>2 else [b[0],b[1] if len(b)>1 else '0','1'])
    r=subprocess.run(['java','-Dstdout.encoding=UTF-8','-cp',C,'com.proxydeniqa.mechforge.client.MDump',build,'F2F4F8','C05A20','FFE94A','0']+pose,capture_output=True,text=True,encoding='utf8',errors='replace')
    if r.returncode: sys.exit(r.stderr[-2000:])
    q=np.array([l.split() for l in r.stdout.strip().split('\n')],'f4');v=view+[4.6,32][len(view)-2:];M=rot(v[0]+180,v[1]);k=v[2]*w/480*ss;W,H=w*ss,h*ss
    col=np.zeros((H,W,3),'f4')+np.array((118,134,150));zb=np.full((H,W),-1e9);L=[np.array(l)/np.linalg.norm(l) for l in((.2,1,-.7),(-.2,1,.7))]
    for f in q:
        P=(f[:12].reshape(4,3)-[0,v[3],0])@M.T;uv=f[12:20].reshape(4,2)*N;n=f[20:23];l=min(1,.4+.6*max(0,n@L[0])+.6*max(0,n@L[1]));l=max(l,f[23])
        for t in((0,1,2),(0,2,3)):
            a,b2,c=P[list(t)];s=np.array([[W/2+p[0]*k,H/2-p[1]*k] for p in(a,b2,c)]);d=(s[1,1]-s[2,1])*(s[0,0]-s[2,0])+(s[2,0]-s[1,0])*(s[0,1]-s[2,1])
            if abs(d)<1e-3: continue
            x0,y0=np.maximum(np.floor(s.min(0)).astype(int),0);x1,y1=np.minimum(np.ceil(s.max(0)).astype(int)+1,(W,H))
            if x1<=x0 or y1<=y0: continue
            gx,gy=np.meshgrid(np.arange(x0,x1)+.5,np.arange(y0,y1)+.5);A=((s[1,1]-s[2,1])*(gx-s[2,0])+(s[2,0]-s[1,0])*(gy-s[2,1]))/d;B=((s[2,1]-s[0,1])*(gx-s[2,0])+(s[0,0]-s[2,0])*(gy-s[2,1]))/d;D=1-A-B
            z=A*a[2]+B*b2[2]+D*c[2];ok=(A>=-1e-4)&(B>=-1e-4)&(D>=-1e-4)&(z>zb[y0:y1,x0:x1]);u=A[...,None]*uv[t[0]]+B[...,None]*uv[t[1]]+D[...,None]*uv[t[2]];tx=T[u[...,1].astype(int).clip(0,N-1),u[...,0].astype(int).clip(0,N-1)];ok&=tx[...,3]>100
            zb[y0:y1,x0:x1][ok]=z[ok];col[y0:y1,x0:x1][ok]=(tx[...,:3]*f[24:27]*l)[ok]
    print('граней',len(q));return Image.fromarray(col.clip(0,255).astype('u1')).resize((w,h),Image.BOX)
if __name__=='__main__':
    out,build=sys.argv[1:3];sh=[[]]
    for a in sys.argv[3:]:
        if a=='--': sh.append([])
        else: sh[-1].append(a)
    im=[draw(build,[float(x) for x in s[0].split(',')],s[1:]) for s in sh];o=Image.new('RGB',(640*len(im),640))
    for i,x in enumerate(im): o.paste(x,(640*i,0))
    o.save(out)
