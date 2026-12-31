"""Contact sheet of models/animations (needs the preview rasteriser pv.py)."""
import sys, math, numpy as np
sys.path.insert(0, '/home/claude/gen2'); import pv
from PIL import Image
from models2 import ALL, effects
_n = [0]
def tid(im):
    a = np.array(im).astype(np.float32); A = pv.AT; k = f'mem{_n[0]}'; _n[0] += 1; A.ix[k] = len(A.off); A.off.append(A.n); A.wh.append((a.shape[1], a.shape[0])); A.dat.append(a.reshape(-1, 4)); A.n += len(A.dat[-1]); al = a[..., 3]; A.kind.append(int(((al > 25)&(al < 247)).mean() > .02)); return A.ix[k]
def addmodel(s, m, pose, M, light=1.0):
    if not hasattr(m, 'uv'): m.bake()
    if not hasattr(m, 'tid'):
        t = np.array(m.tex).astype(float)
        if m.glow: g = np.array(m.glow).astype(float); a = g[..., 3:]/255; t[..., :3] = np.clip(t[..., :3]+g[..., :3]*a*.55, 0, 255)
        m.tid = tid(Image.fromarray(t.astype('uint8')))
        pv.AT.kind[m.tid] = int(m.name.startswith('fx_') or m.name in ('tidan', 'scorpion'))
    W = m.world(pose); L = np.array([.35, .85, .4]); L /= np.linalg.norm(L); out = []
    for (b, P, mat, w, h, two), (u0, v0, u1, v1) in zip(m.quads, m.uv):
        q = (np.c_[P, np.ones(4)]@(M@W[b]).T)[:, :3]; n = -np.cross(q[1]-q[0], q[3]-q[0]); ln = np.linalg.norm(n); n = n/(ln+1e-9); sh = .60+.36*max(0, n@L)+.14*max(0, n@V2)
        s.add(q, np.array([(u0, v0), (u1, v0), (u1, v1), (u0, v1)]), m.tid, np.full(4, (sh if not m.name.startswith('fx_') else 1)*light))
V2 = np.array([-.6, .25, -.75]); V2 = V2/np.linalg.norm(V2)
def pose(m, anim, t): ln, loop, fn = m.anims[anim]; t = t % ln if loop else min(t, ln); return fn(t/ln, t)
def base(sc=1, yaw=0, pos=(0, 0, 0)): a = math.radians(yaw); M = np.eye(4); M[:3, :3] = np.array([[C(a), 0, S(a)], [0, 1, 0], [-S(a), 0, C(a)]])*sc/16; M[:3, 3] = pos; return M
S, C = math.sin, math.cos
def shot(m, anim, t, yaw=150, S_=(420, 420), fit=None):
    s = pv.Scene(); addmodel(s, m, pose(m, anim, t), base(1, yaw)); P = np.array(s.P).reshape(-1, 3); f = fit or max(np.ptp(P[:, 1]), np.ptp(P[:, 0])*.95, 1.2); c = P.mean(0) if not fit else np.array([0, fit*.42, 0]); c = (P.min(0)+P.max(0))/2 if not fit else c
    return s.render(tuple(c+np.array([0, f*.28, f*1.75])), tuple(c), S_, 38, bg=(58, 62, 82), ss=2)
if __name__ == '__main__':
    names = sys.argv[1].split(','); rows = []
    for n in names:
        m = ALL[n](); its = [a.split(':') for a in sys.argv[2:]] or [('idle', '0', '205'), ('idle', '20', '330')]+[(a, str(int(m.anims[a][0]*.45)), '215') for a in list(m.anims)[2:8]]; rows.append([shot(m, a[0], int(a[1]), int(a[2]) if len(a) > 2 else 205) for a in its])
    w = max(map(len, rows)); im = Image.new('RGB', (420*min(w, 4), 420*sum((len(r)+3)//4 for r in rows))); y = 0
    for r in rows:
        for i, x in enumerate(r): im.paste(x, (i % 4*420, y+i//4*420))
        y += 420*((len(r)+3)//4)
    im.save('/home/claude/gen2/look.png')
