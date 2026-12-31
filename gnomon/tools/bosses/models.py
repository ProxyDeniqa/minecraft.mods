import math, numpy as np
from mesh import Model, V, rotm
from paint import *
S, C = math.sin, math.cos
TAU = math.tau
def ease(a, b, t): t = max(0, min(1, t)); t = t*t*(3-2*t); return a+(b-a)*t
def track(keys, t):
    keys = [(k, list(v)+[0]*(6-len(v)) if len(v) < 6 else list(v)) for k, v in keys]
    if t <= keys[0][0]: return keys[0][1]
    for (a, x), (b, y) in zip(keys, keys[1:]):
        if t <= b: n = max(len(x), len(y)); x = x+[1]*(n-len(x)); y = y+[1]*(n-len(y)); return [ease(p, q, (t-a)/(b-a)) for p, q in zip(x, y)]
    return keys[-1][1]
def merge(a, b):
    o = dict(a)
    for k, v in b.items():
        if k in o: x, y = list(o[k])+[0]*(6-len(o[k])), list(v)+[0]*(6-len(v)); o[k] = [x[i]+y[i] for i in range(6)]+(x[6:] or y[6:])
        else: o[k] = v
    return o
def clip(m, name, ln, keys, extra=None, loop=False, base=None):
    """keys: bone -> [(tick, (rx,ry,rz,px,py,pz[,sx,sy,sz]))]. base = resting pose used at both ends."""
    def fn(u, t):
        p = {b: track(k, t) for b, k in keys.items()}
        if base: 
            for b, v in base(u, t).items():
                if b not in p: p[b] = v
        return merge(p, extra(u, t)) if extra else p
    m.anims[name] = (ln, loop, fn)
GOLD, GOLD2 = (244, 196, 78), (150, 96, 34)
# =============================================================== humanoid base
def human(name, sk, face_mat, shirt, sleeve, pants, boots, hairc, build=1.0, glove=None, density=2.6, scale=1.18):
    m = Model(name, density, scale); b = build
    m.bone('root'); m.bone('hips', 'root', (0, 16, 0)); m.bone('chest', 'hips', (0, 19, 0)); m.bone('neck', 'chest', (0, 28.5, 0)); m.bone('head', 'neck', (0, 29.5, 0))
    for s, n in ((-1, 'R'), (1, 'L')):
        # model's right hand is at -X because the face looks to -Z ... seen from behind
        x = s*(5.2*b+.4); m.bone('arm'+n, 'chest', (x, 27, 0)); m.bone('fore'+n, 'arm'+n, (x+s*.6, 21.2, 0)); m.bone('hand'+n, 'fore'+n, (x+s*.9, 15.6, 0))
        m.bone('leg'+n, 'hips', (s*2.3*b, 16, 0)); m.bone('shin'+n, 'leg'+n, (s*2.5*b, 8.6, 0)); m.bone('foot'+n, 'shin'+n, (s*2.5*b, 1.8, 0))
        m.seg('arm'+n, (x, 27.6, 0), (x+s*.6, 21, 0), (3.6*b, 3.8*b), (3.0*b, 3.2*b), sleeve); m.seg('fore'+n, (x+s*.6, 21.6, 0), (x+s*.9, 15.8, 0), (3.0*b, 3.1*b), (2.3*b, 2.4*b), sleeve if not glove else glove)
        m.box('hand'+n, (x+s*.9, 13.2, -.1), (2.0*b, 2.8, 2.5*b), skin(sk) if not glove else glove, top=(2.3*b, 2.4*b)); m.seg('hand'+n, (x-s*.1, 15, -.9), (x-s*.4, 13.2, -1.7), 1.0, .8, skin(sk) if not glove else glove)
        m.seg('leg'+n, (s*2.3*b, 16.4, 0), (s*2.5*b, 8.4, 0), (4.3*b, 4.6*b), (3.4*b, 3.7*b), pants); m.seg('shin'+n, (s*2.5*b, 9.1, .1), (s*2.5*b, 2.2, .2), (3.5*b, 3.8*b), (2.7*b, 2.9*b), boots)
        m.box('foot'+n, (s*2.5*b, 0, -.9), (3.2*b, 2.6, 5.8*b), boots, top=(2.8*b, 4.2*b), shift=(0, .7))
    m.box('hips', (0, 14.6, 0), (8.2*b, 5, 4.9*b), pants, top=(7.2*b, 4.4*b)); m.box('chest', (0, 18.6, 0), (7.3*b, 6, 4.4*b), shirt, top=(9.6*b, 5.4*b)); m.box('chest', (0, 24.5, 0), (9.7*b, 4, 5.5*b), shirt, top=(8.2*b, 4.4*b))
    m.box('neck', (0, 27.8, 0), (3, 2.6, 3), skin(sk)); m.box('head', (0, 29.4, 0), (6.6, 2.6, 7), skin(sk), top=(8, 8)); 
    m.quads = [q for q in m.quads if not (q[0] == m.ix['head'])]
    H = [V(x*3.3, 29.2, z*3.4) for x, z in ((-1,-1),(1,-1),(1,1),(-1,1))]; J = [V(x*4, 32.4, z*4) for x, z in ((-1,-1),(1,-1),(1,1),(-1,1))]; T = [V(x*3.9, 37.6, z*3.9) for x, z in ((-1,-1),(1,-1),(1,1),(-1,1))]
    sk_ = skin(sk)
    # one continuous 32 px face over the two front planes
    def part(v0, v1):
        def f(w, h, r, ny):
            H_ = max(2, round(h/(v1-v0))); c, g = face_mat(w, H_, r, ny); a = int(round(v0*H_)); return c[a:a+h], None if g is None else g[a:a+h]
        return f
    m.solid('head', H, J, sk_, dict(n=part(.619, 1))); m.solid('head', J, T, sk_, dict(n=part(0, .619)))
    m.bone('hair', 'head', (0, 36, 3)); return m
def rest(m, breath=1.0, arms=6):
    def f(u, t):
        a = S(u*TAU); return dict(chest=(1.5*a*breath, 0, 0, 0, .12*a, 0), head=(-1.5*a*breath, 0, 0), armR=(2*a, 0, -arms-1.2*a), armL=(2*a, 0, arms+1.2*a), foreR=(10+2*a, 0, 0), foreL=(10+2*a, 0, 0), legR=(0, 0, -2), legL=(0, 0, 2))
    return f
def walkcycle(m, amp=34, lean=6, armamp=26, extra=None, ln=20):
    def f(u, t):
        a = u*TAU; s = S(a); c = C(a); p = dict(root=(0, 0, 0, 0, .7*abs(s)-.4, 0), hips=(0, 6*s, 2*c), chest=(-lean, -10*s, 0), head=(lean*.6, 4*s, 0))
        for k, n in ((1, 'R'), (-1, 'L')): q = k*s; p['leg'+n] = (amp*q, 0, 0); p['shin'+n] = (-max(0, 46*C(a+(0 if k > 0 else math.pi)))*.9-6, 0, 0); p['foot'+n] = (8*q, 0, 0); p['arm'+n] = (-armamp*q, 0, (-7 if n == 'R' else 7)); p['fore'+n] = (24-10*q, 0, 0)
        return merge(p, extra(u, t)) if extra else p
    m.anims['walk'] = (ln, True, f)
def strands(m, parent, name, base, d, n, ln, w0, w1, mat, side=(1, 0, 0), sag=(0, -.12, 0)):
    """A chain of bones for hair, ribbons, tendrils."""
    p = V(*base); d = V(*d)/np.linalg.norm(d); out = []
    for i in range(n):
        b = m.bone(f'{name}{i}', parent if i == 0 else f'{name}{i-1}', p); q = p+d*ln/n; f = lambda k: w0+(w1-w0)*k/n if not hasattr(w0, '__len__') else tuple(a+(c-a)*k/n for a, c in zip(w0, w1)); m.seg(b, p-d*.25, q, f(i), f(i+1), mat, side); out.append(b); p = q; d = d+V(*sag); d /= np.linalg.norm(d)
    return out
def sway(names, u, cyc=1, amp=5, ph=0, ax=0, lag=.7, bias=0):
    o = {}
    for i, n in enumerate(names): v = [0]*3; v[ax] = amp*S(u*TAU*cyc-i*lag+ph)*(.5+.5*i/len(names)*2)+bias; v[2 if ax == 0 else 0] = amp*.35*C(u*TAU*cyc-i*lag+ph); o[n] = v
    return o
# =============================================================== IVA
def iva():
    jade, deep = (74, 142, 118), (30, 62, 66); cream = (240, 234, 214)
    m = human('iva', (246, 216, 190), face((246, 216, 190), (86, 170, 110), (176, 190, 178), 'iva'), cloth(deep, None, (60, 110, 104)), cloth(cream, jade), cloth((44, 50, 66)), cloth((58, 44, 48), (120, 92, 70)), None, .94, scale=1.15)
    hr = hair((214, 224, 210), (96, 160, 116)); s4 = [(255, 170, 200), (255, 214, 90), (232, 110, 40), (150, 220, 255)]
    m.box('head', (0, 36.2, .3), (8.8, 2.4, 8.9), hr, top=(6.6, 6.8)); m.box('head', (0, 29.6, 3.2), (8.7, 7, 2.4), hr, top=(8.8, 2.6)); [m.box('head', (x*4.15, 30.4, .8), (.9, 6.4, 5.4), hr) for x in (-1, 1)]
    for x, l in ((-3.3, 4.4), (-1.6, 3.0), (.3, 2.6), (2.1, 3.3), (3.5, 4.8)): m.seg('head', (x, 37.4, -3.9), (x*1.06, 37.4-l, -4.5), (1.9, .9), (.7, .4), hr)
    for x in (-1, 1): m.seg('head', (x*4.2, 35.5, -2.6), (x*4.5, 27.4, -3.4), (1.2, 1.5), (.5, .6), hr)
    m.box('head', (0, 35.0, 4.3), (3, 3, 2), cloth((200, 80, 70), GOLD)); tail = strands(m, 'head', 'tail', (0, 36, 5), (0, -.35, 1), 6, 25, (3.6, 2.6), (1.4, 1.1), hr, sag=(0, -.26, -.02))
    # wide straw hat pushed back on the shoulders
    m.bone('hat', 'chest', (0, 27, 3)); straw = sand()
    for k in range(8): a, b = k*TAU/8, (k+1)*TAU/8; m.quad('hat', [V(0, 26.5, 6.4), V(0, 26.5, 6.4)+V(.01, 0, 0), V(6.8*S(b), 24+6.8*C(b), 4.0), V(6.8*S(a), 24+6.8*C(a), 4.0)], straw, True, (5, 7))
    # layered open coat: four seasonal panels
    coat = [cloth(cream, tuple(c*.8 for c in q)) for q in s4]
    for i, (x, z, ry) in enumerate(((-2.6, -2.7, 0), (2.6, -2.7, 0), (-2.6, 2.6, 0), (2.6, 2.6, 0))):
        f = z < 0; b = strands(m, 'hips', f'coat{i}', (x, 18.4, z), (x*.045, -1, z*.10), 3, 13.5, (5.0, .7), (6.6, .5), coat[i], sag=(0, 0, 0))
    m.box('hips', (0, 17.2, 0), (8.0, 2.4, 5.2), cloth((190, 74, 66), GOLD)); m.box('hips', (0, 16.4, 3.1), (4, 4, 1.6), cloth((190, 74, 66), GOLD))
    m.seg('chest', (-3.9, 27.6, -2.6), (1.2, 18.6, -2.8), (2.2, .6), (2.2, .6), cloth(cream, jade)); m.seg('chest', (3.9, 27.6, -2.7), (-1.2, 18.6, -3.0), (2.2, .6), (2.2, .6), cloth(cream, jade))
    for s, n in ((-1, 'R'), (1, 'L')): x = s*6.6; m.seg('arm'+n, (x-s*1.2, 28.2, 0), (x, 24.6, 0), (4.4, 4.7), (4.9, 5.2), coat[0 if s < 0 else 1]); m.seg('fore'+n, (x-s*.5, 21.4, 0), (x-s*.2, 15.4, .8), (3.8, 4.4), (5.0, 7.4), coat[2 if s < 0 else 3])
    # odachi: the blade is painted with four seasons
    m.bone('sword', 'handR', (-6.3, 14.2, 0)); X = -6.3
    m.seg('sword', (X, 14.2, 7), (X, 14.2, -3.4), (1.1, 1.3), (1.1, 1.3), cloth((40, 46, 60), None, (220, 200, 140))); m.seg('sword', (X, 14.2, 7.0), (X, 14.2, 8.4), 1.6, 1.3, metal(GOLD, rivets=False)); m.box('sword', (X, 12.2, -3.9), (4.0, 4.0, .9), metal(GOLD, rivets=False))
    P = [(X, 14.2+.0016*(k*4.8)**2, -4.4-k*4.8) for k in range(8)]
    for k in range(7): m.seg('sword', P[k], P[k+1], (.55, 2.5-.06*k), (.5, 2.4-.06*k) if k < 6 else (.2, .4), steel(tuple(min(255, c*.45+140) for c in s4[k//2 if k < 7 else 3]), tuple(c*.55 for c in s4[min(3, k//2)]), s4[min(3, k//2)]))
    ct = [f'coat{i}{j}' for i in range(4) for j in range(3)]
    def ex(u, t, k=1, c=1): o = sway(tail, u, c, 5*k, 0, 0, .7, 0); [o.update(sway([f'coat{i}{j}' for j in range(3)], u, c, 3.5*k, i*1.4, 0, .6, (-1 if i < 2 else 1)*2)) for i in range(4)]; return o
    guard = lambda u, t: merge(rest(m)(u, t), dict(armR=(24, 0, -10), foreR=(46, 0, 0), handR=(-62, 0, 0), sword=(0, 0, 0)))
    m.anims['idle'] = (60, True, lambda u, t: merge(guard(u, t), ex(u, t))); walkcycle(m, 38, 12, 16, lambda u, t: merge(dict(armR=(18, 0, -14), handR=(-55, 0, 0)), ex(u, t, 2.2, 1)))
    g0 = lambda a: [(0, a[0])]+a[1:]; I = dict(armR=(24, 0, -16), foreR=(56, 0, 0), handR=(-62, 0, 0), armL=(0, 0, 6), foreL=(10, 0, 0), chest=(0,), hips=(0,), root=(0,), legR=(0, 0, -2), legL=(0, 0, 2), shinR=(0,), shinL=(0,), head=(0,))
    def act(name, ln, keys, k=2.4): clip(m, name, ln, {b: [(0, I.get(b, (0,)))]+v+[(ln, I.get(b, (0,)))] for b, v in keys.items()}, lambda u, t: ex(u, t, k, max(1, round(ln/26))), base=guard)
    act('spring', 26, dict(root=[(8, (0, 0, 0, 0, -3, 2)), (12, (0, 0, 0, 0, -1, -4)), (20, (0, 0, 0, 0, -1, -2))], hips=[(8, (0, -46, 0)), (13, (0, 38, 0)), (20, (0, 30, 0))], chest=[(8, (-16, -40, 0)), (13, (-14, 46, 0)), (20, (-8, 36, 0))], armR=[(8, (70, -70, -30)), (13, (84, 60, 10)), (20, (70, 70, 0))], foreR=[(8, (70, 0, 0)), (13, (8, 0, 0)), (20, (14, 0, 0))], handR=[(8, (-20, 0, 0)), (13, (4, 0, 0)), (20, (-10, 0, 0))], armL=[(8, (50, 0, 10)), (13, (-40, 0, 40))], legR=[(8, (-30, 0, -4)), (13, (46, 0, -4)), (20, (34, 0, -4))], shinR=[(8, (-40, 0, 0)), (13, (-44, 0, 0)), (20, (-34, 0, 0))], legL=[(8, (36, 0, 4)), (13, (-36, 0, 4)), (20, (-28, 0, 4))], shinL=[(8, (-50, 0, 0)), (13, (-14, 0, 0))]))
    clip(m, 'summer', 34, dict(root=[(0, (0,)), (9, (0, 60, 0, 0, -3, 0)), (13, (0, 0, 0, 0, 4, 0)), (26, (0, -720, 0, 0, 5, 0)), (30, (0, -720, 0, 0, -1, 0)), (34, (0, -720, 0))], armR=[(0, I['armR']), (9, (80, -60, -40)), (13, (86, -10, -50)), (26, (86, -10, -50)), (34, I['armR'])], foreR=[(0, I['foreR']), (9, (50, 0, 0)), (13, (4, 0, 0)), (26, (4, 0, 0)), (34, I['foreR'])], handR=[(0, I['handR']), (11, (0, 0, 0)), (26, (0, 0, 0)), (34, I['handR'])], armL=[(0, (0, 0, 6)), (13, (20, 0, 78)), (26, (20, 0, 78)), (34, (0, 0, 6))], legR=[(0, (0, 0, -2)), (13, (30, 0, -10)), (26, (30, 0, -10)), (34, (0, 0, -2))], shinR=[(0, (0,)), (13, (-70, 0, 0)), (26, (-70, 0, 0)), (34, (0,))], legL=[(0, (0, 0, 2)), (13, (-14, 0, 6)), (26, (-14, 0, 6)), (34, (0, 0, 2))]), lambda u, t: {**{n: (0, 0, 0) for n in ct}, **{f'coat{i}{j}': ((-1 if i < 2 else 1)*(-34 if 12 < t < 28 else -4)*(1 if j == 0 else .3)*-1, 0, 0) for i in range(4) for j in range(3)}, **sway(tail, u, 1, 6, 0, 0, .5, -14 if 12 < t < 28 else 0)}, base=guard)
    act('autumn', 40, dict(chest=[(8, (-6, -44, 0)), (12, (-8, 44, 0)), (18, (-6, 40, 0)), (22, (-8, -44, 0)), (28, (14, 0, 0)), (32, (-30, 0, 0))], hips=[(8, (0, -20, 0)), (12, (0, 20, 0)), (22, (0, -20, 0)), (30, (0, 0, 0))], armR=[(8, (90, -60, -20)), (12, (80, 60, 0)), (18, (90, 66, 0)), (22, (80, -60, -30)), (28, (178, 0, -12)), (32, (56, 0, -8))], foreR=[(8, (40, 0, 0)), (12, (6, 0, 0)), (22, (6, 0, 0)), (28, (40, 0, 0)), (32, (4, 0, 0))], handR=[(8, (0,)), (32, (10, 0, 0))], armL=[(12, (-20, 0, 50)), (22, (20, 0, 20)), (28, (170, 0, 14)), (32, (50, 0, 6))], legR=[(12, (24, 0, -4)), (22, (-18, 0, -4)), (32, (34, 0, -4))], shinR=[(12, (-24, 0, 0)), (32, (-40, 0, 0))], legL=[(12, (-18, 0, 4)), (22, (24, 0, 4)), (32, (-30, 0, 4))]))
    act('winter', 46, dict(root=[(14, (0, 0, 0, 0, 1, 0)), (22, (0, 0, 0, 0, 12, 0)), (27, (0, 0, 0, 0, -7, 0)), (38, (0, 0, 0, 0, -7, 0))], chest=[(16, (18, 0, 0)), (22, (22, 0, 0)), (27, (-38, 0, 0)), (38, (-34, 0, 0))], armR=[(16, (172, 0, -10)), (22, (180, 0, -10)), (27, (52, 0, 8)), (38, (52, 0, 8))], foreR=[(16, (34, 0, 0)), (27, (10, 0, 0)), (38, (10, 0, 0))], handR=[(16, (20, 0, 0)), (27, (-58, 0, 0)), (38, (-58, 0, 0))], armL=[(16, (168, 0, 12)), (27, (50, 0, -8)), (38, (50, 0, -8))], foreL=[(16, (30, 0, 0)), (27, (20, 0, 0))], legR=[(22, (50, 0, -6)), (27, (88, 0, -6)), (38, (88, 0, -6))], shinR=[(22, (-70, 0, 0)), (27, (-90, 0, 0)), (38, (-90, 0, 0))], legL=[(22, (-10, 0, 4)), (27, (-14, 0, 4)), (38, (-14, 0, 4))], shinL=[(22, (-50, 0, 0)), (27, (-78, 0, 0)), (38, (-78, 0, 0))], head=[(16, (-10, 0, 0)), (27, (22, 0, 0)), (38, (8, 0, 0))]))
    act('intro', 60, dict(root=[(1, (0, 0, 0, 0, -7, 0)), (24, (0, 0, 0, 0, -7, 0)), (38, (0,))], chest=[(1, (-30, 0, 0)), (24, (-32, 0, 0)), (38, (4, 0, 0))], head=[(1, (-24, 0, 0)), (24, (-24, 0, 0)), (38, (0,))], legR=[(1, (88, 0, -6)), (24, (88, 0, -6)), (38, (0,))], shinR=[(1, (-90, 0, 0)), (24, (-90, 0, 0)), (38, (0,))], legL=[(1, (-14, 0, 4)), (24, (-14, 0, 4)), (38, (0,))], shinL=[(1, (-78, 0, 0)), (24, (-78, 0, 0)), (38, (0,))], armR=[(1, (40, 0, 0)), (24, (40, 0, 0)), (34, (90, -70, -30)), (42, (95, 40, -30)), (50, (95, 0, -8))], foreR=[(1, (30, 0, 0)), (34, (30, 0, 0)), (50, (0,))], handR=[(24, (-62, 0, 0)), (34, (0,)), (52, (0,))]), 1.6)
    act('stagger', 40, dict(root=[(4, (14, 0, 0, 0, -2, 4)), (14, (0, 0, 0, 0, -7, 3)), (30, (0, 0, 0, 0, -7, 3))], chest=[(4, (26, 0, 0)), (14, (-34, 0, 0)), (30, (-30, 0, 0))], head=[(4, (20, 0, 0)), (14, (-26, 0, 0))], legR=[(14, (86, 0, -6)), (30, (86, 0, -6))], shinR=[(14, (-90, 0, 0)), (30, (-90, 0, 0))], shinL=[(14, (-80, 0, 0)), (30, (-80, 0, 0))], armR=[(4, (-30, 0, -40)), (14, (58, 0, 0)), (30, (58, 0, 0))], handR=[(14, (-80, 0, 0)), (30, (-80, 0, 0))]))
    clip(m, 'death', 60, dict(root=[(0, (0,)), (12, (0, 0, 0, 0, -7, 0)), (34, (0, 0, 0, 0, -7, 0)), (48, (-84, 0, 0, 0, -1, -6)), (60, (-84, 0, 0, 0, -1, -6))], chest=[(12, (-30, 0, 0)), (34, (-24, 0, 0)), (48, (0,))], head=[(12, (-30, 0, 0)), (34, (10, 0, 0)), (48, (0, 40, 0))], legR=[(12, (40, 0, -6)), (34, (0, 0, -6)), (48, (0,))], shinR=[(12, (-90, 0, 0)), (34, (-90, 0, 0)), (48, (-6, 0, 0))], shinL=[(12, (-90, 0, 0)), (34, (-90, 0, 0)), (48, (-10, 0, 0))], armR=[(12, (40, 0, 0)), (34, (10, 0, -20)), (48, (120, 0, -40))], foreR=[(12, (30, 0, 0)), (48, (0,))], handR=[(34, (-60, 0, 0)), (48, (0,))], armL=[(12, (0, 0, 10)), (48, (20, 0, 50))]), lambda u, t: ex(u, t, 1.5, 1))
    return m
# =============================================================== MARA
def mara():
    dark = (40, 36, 54); m = human('mara', (232, 214, 208), face((232, 214, 208), (60, 190, 170), (92, 28, 46), 'ink'), cloth((226, 214, 186), None, (120, 60, 70)), cloth((226, 214, 186), (122, 34, 58)), cloth((60, 44, 56)), cloth((22, 20, 30), (90, 60, 120)), None, .92, scale=1.15); hr = hair((122, 34, 58), (52, 14, 36)); I_ = ink(); paper = cloth((232, 222, 196), (30, 26, 44))
    m.box('head', (0, 36.0, .2), (8.9, 2.8, 9), hr, top=(6.2, 6.4), shift=(.6, 0)); m.box('head', (0, 30, 3.2), (8.8, 6.4, 2.5), hr); 
    for x, l, k in ((-3.6, 7.6, .4), (-2.2, 5.0, .2), (-.6, 3.4, 0), (1.2, 2.6, 0), (2.8, 2.8, 0), (3.9, 5.4, .3)): m.seg('head', (x, 37.8, -3.8), (x*1.1-k, 37.6-l, -4.6), (2.0, 1), (.5, .4), hr)
    for x in (-4.3, 4.3):
        for z in (-2, .4, 2.8): m.seg('head', (x, 37, z), (x*1.16, 28.2-(z+2)*.25, z+.2), (1.2, 2.8), (.4, .9), hr)
    m.box('head', (0, 37.6, 2.6), (6.4, 4.6, 6.4), hr, top=(4.6, 4.6)); fall = strands(m, 'head', 'fall', (0, 31, 4.4), (0, -1, .18), 5, 19, (8.6, 2.6), (5.4, 1.4), hr, sag=(0, 0, 0))
    for x, z in ((1, 0), (-1, 1)): a, b = V(-8*x, 43-z*2, 2+z), V(8*x, 37.5+z, 3.4+z); m.seg('head', a, b, .9, .8, cloth((190, 140, 84), None)); m.seg('head', a, a+(a-b)*.22, 1.7, .2, I_)
    # asymmetric coat made of written pages turning into ink
    for i, (x, z, l) in enumerate(((-2.7, -2.7, 9), (2.8, -2.6, 14), (-2.6, 2.7, 13), (2.6, 2.7, 15))): strands(m, 'hips', f'coat{i}', (x, 18.4, z), (x*.05, -1, z*.09), 3, l, (5.4, .8), (6.4 if l > 10 else 3.5, .5), paper if i != 1 else cloth((122, 34, 58), GOLD), sag=(0, 0, 0))
    m.box('chest', (0, 26.6, .4), (9.4, 3.4, 6.6), cloth((122, 34, 58), GOLD), top=(8.2, 6.8)); m.seg('chest', (-4, 28, -2.7), (3.4, 18.4, -2.7), (2.6, .7), (1.6, .7), paper)
    m.box('hips', (0, 17, 0), (7.8, 1.8, 5), cloth((90, 60, 120), GOLD)); m.bone('well', 'hips', (4.6, 16.5, -1.5)); m.box('well', (5.0, 12.8, -1.6), (3.0, 3.2, 3.0), glassy(), top=(2.2, 2.2)); m.box('well', (5.0, 12.9, -1.6), (2.5, 2.2, 2.5), I_, top=(2.1, 2.1)); m.box('well', (5.0, 16, -1.6), (1.6, 1, 1.6), metal(GOLD, rivets=False))
    for s, n in ((-1, 'R'), (1, 'L')): x = s*6.2; m.seg('fore'+n, (x, 19.4, 0), (x, 15.2, 0), 3.1, 3.3, I_); m.box('hand'+n, (x, 12.8, -.1), (2.4, 3.2, 2.8), I_)
    # six living brush strokes spread from under the hem like an octopus
    T = []
    for i, a in enumerate((-48, 48, -100, 100, -150, 150)):
        q0 = math.radians(a); d = V(S(q0), .10, -C(q0)); d /= np.linalg.norm(d); p = V(3.6*S(q0), 13.5, -3.4*C(q0)); N = 7; L = 5.4; names = []
        for k in range(N):
            b = m.bone(f'ink{i}_{k}', 'hips' if k == 0 else f'ink{i}_{k-1}', p); q = p+d*L; w = lambda j: 1.5+1.5*S(min(1, j/3)*math.pi/2)-.28*max(0, j-2); m.seg(b, p-d*.5, q, w(k), w(k+1), I_)
            if k in (2, 4): [m.seg(b, p+d*2, p+d*2+rotm(0, 0, 50*sg)@(d*3.2), 1.1, .15, I_) for sg in (-1, 1)]
            names.append(b); p = q; d = d+V(0, (-.30, -.06, .20, .34, .30, .16, .1)[k], 0); d /= np.linalg.norm(d)
        b = m.bone(f'ink{i}_{N}', f'ink{i}_{N-1}', p); m.seg(b, p-d*.6, p+d*3.2, 1.9, 3.3, I_); m.seg(b, p+d*3.0, p+d*11, (3.4, 1.8), (.15, .1), I_); names.append(b); T.append(names)
    def tend(u, t, c=1, amp=7, bias=0, lift=0):
        o = {}
        for i, n in enumerate(T):
            sg = -1 if i % 2 == 0 else 1
            for k, b in enumerate(n): ph = u*TAU*c-k*.62+i*1.07; o[b] = (amp*S(ph)+bias+(lift if k == 0 else 0), amp*.6*C(ph)*sg, amp*.5*S(ph+1)*sg)
        for i in range(4): o.update(sway([f'coat{i}{j}' for j in range(3)], u, c, 3.5, i*1.3, 0, .6, (-1 if i < 2 else 1)*2))
        o['well'] = (6*S(u*TAU*c), 0, 0); o.update(sway(fall, u, c, 4, 0, 0, .6, 1)); return o
    calm = lambda u, t: merge(rest(m, 1, 9), dict()) if 0 else {**rest(m, 1, 9)(u, t), 'foreL': (34, 0, 0), 'armL': (8, 0, 12), 'head': (-2, 0, 5*S(u*TAU))}
    m.anims['idle'] = (70, True, lambda u, t: merge(calm(u, t), tend(u, t))); walkcycle(m, 30, 10, 14, lambda u, t: tend(u, t, 1, 9, 3), 22)
    A0 = dict(armR=(0, 0, -9), foreR=(10,), armL=(8, 0, 12), foreL=(34,), legR=(0, 0, -2), legL=(0, 0, 2))
    def act(n, ln, keys, ten, k=1): clip(m, n, ln, {b: [(0, A0.get(b, (0,)))]+v+[(ln, A0.get(b, (0,)))] for b, v in keys.items()}, ten, base=calm)
    def lash(u, t):
        o = tend(u, t, 1, 5); w = ease(0, 1, t/10)*(1-ease(0, 1, (t-11)/4)); h = ease(0, 1, (t-11)/4)*(1-ease(0, 1, (t-20)/12))
        for i, n in enumerate(T):
            sg = -1 if i % 2 == 0 else 1
            for k, b in enumerate(n): r = o[b]; o[b] = (r[0]+(-9*w+15*h if k else 0), r[1]+sg*(8*w-26*h)*(1 if k < 4 else .4), r[2]+sg*(6*w))
        return o
    act('lash', 32, dict(chest=[(10, (14, 0, 0)), (15, (-26, 0, 0)), (22, (-20, 0, 0))], armR=[(10, (-20, 0, -60)), (15, (70, 30, -20)), (22, (60, 30, -20))], armL=[(10, (-20, 0, 60)), (15, (70, -30, 20)), (22, (60, -30, 20))], root=[(10, (0, 0, 0, 0, 1, 2)), (15, (0, 0, 0, 0, -2, -3)), (22, (0, 0, 0, 0, -2, -3))], legR=[(15, (34, 0, -6)), (22, (34, 0, -6))], shinR=[(15, (-44, 0, 0)), (22, (-44, 0, 0))], legL=[(15, (-22, 0, 4)), (22, (-22, 0, 4))]), lash)
    def stab(u, t):
        o = tend(u, t, 1, 4); h = ease(0, 1, (t-6)/8)*(1-ease(0, 1, (t-30)/10))
        for i, n in enumerate(T):
            for k, b in enumerate(n): r = o[b]; o[b] = (r[0]+h*(26 if k < 4 else 4), r[1]*(1-h), r[2])
        return o
    act('spear', 42, dict(root=[(12, (0, 0, 0, 0, -4, 0)), (32, (0, 0, 0, 0, -4, 0))], chest=[(12, (-34, 0, 0)), (32, (-34, 0, 0))], head=[(12, (26, 0, 0)), (32, (26, 0, 0))], armR=[(12, (62, 0, -6)), (32, (62, 0, -6))], armL=[(12, (62, 0, 6)), (32, (62, 0, 6))], foreR=[(12, (14, 0, 0))], foreL=[(12, (14, 0, 0))], legR=[(12, (60, 0, -8)), (32, (60, 0, -8))], shinR=[(12, (-80, 0, 0)), (32, (-80, 0, 0))], legL=[(12, (20, 0, 8)), (32, (20, 0, 8))], shinL=[(12, (-80, 0, 0)), (32, (-80, 0, 0))]), stab)
    act('rain', 60, dict(root=[(14, (0, 0, 0, 0, 14, 0)), (46, (0, 0, 0, 0, 16, 0))], chest=[(14, (18, 0, 0)), (46, (18, 0, 0))], head=[(14, (10, 0, 0)), (46, (10, 0, 0))], armR=[(14, (150, 0, -40)), (46, (156, 0, -40))], armL=[(14, (150, 0, 40)), (46, (156, 0, 40))], legR=[(14, (10, 0, -4)), (46, (4, 0, -4))], legL=[(14, (-20, 0, 4)), (46, (-26, 0, 4))], shinL=[(14, (-40, 0, 0)), (46, (-40, 0, 0))]), lambda u, t: tend(u, t, 3, 9, -4*ease(0, 1, t/14)*(1-ease(0, 1, (t-46)/14)), 0))
    act('intro', 60, dict(root=[(1, (0, 0, 0, 0, -34, 0)), (12, (0, 0, 0, 0, -34, 0)), (34, (0, 0, 0, 0, 2, 0)), (44, (0,))], chest=[(1, (-30, 0, 0)), (34, (10, 0, 0))], head=[(1, (-30, 0, 0)), (34, (0, 0, 14)), (50, (0, 0, 14))], armR=[(34, (20, 0, -70))], armL=[(34, (20, 0, 70))]), lambda u, t: tend(u, t, 2, 10, 10*(1-ease(0, 1, (t-14)/24))))
    act('stagger', 40, dict(root=[(5, (12, 0, 0, 0, -1, 4)), (14, (0, 0, 0, 0, -7, 2)), (30, (0, 0, 0, 0, -7, 2))], chest=[(5, (24, 0, 0)), (14, (-36, 0, 0)), (30, (-36, 0, 0))], head=[(14, (-20, 0, 0))], legR=[(14, (40, 0, -6)), (30, (40, 0, -6))], shinR=[(14, (-88, 0, 0)), (30, (-88, 0, 0))], shinL=[(14, (-88, 0, 0)), (30, (-88, 0, 0))], legL=[(14, (20, 0, 4)), (30, (20, 0, 4))]), lambda u, t: tend(u, t, 2, 12, 8*S(u*math.pi)))
    clip(m, 'death', 60, dict(root=[(0, (0,)), (14, (0, 0, 0, 0, -8, 0)), (30, (0, 0, 0, 0, -8, 0)), (58, (0, 0, 0, 0, -44, 0))], chest=[(14, (-20, 0, 0)), (30, (16, 0, 0))], head=[(14, (-20, 0, 0)), (30, (26, 0, 0))], shinR=[(14, (-88, 0, 0))], shinL=[(14, (-88, 0, 0))], armR=[(30, (150, 0, -20))], armL=[(30, (0, 0, 14))]), lambda u, t: tend(u, t, 2, 9, 9*u))
    return m
# =============================================================== TIDAN
def tidan():
    ind, sea = (44, 58, 118), (70, 180, 205); m = human('tidan', (190, 142, 112), face((190, 142, 112), (120, 225, 245), (40, 34, 40), 'tide'), skin((190, 142, 112)), skin((190, 142, 112)), cloth(ind, sea, (90, 120, 190)), skin((190, 142, 112)), None, 1.1, glove=cloth((228, 216, 190), sea), scale=1.22); W = water(); bead = metal((206, 120, 70), rivets=False)
    # bare-chested monk: sash robe over one shoulder, prayer beads, topknot
    m.box('head', (0, 37.4, .6), (4.4, 1.2, 4.4), hair((40, 34, 44)), top=(2.4, 2.4)); m.seg('head', (0, 38, .8), (0, 41.4, 2.4), 2.2, 2.8, hair((40, 34, 44))); m.box('head', (0, 38.2, .9), (2.9, .9, 2.9), metal(GOLD, rivets=False)); top = strands(m, 'head', 'top', (0, 41, 2.4), (0, .1, 1), 4, 10, 2.6, .5, hair((40, 34, 44), (70, 150, 180)), sag=(0, -.4, 0))
    for x in (-1, 1): m.seg('head', (x*4.2, 32.6, .5), (x*4.7, 29.6, .5), (.8, 1.8), (.7, 1.4), skin((180, 132, 104))); m.box('head', (x*4.7, 28.6, .5), (1, 1.4, 1), metal(GOLD, rivets=False))
    m.seg('chest', (-5.2, 28.8, 0), (4.8, 18, 0), (4.6, 7.0), (4.4, 6.2), cloth(ind, sea, (90, 120, 190))); m.box('hips', (0, 16.6, 0), (9.4, 3, 6), cloth((228, 216, 190), sea)); 
    for i, (x, z) in enumerate(((-2.8, -3), (2.8, -3), (-2.8, 3), (2.8, 3))): strands(m, 'hips', f'coat{i}', (x, 17.5, z), (x*.05, -1, z*.07), 3, 14.5, (5.8, .8), (7, .6), cloth(ind, sea, (90, 120, 190)), sag=(0, 0, 0))
    for i in range(11): a = -100+i*20; m.box('chest', (5.0*S(math.radians(a)), 26.6-5.6*C(math.radians(a))*.95+1.6, -3.2-.5*C(math.radians(a))), (1.7, 1.7, 1.7), bead, top=(1.5, 1.5))
    # great tide ring behind the back + two water serpents coiled around the arms
    m.bone('ring', 'chest', (0, 26, 8)); N = 20
    for i in range(N):
        a, b = i*TAU/N, (i+1)*TAU/N; r = 15+.8*S(i*2.1); r2 = 15+.8*S((i+1)*2.1); m.seg('ring', (r*S(a), 26+r*C(a), 8), (r2*S(b), 26+r2*C(b), 8), (2.6, 2.2), (2.6, 2.2), W, side=(0, 0, 1))
        if i % 5 == 0: m.seg('ring', (16*S(a), 26+16*C(a), 8), (22*S(a+.3), 26+22*C(a+.3), 8), 2.2, .2, W)
    for j in range(6): a = j*TAU/6; m.bone(f'drop{j}', 'ring', (19.5*S(a), 26+19.5*C(a), 5)); m.box(f'drop{j}', (19.5*S(a), 24.6+19.5*C(a), 5), (2.4, 2.8, 2.4), W, top=(1.2, 1.2))
    SN = []
    for s, n in ((-1, 'R'), (1, 'L')):
        x = s*7.3; pts = [V(x+3.3*C(k*.95)*(1 if k < 7 else 1.3), 25.6-k*1.45, 3.4*S(k*.95)) for k in range(8)]
        for k in range(4): m.seg('arm'+n, pts[k], pts[k+1], 1.7, 1.8, W)
        for k in range(4, 7): m.seg('fore'+n, pts[k], pts[k+1], 1.8, 1.9, W)
        p = V(x, 14, -2.5); d = V(0, .15, -1); nm = []
        for k in range(5): b = m.bone(f'sn{n}{k}', 'hand'+n if k == 0 else f'sn{n}{k-1}', p); q = p+d*4; m.seg(b, p-d*.4, q, 2.2+.3*k, 2.4+.3*k, W); nm.append(b); p = q
        b = nm[-1]; m.box(b, tuple(p+V(0, -1.9, -2.6)), (4.4, 3.6, 6), W, top=(3.2, 5)); m.seg(b, p+V(0, 0, -5), p+V(0, -.4, -8.6), (3.4, 2.6), (2.0, 1.2), W)
        for e in (-1, 1): m.box(b, tuple(p+V(e*1.9, .7, -4.2)), (.9, .9, 1.5), glowmat((255, 230, 120), (255, 255, 230))); m.seg(b, p+V(e*1.6, 1.2, -1.4), p+V(e*3.0, 4.6, 2.6), 1, .1, W)
        SN.append(nm)
    def ex(u, t, c=1, amp=8, spin=1, bias=0):
        o = {}
        for i, nm in enumerate(SN):
            for k, b in enumerate(nm): ph = u*TAU*c-k*.8+i*2; o[b] = (amp*S(ph)+bias, amp*1.1*C(ph)*(1 if i else -1), 0)
        o['ring'] = (0, 0, -360*spin*u, 0, .4*S(u*TAU*c), 0); 
        for j in range(6): o[f'drop{j}'] = (0, 0, 360*spin*u, 0, 1.3*S(u*TAU*max(1, c)+j), 1.5*C(u*TAU+j*2))
        for i in range(4): o.update(sway([f'coat{i}{j}' for j in range(3)], u, c, 3, i, 0, .6, (-1 if i < 2 else 1)*2))
        o.update(sway(top, u, c, 7, 0, 1, .6)); return o
    st = lambda u, t: {**rest(m, 1.2, 14)(u, t), 'armR': (34+3*S(u*TAU), -10, -20), 'foreR': (52, 0, 0), 'armL': (20+3*S(u*TAU), 20, 26), 'foreL': (74, 0, 0), 'legR': (18, 0, -10), 'shinR': (-24, 0, 0), 'legL': (-14, 0, 12), 'shinL': (-10, 0, 0), 'root': (0, 0, 0, 0, -1.1, 0)}
    m.anims['idle'] = (80, True, lambda u, t: merge(st(u, t), ex(u, t))); walkcycle(m, 30, 4, 14, lambda u, t: merge(dict(foreR=(34, 0, 0), foreL=(34, 0, 0)), ex(u, t, 1, 9)), 24)
    A0 = dict(armR=(34, -10, -20), foreR=(52,), armL=(20, 20, 26), foreL=(74,), legR=(18, 0, -10), shinR=(-24,), legL=(-14, 0, 12), shinL=(-10,), root=(0, 0, 0, 0, -1.1, 0))
    def act(n, ln, keys, c=2, amp=10, spin=1, bias=None): clip(m, n, ln, {b: [(0, A0.get(b, (0,)))]+v+[(ln, A0.get(b, (0,)))] for b, v in keys.items()}, lambda u, t: ex(u, t, c, amp, spin, bias(u, t) if bias else 0), base=st)
    act('serpent', 40, dict(chest=[(12, (0, -50, 0)), (18, (-14, 44, 0)), (30, (-10, 40, 0))], hips=[(12, (0, -24, 0)), (18, (0, 26, 0)), (30, (0, 26, 0))], armR=[(12, (-30, 0, -50)), (18, (92, 40, 0)), (30, (92, 40, 0))], foreR=[(12, (110, 0, 0)), (18, (0,)), (30, (0,))], armL=[(12, (92, -20, 0)), (18, (-20, 0, 40)), (30, (-20, 0, 40))], foreL=[(12, (0,)), (18, (90, 0, 0))], legR=[(12, (-14, 0, -8)), (18, (46, 0, -8)), (30, (46, 0, -8))], shinR=[(18, (-52, 0, 0)), (30, (-52, 0, 0))], legL=[(18, (-34, 0, 8)), (30, (-34, 0, 8))], root=[(18, (0, 0, 0, 0, -3, -3)), (30, (0, 0, 0, 0, -3, -3))]))
    act('geyser', 50, dict(root=[(12, (0, 0, 0, 0, -4, 0)), (20, (0, 0, 0, 0, 2, 0)), (38, (0, 0, 0, 0, 2, 0))], chest=[(12, (-30, 0, 0)), (20, (18, 0, 0)), (38, (16, 0, 0))], armR=[(12, (30, 0, -6)), (20, (160, 0, -34)), (38, (166, 0, -34))], armL=[(12, (30, 0, 6)), (20, (160, 0, 34)), (38, (166, 0, 34))], foreR=[(12, (20, 0, 0)), (20, (10, 0, 0))], foreL=[(12, (20, 0, 0)), (20, (10, 0, 0))], legR=[(12, (60, 0, -14)), (20, (6, 0, -10))], shinR=[(12, (-70, 0, 0)), (20, (-6, 0, 0))], legL=[(12, (40, 0, 14)), (20, (-6, 0, 10))], shinL=[(12, (-70, 0, 0)), (20, (-6, 0, 0))], head=[(12, (10, 0, 0)), (20, (16, 0, 0))]), 2, 12, 2)
    act('tide', 64, dict(root=[(14, (0, 0, 0, 0, 10, 0)), (30, (0, 0, 0, 0, 14, 0)), (36, (0, 0, 0, 0, -4, 0)), (52, (0, 0, 0, 0, -4, 0))], armR=[(14, (90, 0, -80)), (30, (176, 0, -20)), (36, (40, 0, -70)), (52, (40, 0, -70))], armL=[(14, (90, 0, 80)), (30, (176, 0, 20)), (36, (40, 0, 70)), (52, (40, 0, 70))], foreR=[(14, (0,)), (52, (0,))], foreL=[(14, (0,)), (52, (0,))], chest=[(30, (18, 0, 0)), (36, (-34, 0, 0)), (52, (-28, 0, 0))], legR=[(14, (0,)), (30, (20, 0, 0)), (36, (80, 0, -10)), (52, (80, 0, -10))], shinR=[(30, (-50, 0, 0)), (36, (-86, 0, 0)), (52, (-86, 0, 0))], legL=[(30, (-10, 0, 0)), (36, (-10, 0, 8)), (52, (-10, 0, 8))], shinL=[(30, (-40, 0, 0)), (36, (-70, 0, 0)), (52, (-70, 0, 0))]), 2, 12, 4)
    act('intro', 60, dict(root=[(1, (0, 0, 0, 0, 40, 0)), (20, (0, 0, 0, 0, 34, 0)), (30, (0, 0, 0, 0, -4, 0)), (40, (0, 0, 0, 0, -3, 0))], legR=[(1, (80, 0, -30)), (20, (80, 0, -30)), (30, (60, 0, -14))], shinR=[(1, (-120, 0, 0)), (20, (-120, 0, 0)), (30, (-80, 0, 0))], legL=[(1, (80, 0, 30)), (20, (80, 0, 30)), (30, (30, 0, 14))], shinL=[(1, (-120, 0, 0)), (20, (-120, 0, 0)), (30, (-80, 0, 0))], armR=[(1, (60, 0, 0)), (20, (60, 0, 0)), (30, (60, 0, -60))], armL=[(1, (60, 0, 0)), (20, (60, 0, 0)), (30, (60, 0, 60))], foreR=[(1, (70, 0, 30)), (20, (70, 0, 30)), (30, (0,))], foreL=[(1, (70, 0, -30)), (20, (70, 0, -30)), (30, (0,))], chest=[(20, (0,)), (30, (-26, 0, 0))]), 2, 10, 2)
    act('stagger', 40, dict(root=[(5, (14, 0, 0, 0, -1, 5)), (14, (0, 0, 0, 0, -7.4, 0)), (30, (0, 0, 0, 0, -7.4, 0))], chest=[(5, (24, 0, 0)), (14, (-34, 0, 0)), (30, (-30, 0, 0))], head=[(14, (-20, 0, 0)), (30, (-20, 0, 0))], legR=[(14, (86, 0, -6)), (30, (86, 0, -6))], shinR=[(14, (-90, 0, 0)), (30, (-90, 0, 0))], legL=[(14, (-10, 0, 6)), (30, (-10, 0, 6))], shinL=[(14, (-80, 0, 0)), (30, (-80, 0, 0))], armR=[(14, (50, 0, 0)), (30, (50, 0, 0))], armL=[(14, (10, 0, 10)), (30, (10, 0, 10))]), 1, 20, 1, lambda u, t: 14*S(u*math.pi))
    clip(m, 'death', 60, dict(root=[(0, (0,)), (16, (0, 0, 0, 0, -8, 0)), (60, (0, 0, 0, 0, -8, 0))], legR=[(16, (80, 0, -30))], legL=[(16, (80, 0, 30))], shinR=[(16, (-120, 0, 0))], shinL=[(16, (-120, 0, 0))], chest=[(16, (0,)), (40, (-26, 0, 0))], head=[(20, (0,)), (44, (-34, 0, 0))], armR=[(16, (50, 0, 0))], armL=[(16, (50, 0, 0))], foreR=[(16, (70, 0, 34))], foreL=[(16, (70, 0, -34))]), lambda u, t: {**ex(u, t, 1, 10, 1, 20*u), 'ring': (0, 0, -300*u, 0, -26*ease(0, 1, (t-20)/30), 0, *[max(.02, 1-ease(0, 1, (t-24)/30))]*3)})
    return m
