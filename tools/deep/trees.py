"""Форма деревьев. Ветер дует в +X. Эти же правила потом перенести в Java (генерация мира)."""
import numpy as np
from math import *
def line(w,a,b,n):
    a=np.array(a,float);b=np.array(b,float);k=int(abs(b-a).max())+1
    for i in range(k+1):
        p=a+(b-a)*i/k;w[tuple(int(round(v)) for v in p)]=n
def sail_tree(w,x,y,z,h,seed):
    r=np.random.default_rng(seed);c=lambda t:(x+h*.30*t**2.1-h*.05*sin(t*pi),y+h*t,z+sin(t*4+seed)*.8)
    th=2 if h>18 else 1
    for i in range(h*2+1):
        t=i/h/2;p=c(t);q=th if t<.55 else 1
        for a in range(q):
            for b in range(q): w[int(round(p[0]))+a,int(round(p[1])),int(round(p[2]))+b]='sail_log'
    if th==2:
        for a,b in((-1,0),(2,1),(0,-1),(1,2)): w[x+a,y,z+b]='sail_log';w[x+a,y+(a<0),z+b]='sail_log'
    # реи поперёк ветра (вдоль Z), полотнища надуты по ветру (в +X) до 3 блоков
    lv=[(.98,.26,.18,0),(.80,.48,.25,0),(.55,.66,.28,1)] if h>18 else [(.97,.42,.30,0),(.67,.66,.34,0)]
    for k,(t,wd,ht,big) in enumerate(lv):
        p=c(t);W=max(2,int(h*wd/2));HH=max(4,int(h*ht));yy=int(round(p[1]));xx=int(round(p[0]))+(2 if big and th==2 else 1);zz=int(round(p[2]))
        for i in range(-W,W+1): w[xx,yy,zz+i]='yard'
        for i in range(-W,W+1):
            u=i/(W+.5);n=int(round(HH*(1-.55*abs(u)**1.7)))+(1 if (i+k)%3==0 else 0)
            f=lambda v:.3+min(2.6,HH*.34)*sin(pi*min(1,.04+.80*v))*(1-u*u*.75)
            for j in range(n): # полотно без щелей: блок закрывает весь ход ткани по высоте своей клетки
                e=sorted((f(j/HH),f((j+1)/HH)));lo=round(e[0]*4)/4;hi=max(lo,round(e[1]*4)/4-.25)+.25
                for cx in range(int(lo),int(ceil(hi))):
                    q=(xx+cx,yy-1-j,zz+i);o0=int(max(0,lo-cx)*16);o1=int(min(1,hi-cx)*16)
                    if o1>o0 and q not in w: w[q]=f"{'sail_hem' if j==n-1 else 'sail%d'%r.integers(0,3)}@{o0}_{o1}"
def knot_tree(w,x,y,z,seed):
    r=np.random.default_rng(seed);p=np.array([x,y,z],float);n=r.integers(5,8);P=[]
    for i in range(n):
        q=tuple(int(round(v)) for v in p);w[q]='knot_log' if i<2 else 'knot_log_x';P.append(q);p+=(.35,1,0) if i<2 else (1,.35*(i%2),r.choice([-.5,0,.5]))
    for q in P[2:]+[tuple(int(round(v)) for v in p)]:
        R=r.choice([1.5,2.,2.3])
        for a in range(-2,3):
            for b in range(-1,4):
                for c in range(-2,3):
                    if a*a*.6+(b-.6)**2*2.2+c*c*.8<R*R*.75*r.uniform(.7,1.1): w.setdefault((q[0]+a,q[1]+b,q[2]+c),'knot_leaves')
def cup(w,x,y,z,r,h):
    """Чаша вниз: y - верх."""
    for j in range(h):
        R=r*(.45+.55*sin(pi/2*(j+.6)/h));
        for a in range(-r-1,r+2):
            for b in range(-r-1,r+2):
                d=hypot(a,b)
                if d<R+.3 and (d>R-.8 or j==0): w[x+a,y-j,z+b]='cup'
    for a in range(-r-1,r+2):
        for b in range(-r-1,r+2):
            d=hypot(a,b)
            if r-.8<d<r+.3: w[x+a,y-h,z+b]='cup_rim'
    w[x,y-1,z]='twig';w[x,y-h+1,z]='twig';w[x,y-h,z]='cup_heart'
def bell_tree(w,x,y,z,h,seed,cups):
    r=np.random.default_rng(seed)
    for j in range(h):
        t=j/h;R=.75+1.6*max(0,1-t*5)**1.5+(.0 if t>.6 else .35);cx=x+1.3*sin(t*3+seed)
        for a in range(-3,4):
            for b in range(-3,4):
                if hypot(a-(cx-round(cx)),b)<=R: w[int(round(cx))+a,y+j,z+b]='bell_log'
    cx=int(round(x+1.3*sin(3+seed)))
    for an,L,drop,rr,hh,at in cups:
        dx,dz=cos(an),sin(an);y0=y+int(h*at);pv=(cx,y0,z)
        for i in range(1,9):
            t=i/8;q=(cx+dx*L*t,y0+h*.13*sin(pi*t*.8)-0*t,z+dz*L*t);line(w,pv,q,'bell_log');pv=q
        ex,ey,ez=(int(round(v)) for v in pv)
        for k in range(1,drop+1): w[ex,ey-k,ez]='twig'
        cup(w,ex,ey-drop-1,ez,rr,hh)
def tube_tree(w,x,y,z,seed):
    r=np.random.default_rng(seed)
    for a,b,h in((0,0,9),(1,0,6),(0,1,7),(-1,0,4),(0,-1,5),(1,1,3),(-1,1,2)):
        for j in range(max(1,h+r.integers(-1,2))): w[x+a,y+j,z+b]='tube_log'
