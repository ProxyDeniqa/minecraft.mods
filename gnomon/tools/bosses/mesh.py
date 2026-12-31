"""Small modelling kit: tapered solids on bones, one painted texture atlas per model. 16 units = 1 block, front = -Z."""
import numpy as np, math, zlib
from PIL import Image
def V(*a): return np.array(a, float)
def rotm(rx, ry, rz):
    a, b, c = map(math.radians, (rx, ry, rz))
    X = np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]]); Y = np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]]); Z = np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]])
    return Y @ X @ Z
class Model:
    def __init__(s, name, density=2.0, scale=1.0):
        s.name, s.d, s.scale = name, density, scale; s.bones = []; s.ix = {}; s.quads = []; s.anims = {}
    def bone(s, n, parent=None, pivot=(0,0,0)):
        s.ix[n] = len(s.bones); s.bones.append((n, s.ix[parent] if parent else -1, V(*pivot))); return n
    def quad(s, bone, P, mat, two=False, wh=None):
        P = np.array(P, float); w = wh[0] if wh else (np.linalg.norm(P[1]-P[0])+np.linalg.norm(P[2]-P[3]))/2; h = wh[1] if wh else (np.linalg.norm(P[3]-P[0])+np.linalg.norm(P[2]-P[1]))/2
        if max(w, h) < .05: return
        s.quads.append((s.ix[bone], P, mat, w, h, two))
    def solid(s, bone, B, T, mat, mats=None):
        """B, T: bottom and top rings, corners ordered (-x,-z),(+x,-z),(+x,+z),(-x,+z)."""
        m = mats or {}; g = lambda f: m.get(f, mat)
        s.quad(bone, [T[1],T[0],B[0],B[1]], g('n')); s.quad(bone, [T[3],T[2],B[2],B[3]], g('s')); s.quad(bone, [T[2],T[1],B[1],B[2]], g('e')); s.quad(bone, [T[0],T[3],B[3],B[0]], g('w'))
        s.quad(bone, [T[0],T[1],T[2],T[3]], g('u')); s.quad(bone, [B[3],B[2],B[1],B[0]], g('d'))
    def box(s, bone, c, size, mat, top=None, shift=(0,0), rot=None, mats=None):
        """c = centre of the bottom face; top = (w,d) of the upper face."""
        w, h, d = size; tw, td = top or (w, d); c = V(*c); f = lambda w, d, y, ox, oz: [V(x*w/2+ox, y, z*d/2+oz) for x, z in ((-1,-1),(1,-1),(1,1),(-1,1))]
        B, T = f(w, d, 0, 0, 0), f(tw, td, h, *shift)
        if rot: R = rotm(*rot); B, T = [R@p for p in B], [R@p for p in T]
        s.solid(bone, [p+c for p in B], [p+c for p in T], mat, mats)
    def seg(s, bone, a, b, w0, w1, mat, side=None, mats=None):
        """Tapered limb from a to b; widths are numbers or (across, depth)."""
        a, b = V(*a), V(*b); y = b-a; y /= np.linalg.norm(y); x = V(*(side or (1,0,0))); x -= y*(x@y)
        if np.linalg.norm(x) < .1: x = V(0,0,1)-y*y[2]
        x /= np.linalg.norm(x); z = np.cross(x, y); q = lambda w: w if hasattr(w, '__len__') else (w, w)
        r = lambda p, w: [p+x*sx*q(w)[0]/2+z*sz*q(w)[1]/2 for sx, sz in ((-1,-1),(1,-1),(1,1),(-1,1))]
        s.solid(bone, r(a, w0), r(b, w1), mat, mats)
    def chain(s, bone, pts, ws, mat, side=None):
        for i in range(len(pts)-1): s.seg(bone, pts[i], pts[i+1], ws[i], ws[i+1], mat, side)
    # ---- atlas
    def bake(s):
        items = []
        for i, (b, P, mat, w, h, two) in enumerate(s.quads):
            pw, ph = max(2, min(250, round(w*s.d))), max(2, min(250, round(h*s.d))); items.append((ph, pw, i))
        items.sort(reverse=True); A = 256
        area = sum((a+2)*(b+2) for a, b, _ in items)
        while A*A < area*1.12: A *= 2
        while True:
            x = y = row = 0; pos = {}; ok = True
            for ph, pw, i in items:
                if x+pw+2 > A: x, y, row = 0, y+row, 0
                if y+ph+2 > A: ok = False; break
                pos[i] = (x+1, y+1, pw, ph); x += pw+2; row = max(row, ph+2)
            if ok: break
            A *= 2
        tex = np.zeros((A, A, 4), np.float32); glow = np.zeros((A, A, 4), np.float32); s.uv = []
        for i, (b, P, mat, w, h, two) in enumerate(s.quads):
            x, y, pw, ph = pos[i]; n = np.cross(P[1]-P[0], P[3]-P[0]); ny = -n[1]/(np.linalg.norm(n)+1e-9)
            c, g = mat(pw, ph, np.random.RandomState(zlib.crc32(f'{s.name}{i}'.encode())), ny); c = np.clip(c, 0, 255)
            pad = lambda a: np.pad(a, ((1,1),(1,1),(0,0)), 'edge')
            tex[y-1:y+ph+1, x-1:x+pw+1] = pad(c)
            if g is not None: glow[y-1:y+ph+1, x-1:x+pw+1] = pad(np.clip(g, 0, 255))
            s.uv.append(((x)/A, (y)/A, (x+pw)/A, (y+ph)/A))
        s.size = A; s.tex = Image.fromarray(tex.astype('uint8')); s.glow = Image.fromarray(glow.astype('uint8')) if glow.max() > 0 else None
    def data(s):
        bones = [dict(n=n, p=p, v=[round(float(x), 3) for x in v], q=[]) for n, p, v in s.bones]
        for (b, P, mat, w, h, two), (u0, v0, u1, v1) in zip(s.quads, s.uv):
            uv = [(u0,v0),(u1,v0),(u1,v1),(u0,v1)]; f = [round(float(k), 4) for p, t in zip(P, uv) for k in (*p, *t)]; bones[b]['q'] += f
            if two: bones[b]['q'] += [round(float(k), 4) for i in (1,0,3,2) for k in (*P[i], *uv[i])]
        an = {}
        for n, (ln, loop, fn) in s.anims.items():
            ch = {}
            for t in range(ln+1):
                pose = fn(t/ln, t)
                for bn, v in pose.items(): ch.setdefault(bn, {})[t] = v
            o = {}
            for bn, fr in ch.items():
                a = np.array([list(fr.get(t, ()))+[0,0,0,0,0,0,1,1,1][len(fr.get(t, ())):] for t in range(ln+1)], float); e = {}
                if abs(a[:, :3]).max() > .01: e['r'] = [round(float(x), 2) for x in a[:, :3].ravel()]
                if abs(a[:, 3:6]).max() > .01: e['t'] = [round(float(x), 2) for x in a[:, 3:6].ravel()]
                if abs(a[:, 6:]-1).max() > .001: e['s'] = [round(float(x), 3) for x in a[:, 6:].ravel()]
                if e: o[str(s.ix[bn])] = e
            an[n] = dict(len=ln, loop=loop, b=o)
        return dict(scale=s.scale, glow=s.glow is not None, bones=bones, anims=an)
    def world(s, pose):
        M = []
        for n, p, v in s.bones:
            a = list(pose.get(n, ())); a += [0,0,0,0,0,0,1,1,1][len(a):]; L = np.eye(4); L[:3,:3] = rotm(*a[:3])@np.diag(a[6:9]); L[:3,3] = v+V(*a[3:6])-L[:3,:3]@v
            M.append(L if p < 0 else M[p]@L)
        return M
