"""Procedural pixel-art materials. Each returns painter(w,h,rng,ny) -> (rgba, glow or None)."""
import numpy as np
from scipy.ndimage import gaussian_filter, zoom
def grid(w, h): return np.meshgrid((np.arange(w)+.5), (np.arange(h)+.5))
def noise(r, w, h, s): 
    a = r.rand(max(2, int(h/s)+2), max(2, int(w/s)+2)); z = zoom(a, ((h+s*2)/a.shape[0], (w+s*2)/a.shape[1]), order=1); return z[:h, :w] if z.shape[0] >= h and z.shape[1] >= w else np.resize(a, (h, w))
def rgba(c, a=255): h, w = c.shape[:2]; return np.concatenate([c, np.full((h, w, 1), a, float) if np.isscalar(a) else a[..., None]], -1)
def ramp(c, k): c = np.array(c, float); return np.clip(c*k[..., None]+np.maximum(0, k-1.15)[..., None]*90, 0, 255)
def post(k, n=7): return np.round(k*n)/n
def bevel(w, h, s=1.6):
    x, y = grid(w, h); e = np.minimum(np.minimum(x, w-x), np.minimum(y, h-y)); k = np.zeros((h, w)); k += (y < s)*.28*(e < s) + (x < s)*.12 - (h-y < s)*.3 - (w-x < s)*.16; return k*(min(w, h) > 5)
def light(ny): return 1+.10*ny
def chitin(col, edge=None, glow=None):
    def f(w, h, r, ny):
        x, y = grid(w, h); n = noise(r, w, h, 6); n2 = r.rand(h, w); k = .92-.30*(y/h)+.24*np.exp(-((x/w-.36)**2/.02+(y/h-.25)**2/.05))+(n-.5)*.24+(n2-.5)*.09; k += bevel(w, h)*1.1
        ridge = np.abs(((y+3*np.sin(x/w*3.1))/max(7, h/3)) % 1-.5) < .06; k -= ridge*.22*(h > 12); k -= (n2 > .985)*.35
        c = ramp(col, post(k*light(ny), 9))
        if edge is not None: m = ((h-y) < max(1.2, h*.09))*(h > 6); c = np.where(m[..., None], ramp(edge, k+.15), c)
        g = None
        if glow is not None and min(w, h) > 7:
            cr = np.abs(noise(r, w, h, 9)-.5) < .035; c = np.where(cr[..., None], np.array(glow), c); g = rgba(np.where(cr[..., None], np.array(glow, float), 0), cr*255.)
        return rgba(c), g
    return f
def scales(col, col2, sz=6, glow=None):
    def f(w, h, r, ny):
        x, y = grid(w, h); row = np.floor(y/(sz*.62)); cx = (x+(row % 2)*sz/2) % sz-sz/2; cy = y-row*sz*.62; d = np.hypot(cx/(sz*.5), (cy-sz*.05)/(sz*.72)); n = noise(r, w, h, 9)
        k = .62+.55*(1-d.clip(0, 1.2)/1.2)+(n-.5)*.35-.18*(y/h); k = np.where(d > .93, k*.55, k); c = ramp(np.array(col)*(1-n[..., None]*.8)+np.array(col2)*n[..., None]*.8, post(k*light(ny), 8)); g = None
        if glow is not None: m = (np.sin(row*12.9+np.floor((x+(row % 2)*sz/2)/sz)*78.2)*43758.5 % 1 > .955)&(d < .6); c = np.where(m[..., None], np.array(glow), c); g = rgba(np.where(m[..., None], np.array(glow, float), 0), m*255.)
        return rgba(c), g
    return f
def cloth(col, trim=None, pat=None, dark=.0):
    def f(w, h, r, ny):
        x, y = grid(w, h); ph = r.rand()*6; per = max(5, w/4); fold = np.sin(x/per*6.28+ph+np.sin(y/h*2.4)*.7); k = .92+.15*fold*(.35+.65*y/h)-.15*(y/h)+(r.rand(h, w)-.5)*.06+.05*((x+y) % 2-.5)+bevel(w, h)*.5; c = ramp(col, post(k*light(ny), 10))
        if pat is not None and min(w, h) > 10:
            s = 9; u = (x+(np.floor(y/s) % 2)*s/2) % s-s/2; v = y % s-s/2; m = (np.abs(u)+np.abs(v) < 2.3)&~(np.abs(u)+np.abs(v) < 1); c = np.where(m[..., None], ramp(pat, k), c)
        if trim is not None and h > 7:
            t = max(2, min(6, round(h*.13))); m = y > h-t; c = np.where(m[..., None], ramp(trim, k+.12), c); z = (np.abs((x % 6)-3)+np.abs(y-(h-t/2)) < 1.7)&m; c = np.where(z[..., None], ramp(trim, k*.55), c); c = np.where((np.abs(y-(h-t-1)) < .6)[..., None], c*.6, c)
        return rgba(c*(1-dark)), None
    return f
def skin(col=(236, 196, 166)):
    def f(w, h, r, ny):
        x, y = grid(w, h); k = 1.02-.16*(y/h)-.10*np.abs(x/w-.4)+(noise(r, w, h, 5)-.5)*.08+bevel(w, h)*.3; return rgba(ramp(col, post(k*light(ny), 14))), None
    return f
def hair(col, tip=None):
    def f(w, h, r, ny):
        x, y = grid(w, h); s = r.rand(w)[None, :]; s = .6*s+.4*np.roll(s, 1, 1); k = .78+.42*s-.12*(y/h)+.32*np.exp(-((y/h-.22-.05*np.sin(x*.9))**2)/.006); c = np.array(col, float)
        if tip is not None: m = np.clip((y/h-.45+.15*s)*2.6, 0, 1)[..., None]; c = c*(1-m)+np.array(tip, float)*m; return rgba(np.clip(c*post(k, 9)[..., None], 0, 255)), None
        return rgba(ramp(col, post(k, 9))), None
    return f
def metal(col, patina=None, rivets=True, glow=None):
    def f(w, h, r, ny):
        x, y = grid(w, h); n = noise(r, w, h, 7); k = .82+.2*np.sin((x*.6+y)/max(w, h)*5)+(n-.5)*.24+(r.rand(h, w)-.5)*.07+bevel(w, h, 2)*1.5-.12*y/h; c = ramp(col, post(k*light(ny), 9))
        if patina is not None: m = np.clip((noise(r, w, h, 11)+.35*(y/h)-.72)*4, 0, .85)[..., None]; c = c*(1-m)+ramp(patina, k)*m
        if min(w, h) > 14:
            e = (np.abs(np.minimum(np.minimum(x, w-x), np.minimum(y, h-y))-4.5) < .6); c = np.where(e[..., None], c*.66, c)
            if rivets: d = np.minimum(np.hypot(np.minimum(x, w-x)-2.5, (y % 10)-5), 9); c = np.where((d < 1.5)[..., None], ramp(col, k+.3), c)
        g = None
        if glow is not None and min(w, h) > 9: cr = np.abs(noise(r, w, h, 10)-.5) < .03; c = np.where(cr[..., None], np.array(glow), c); g = rgba(np.where(cr[..., None], np.array(glow, float), 0), cr*255.)
        return rgba(c), g
    return f
def brick(col, mortar):
    def f(w, h, r, ny):
        x, y = grid(w, h); bh, bw = 6, 12; row = np.floor(y/bh); u = (x+(row % 2)*bw/2) % bw; v = y % bh; id_ = np.sin(row*7.1+np.floor((x+(row % 2)*bw/2)/bw)*3.3)*9.7 % 1; k = .8+.3*id_+(r.rand(h, w)-.5)*.14+.18*(v < 1.6)-.15*(v > 4.6); m = (u < 1)|(v < .9); return rgba(np.where(m[..., None], np.array(mortar)*(.9+.2*r.rand(h, w))[..., None], ramp(col, post(k*light(ny), 9)))), None
    return f
def glowmat(c0, c1, bands=False, a=255):
    def f(w, h, r, ny):
        x, y = grid(w, h); n = noise(r, w, h, 5)*.7+noise(r, w, h, 3)*.3; d = np.maximum(np.abs(x/w-.5), np.abs(y/h-.5))*2; t = np.clip(1.15-d*.75+(n-.5)*.9, 0, 1)
        if bands: t = np.clip(t*.6+.5*(np.sin(y*.8+n*9) > .2), 0, 1)
        c = rgba(np.array(c0, float)*(1-post(t, 5)[..., None])+np.array(c1, float)*post(t, 5)[..., None], a); return c, c.copy()
    return f
def ink():
    def f(w, h, r, ny):
        x, y = grid(w, h); n = noise(r, w, h, 6); k = np.exp(-((x/w-.3+.12*np.sin(y*.35))**2)/.006)*.9+.5*np.exp(-((x/w-.78)**2)/.003); c = np.array([14, 12, 24.])+k[..., None]*np.array([60, 150, 150])+n[..., None]*np.array([8, 26, 34]); return rgba(c), None
    return f
def water(a=175):
    def f(w, h, r, ny):
        x, y = grid(w, h); n = noise(r, w, h, 8); s = np.sin(y*.55+4*np.sin(x*.22)+n*7); k = post(.5+.5*s, 4); c = np.array([24, 96, 168.])*(1-k[..., None])+np.array([110, 214, 240.])*k[..., None]; fo = (s > .93)|(noise(r, w, h, 4) > .9); c = np.where(fo[..., None], [236, 252, 255.], c); return rgba(c, np.where(fo, 240., a)), rgba(c*.55, np.where(fo, 150., 70.))
    return f
def starmap(vein=(120, 90, 190)):
    def f(w, h, r, ny):
        x, y = grid(w, h); n = noise(r, w, h, 14); n2 = noise(r, w, h, 30); c = np.array([13, 12, 34.])+n[..., None]*np.array([26, 16, 62])+np.clip(n2-.5, 0, 1)[..., None]*np.array([130, 40, 150]); st = r.rand(h, w); m = st > .988; b = (st-.988)/.012
        c = np.where(m[..., None], (150+105*b)[..., None]*np.array([1, .97, .88]), c); ln = np.zeros((h, w), bool); P = [(r.rand()*w, r.rand()*h) for _ in range(max(2, w*h//500))]
        for (ax, ay), (bx, by) in zip(P, P[1:]):
            if np.hypot(ax-bx, ay-by) > 45: continue
            L = max(1e-3, np.hypot(bx-ax, by-ay)); t = np.clip(((x-ax)*(bx-ax)+(y-ay)*(by-ay))/L**2, 0, 1); ln |= np.hypot(x-ax-t*(bx-ax), y-ay-t*(by-ay)) < .55
        for px, py in P: m |= np.hypot(x-px, y-py) < 1.5
        c = np.where(ln[..., None], np.array([96, 88, 170.]), c); c = np.where((np.hypot(0, 0)+m)[..., None] > 0, np.maximum(c, [225, 215, 180.]), c); e = np.minimum(x, w-x) < 1.2; c = np.where(e[..., None], np.array(vein, float)*.6, c); g = rgba(np.where((m|ln)[..., None], c, 0), np.where(m, 255., np.where(ln, 130., 0))); return rgba(c), g
    return f
def sand(glow=False):
    def f(w, h, r, ny):
        x, y = grid(w, h); k = .85+.25*r.rand(h, w)+.12*np.sin(y*.7+np.sin(x*.4)*2); c = ramp((232, 190, 104), post(k, 6)); return rgba(c), (rgba(c*.5, 110) if glow else None)
    return f
def glassy():
    def f(w, h, r, ny):
        x, y = grid(w, h); sh = (np.abs((x+y*.6) % max(8, w*.8)-3) < 1.3); e = np.minimum(np.minimum(x, w-x), np.minimum(y, h-y)) < 1.1; a = np.where(sh, 190., 62.); a = np.where(e, 205., a); return rgba(np.where((sh|e)[..., None], [240, 250, 255.], [170, 214, 226.]), a), None
    return f
def steel(edge=(236, 244, 250), core=(120, 138, 156), glow=None):
    def f(w, h, r, ny):
        x, y = grid(w, h); t = x/w; wave = .5+.1*np.sin(y*.45)+.05*np.sin(y*1.1); c = np.where((t < wave)[..., None], np.array(edge, float), np.array(core, float)); c = np.where((np.abs(t-wave) < .8/max(w, 1))[..., None], [255, 255, 255.], c); c *= (.92+.1*r.rand(h, w))[..., None]; g = None
        if glow is not None: m = t < wave; g = rgba(np.where(m[..., None], np.array(glow, float), 0), m*150.)
        return rgba(c), g
    return f
def fade(c0, c1, pow_=1.4, marks=None):
    """Slash trails: bright leading edge fading along v."""
    def f(w, h, r, ny):
        x, y = grid(w, h); t = 1-y/h; n = noise(r, w, h, 5); a = np.clip(t**pow_*1.2-(n-.35)*.75*(1-t), 0, 1); a = post(a, 6)*245; c = np.array(c0, float)*(1-t[..., None])+np.array(c1, float)*t[..., None]
        if marks is not None: m = (r.rand(h, w) > .955); m = m|np.roll(m, 1, 0)|np.roll(m, 1, 1); c = np.where(m[..., None], np.array(marks, float), c); a = np.where(m & (t > .12), 255., a)
        c = rgba(c, a); return c, c.copy()
    return f
def decal(c, rings, spokes=0):
    def f(w, h, r, ny):
        x, y = grid(w, h); X, Y = x/w*2-1, y/h*2-1; d = np.hypot(X, Y); an = np.arctan2(Y, X)/6.2832; a = np.zeros((h, w))
        for r0, r1, al in rings: a = np.where((d >= r0)&(d < r1), al, a)
        if spokes: a = np.where((np.abs((an*spokes) % 1-.5) < .09)&(d > .3)&(d < .88), 210, a)
        q = rgba(np.broadcast_to(np.array(c, float), (h, w, 3)).copy(), a.astype(float)); return q, q.copy()
    return f
def face(base, eye, brow, style):
    """32 px faces painted by hand."""
    def f(w, h, r, ny):
        S = 32; x, y = np.meshgrid(np.arange(S), np.arange(S)); sk = np.array(base, float); c = np.ones((S, S, 3))*sk*(1.03-.10*(y/S))[..., None]; g = np.zeros((S, S, 4))
        def put(m, col, gl=False):
            c[m] = col
            if gl: g[m] = [*col, 255]
        B = lambda a, b, a2, b2: (x >= a)&(x <= a2)&(y >= b)&(y <= b2)
        put(B(0, 0, 2, 31)|B(29, 0, 31, 31), sk*.86); put(B(11, 27, 20, 31), sk*.88); put(B(15, 18, 16, 20), sk*.86); put(B(14, 20, 17, 20), sk*.78)
        for s in (0, 1):
            X = (lambda a, b, a2, b2, s=s: B(a, b, a2, b2) if s == 0 else B(31-a2, b, 31-a, b2))
            put(X(5, 13, 12, 18), (250, 250, 250)); put(X(7, 13, 11, 18), np.array(eye)*.55); put(X(8, 14, 11, 18), eye, style in('ink', 'tide')); put(X(9, 14, 10, 16), (22, 16, 28)); put(X(8, 14, 8, 14), (255, 255, 255)); put(X(5, 11, 12, 12), (38, 26, 34)); put(X(4, 12, 5, 13), (38, 26, 34)); put(X(5, 19, 11, 19), sk*.8); put(X(5, 8, 12, 9) if style != 'goran' else X(4, 7, 13, 10), brow); put(X(3, 21, 7, 22), sk*[1, .86, .84])
        put(B(12, 24, 19, 24), sk*[.72, .5, .5]); put(B(13, 25, 18, 25), sk*.9)
        if style == 'ink':
            put(B(20, 19, 21, 31)|B(22, 19, 22, 26)|B(9, 19, 9, 24), (16, 13, 26)); put(B(11, 24, 20, 24), (16, 13, 26))
        if style == 'tide': put((np.hypot(x-15.5, y-4.5) < 3)&(np.hypot(x-15.5, y-3.4) > 2), (90, 210, 240), True); put(B(4, 20, 4, 25)|B(27, 20, 27, 25), (60, 150, 200))
        if style == 'goran': put(B(3, 21, 28, 31), (74, 44, 30)); put(((x+y*2) % 5 == 0)&B(3, 21, 28, 31), (104, 62, 40)); put(B(12, 25, 19, 25), (40, 20, 18)); put(B(20, 6, 21, 18), sk*[.85, .55, .5])
        if style == 'iva': put(B(3, 20, 5, 20)|B(4, 21, 4, 23)|B(26, 20, 28, 20)|B(27, 21, 27, 23), (80, 170, 120)); put(B(15, 4, 16, 7)|B(14, 5, 17, 6), (120, 200, 150))
        idx = lambda n: (np.arange(n)*S/n).astype(int)
        gg = g[idx(h)][:, idx(w)]; return rgba(c[idx(h)][:, idx(w)]), gg if gg.max() > 0 else None
    return f
