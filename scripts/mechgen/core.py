"""Shared toolkit for the PMB09-PMB12 boss models: bones, bevelled convex solids, texture painting, AO baking, export.

The armour is not made of cubes: every part is a convex polyhedron with real chamfers and raised panels. The bones go to
a normal GeckoLib geo.json, the polygons to meshes/<name>.json, which client/geo/PolyMeshModels puts on those bones.

Coordinates are Bedrock geometry file coordinates seen from the front: +X = the mech's left (viewer's right),
+Y = up from the ground, -Z = forward. Models are authored in pixels of the reference sheets and scaled on export.
"""
import json, math, zlib
import numpy as np
from PIL import Image, ImageDraw
from scipy.spatial import ConvexHull

NORMAL = dict(north=(0, 0, -1), south=(0, 0, 1), west=(1, 0, 0), east=(-1, 0, 0), up=(0, 1, 0), down=(0, -1, 0))
ARMOUR = ('plate', 'camo', 'crack', 'line')


def rot(r):
    """Bedrock rotation (degrees) -> matrix in file coordinates (GeckoLib applies Z*Y*X with X mirrored)."""
    x, y, z = (math.radians(v) for v in (-r[0], r[1], -r[2]))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
            @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def about(piv, r, pos=(0, 0, 0)):
    m = np.eye(4)
    p = np.asarray(piv, float)
    m[:3, :3] = rot(r)
    m[:3, 3] = p + np.asarray(pos, float) - m[:3, :3] @ p
    return m


class Bone:
    def __init__(s, name, parent, piv, r):
        s.name, s.parent, s.piv, s.rot = name, parent, np.array(piv, float), np.array(r, float)


# -------------------------------------------------------------------- convex solids
class Face:
    __slots__ = ('v', 'n', 'kind', 'decal', 'axes', 'tone')

    def __init__(s, v, n, kind, axes, decal=None, tone=1.0):
        s.v, s.n, s.kind, s.axes, s.decal, s.tone = np.asarray(v, float), np.asarray(n, float), kind, axes, decal, tone


def uv_axes(n, M):
    """Texture right / down directions of a face with normal n in a part rotated by M (upright seen from outside)."""
    down = -M[:, 1]
    v = down - n * (n @ down)
    if np.linalg.norm(v) < .35:
        w = M[:, 2] * (-1 if n @ M[:, 1] > 0 else 1)
        v = w - n * (n @ w)
    v = v / np.linalg.norm(v)
    return np.cross(v, n), v


def hull_faces(pts):
    """[(ordered vertices, normal)] of the convex hull, coplanar triangles merged. Vertices run clockwise around the
    outward normal in these left-handed coordinates, i.e. counter-clockwise once GeckoLib has mirrored X."""
    pts = np.asarray(pts, float)
    h = ConvexHull(pts)
    groups = []
    for tri, eq in zip(h.simplices, h.equations):
        for g in groups:
            if g[0] @ eq[:3] > .9998 and abs(g[1] - eq[3]) < .06:
                g[2].update(tri); break
        else:
            groups.append([eq[:3], eq[3], set(tri)])
    out = []
    for n, _, ids in groups:
        v = pts[sorted(ids)]; c = v.mean(0)
        a = np.array([1, 0, 0.]) if abs(n[0]) < .8 else np.array([0, 1, 0.])
        a = a - n * (a @ n); a /= np.linalg.norm(a); b = np.cross(n, a)
        o = np.argsort(-np.arctan2((v - c) @ b, (v - c) @ a))
        out.append((v[o], n))
    return out


def clip(poly, n, d):
    """Part of a planar convex polygon with n.x <= d."""
    out, e = [], poly @ n - d
    for i in range(len(poly)):
        a, b, ea, eb = poly[i - 1], poly[i], e[i - 1], e[i]
        if (ea <= 0) != (eb <= 0): out.append(a + (b - a) * ea / (ea - eb))
        if eb <= 0: out.append(b)
    return np.array(out) if len(out) >= 3 else None


def inset(poly, n, c, which=None):
    """Shrink a face polygon by c, only on the edges listed in `which` when given."""
    ctr, q = poly.mean(0), poly
    for i in range(len(poly)):
        if which is not None and not which[i]: continue
        a, b = poly[i - 1], poly[i]
        L = np.linalg.norm(b - a)
        if L < 1e-6: continue
        m = np.cross((b - a) / L, n)
        if m @ (ctr - a) > 0: m = -m
        q = clip(q, m, m @ a - c)
        if q is None: return None
    keep = [i for i in range(len(q)) if np.linalg.norm(q[i] - q[i - 1]) > 1e-3]
    return q[keep] if len(keep) >= 3 else None


def chamfer(pts, c):
    """Hull of pts with every sharp edge cut by c: [(polygon, normal, is_main)]."""
    base = hull_faces(pts)
    if c <= 0: return [(v, n, True) for v, n in base], base
    P = []
    for v, n in base:
        sharp = []
        for i in range(len(v)):
            m = (v[i - 1] + v[i]) / 2
            nb = [k for w, k in base if k @ n < .9998 and abs((m - w[0]) @ k) < .02 and k @ n > -.999]
            nb = [k for k in nb if abs((v[i] - m) @ k) < .02 + 1e-2 * np.linalg.norm(v[i] - m)]
            sharp.append(not nb or min(k @ n for k in nb) < .80)
        q = inset(v, n, c, sharp)
        if q is not None: P.append(q)
    if sum(map(len, P)) < 6: return [(v, n, True) for v, n in base], base
    out = [(v, n, any(n @ k > .9995 for _, k in base)) for v, n in hull_faces(np.vstack(P))]
    return out, base


class Prim:
    """One solid: bone, material, faces in unposed file coordinates, planes for ray casting, mirrored twin source."""
    __slots__ = ('bone', 'mat', 'faces', 'planes', 'twin', 'ctr', 'rad')


def swap(name):
    return 'right_' + name[5:] if name and name.startswith('left_') else name


class Model:
    def __init__(s, name, scale, mats, seed=1):
        s.name, s.k, s.mats, s.seed = name, scale, mats, seed
        s.bones, s.prims = {}, []
        s.rng = np.random.default_rng(seed)

    def bone(s, name, parent, piv, r=(0, 0, 0), only=None):
        """A left_ bone also creates its right_ twin unless only='L'."""
        s.bones[name] = Bone(name, parent, piv, r)
        if name.startswith('left_') and only is None:
            s.bones[swap(name)] = Bone(swap(name), swap(parent), (-piv[0], piv[1], piv[2]), (r[0], -r[1], -r[2]))

    # ---------------------------------------------------------------- solids
    def solid(s, bone, pts, mat, r=None, piv=None, only=None, sym=False, decal=None, bevel=None, panels=None):
        """Bevelled convex hull of pts. left_ parts are mirrored to the right side, sym=True mirrors a centre part."""
        pts = np.asarray(pts, float); size = np.ptp(pts, axis=0)
        kind = s.mats[mat]['kind']
        if bevel is None:
            t = np.sort(size)
            bevel = 0 if t[0] < 5 or t[1] < 9 else float(np.clip(t[0] * .09, 1.1, 4.2))
        M = rot(r or (0, 0, 0)); piv = (pts.min(0) + pts.max(0)) / 2 if piv is None else np.asarray(piv, float)
        pts = piv + (pts - piv) @ M.T
        faces, base = chamfer(pts, bevel)
        p = Prim(); p.bone, p.mat, p.twin, p.faces = bone, mat, None, []
        p.planes = np.array([[*n, n @ v[0]] for v, n in base])
        big = panels if panels is not None else kind in ARMOUR
        want = {f: M @ np.array(NORMAL[f], float) for f in (decal or {})}
        for v, n, main in faces:
            d = next((decal[f] for f, w in want.items() if main and n @ w > .97), None)
            face = Face(v, n, 'main' if main else 'bevel', uv_axes(n, M), d)
            p.faces.append(face)
            if main and big and d is None: p.faces += s.panels(face)
        s._add(p, only, sym)
        return p

    def _add(s, p, only, sym):
        allv = np.vstack([f.v for f in p.faces]); p.ctr = (allv.min(0) + allv.max(0)) / 2; p.rad = np.linalg.norm(allv - p.ctr, axis=1).max()
        s.prims.append(p)
        if (p.bone.startswith('left_') and only is None) or sym:
            q = Prim(); q.bone, q.mat, q.twin = swap(p.bone), p.mat, p
            q.faces, q.planes, q.ctr, q.rad = None, p.planes * (-1, 1, 1, 1), p.ctr * (-1, 1, 1), p.rad
            s.prims.append(q)

    def panels(s, face):
        """Raised armour panels on a large face: split by slightly slanted seams, each piece inset and bevelled."""
        u, v = face.axes
        U, V = face.v @ u, face.v @ v; w, h = np.ptp(U), np.ptp(V)
        if min(w, h) < 24 or w * h < 1500: return []
        g, out, parts = s.rng, [], [face.v]
        for _ in range(int(g.integers(1, 3 if max(w, h) < 90 else 5))):
            i = int(np.argmax([np.ptp(q @ u) * np.ptp(q @ v) for q in parts])); q = parts[i]
            a, b = np.ptp(q @ u), np.ptp(q @ v)
            if max(a, b) < 26: break
            t = math.radians(g.choice([0, 0, 0, 0, 14, -14, 28]))
            d = (u * math.cos(t) + v * math.sin(t)) if a >= b else (v * math.cos(t) + u * math.sin(t))
            e = q @ d; at = e.min() + np.ptp(e) * g.uniform(.3, .7)
            x, y = clip(q, d, at), clip(q, -d, -at)
            if x is None or y is None: continue
            parts[i:i + 1] = [x, y]
        for q in parts:
            q = inset(q, face.n, 2.0)
            if q is None or min(np.ptp(q @ u), np.ptp(q @ v)) < 8: continue
            z = g.random()
            if z < .16: continue                                  # leave a recess
            hgt = 1.6 if z < .7 else 2.8
            if g.random() < .6:                                   # cut one corner of the plate
                su, sv = g.choice([-1, 1], 2); e = (u * su + v * sv) / 2 ** .5; k = q @ e
                q2 = clip(q, e, k.max() - min(np.ptp(q @ u), np.ptp(q @ v)) * g.uniform(.15, .3))
                if q2 is not None: q = inset(q2, face.n, .01)
            top = inset(q, face.n, hgt * .9)
            if top is None or len(top) != len(q): continue
            out += extrude(q, top + face.n * hgt, face, float(g.choice([1, 1, 1, .88, 1.1])))
            if g.random() < .34:                                  # small service hatch on the panel
                c = top.mean(0) + face.n * hgt; a, b = np.ptp(top @ u) * g.uniform(.12, .22), np.ptp(top @ v) * g.uniform(.12, .22)
                if min(a, b) > 2.5:
                    k = np.array([c + u * a * i + v * b * j for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1))])
                    out += extrude(k, k - (k - c) * .14 + face.n * 1.4, face, .8)
        return out

    def box(s, bone, x, y, z, mat, r=None, piv=None, only=None, sym=False, decal=None, bev=None, bevel=None, panels=None,
            top=None, bot=None, front=None, back=None, out=None, auto=True):
        """Box from (min, max) ranges. top/bot/front/back/out = (a0, a1, b0, b1) pull that side's edges inwards along the
        two other axes (out = the +X side). bev=(axis, size) cuts the edges along an axis. Armour boxes without an
        explicit shape get a frustum or a slanted cut so that no plate stays a plain block."""
        L, H = np.array([x[0], y[0], z[0]], float), np.array([x[1], y[1], z[1]], float)
        assert (H > L).all(), (bone, x, y, z)
        d = H - L
        shaped = top or bot or front or back or out or bev
        if auto and not shaped and s.mats[mat]['kind'] in ARMOUR and np.sort(d)[1] > 17:
            top, bot, front, back, out = s._style(bone, L, H, sym, x)
        P = []
        for ix in (0, 1):
            for iy in (0, 1):
                for iz in (0, 1):
                    q = np.array([(L, H)[ix][0], (L, H)[iy][1], (L, H)[iz][2]])
                    if top and iy: q[0] += (top[0], -top[1])[ix]; q[2] += (top[2], -top[3])[iz]
                    if bot and not iy: q[0] += (bot[0], -bot[1])[ix]; q[2] += (bot[2], -bot[3])[iz]
                    if front and not iz: q[0] += (front[0], -front[1])[ix]; q[1] += (front[2], -front[3])[iy]
                    if back and iz: q[0] += (back[0], -back[1])[ix]; q[1] += (back[2], -back[3])[iy]
                    if out and ix: q[1] += (out[0], -out[1])[iy]; q[2] += (out[2], -out[3])[iz]
                    P.append(q)
        if bev:
            a, c = 'xyz'.index(bev[0]), bev[1]; o = [i for i in range(3) if i != a]; P = []
            for i in range(8):
                q = np.array([(L, H)[i >> k & 1][k] for k in range(3)])
                for k in o:
                    w = q.copy(); w[k] += c if (i >> k & 1) == 0 else -c; P.append(w)
        return s.solid(bone, P, mat, r=r, piv=piv if piv is not None else (L + H) / 2, only=only, sym=sym, decal=decal, bevel=bevel, panels=panels)

    def _style(s, bone, L, H, sym, x):
        """Default armour shaping (top, bot, front, back, out)."""
        d, c, p, g = H - L, (L + H) / 2, s.bones[bone].piv, s.rng
        mid = abs(c[0]) < 1e-6
        t = int(np.argmin(d)); k = g.uniform(.10, .20); big = g.uniform(1.4, 2.4)
        lim = lambda v: float(min(v, 15, d[t] * .8 if d[t] < 14 else 99))
        if d[t] < .6 * np.sort(d)[1]:          # plate: sloped edges on the outer face, one slope steeper
            i, j = [a for a in range(3) if a != t]
            e = [lim(k * d[i])] * 2 + [lim(k * d[j])] * 2
            n = int(g.integers(2, 4)) if (i == 0 and (mid or sym)) else int(g.integers(0, 4))
            e[n] = lim(e[n] * big)
            if i == 0 and mid: e[1] = e[0]
            sg = c[t] - p[t]
            if t == 2: return (None, None, e, None, None) if sg <= 0 else (None, None, None, e, None)
            if t == 0: return (None, None, None, None, [e[0], e[1], e[2], e[3]])
            return (e, None, None, None, None) if sg >= 0 else (None, e, None, None, None)
        a, b = lim(k * d[0]), lim(k * d[2])    # block: narrower at the far end with a slanted front or back
        e = [a, a, b * big, b * .5] if g.random() < .5 else [a, a, b * .5, b * big]
        if not mid: e[0] *= .5
        far = c[1] - p[1]
        return (e, None, None, None, None) if far > 0 else (None, e, None, None, None)

    def prof(s, bone, axis, poly, span, mat, end=(1, 1), **kw):
        """Convex profile polygon extruded along axis. poly = [(p, q)] in the other two axes: x -> (z, y), y -> (x, z),
        z -> (x, y). end = scale of the profile at each span position, for sloped caps."""
        a = 'xyz'.index(axis); o = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[a]; c = np.mean(poly, axis=0); P = []
        for t, k in zip(span, end):
            for q in poly:
                w = [0, 0, 0]; w[a] = t; w[o[0]], w[o[1]] = c + (np.array(q) - c) * k; P.append(w)
        return s.solid(bone, P, mat, **kw)

    def cyl(s, bone, centre, rad, half, axis, mat, r=None, piv=None, rad2=None, **kw):
        """Round part; rad2 makes a cone (radius at the + end)."""
        a = 'xyz'.index(axis); o = [i for i in range(3) if i != a]; n = 12 if rad > 13 else 8; P = []
        for sg, R in ((-1, rad), (1, rad2 or rad)):
            for i in range(n):
                q = np.array(centre, float); t = (i + .5) * 2 * math.pi / n
                q[a] += sg * half; q[o[0]] += R * math.cos(t); q[o[1]] += R * math.sin(t); P.append(q)
        kw.setdefault('bevel', min(2.5, half * .3, rad * .16) if rad > 6 else 0)
        s.solid(bone, P, mat, r=r, piv=piv if piv is not None else centre, panels=False, **kw)

    def taper(s, bone, axis, span, r0, r1, n, mat, r=None, piv=None, curve=1.0, **kw):
        """Frustum whose cross section goes from r0 to r1 (each (lo, hi, lo, hi) of the other two axes)."""
        a = 'xyz'.index(axis); u, v = [i for i in range(3) if i != a]; P = []
        for t, e in zip(span, (r0, r1)):
            for i in (0, 1):
                for j in (2, 3):
                    q = [0, 0, 0]; q[a], q[u], q[v] = t, e[i], e[j]; P.append(q)
        if piv is None:
            piv = [0, 0, 0]; piv[a] = span[0]; piv[u] = (r0[0] + r0[1]) / 2; piv[v] = (r0[2] + r0[3]) / 2
        s.solid(bone, P, mat, r=r, piv=piv, **kw)

    def wedge(s, bone, axis, vary, span, e0, e1, w, mat, r=None, piv=None, tipw=1.0, **kw):
        """Trapezoid prism: along `axis` the `vary` extent goes from e0 to e1; w is the extent of the third axis, scaled
        by tipw at the far end."""
        a, v = 'xyz'.index(axis), 'xyz'.index(vary); k = 3 - a - v; P = []; m = sum(w) / 2
        for t, e, f in zip(span, (e0, e1), (1, tipw)):
            for i in (0, 1):
                for j in (0, 1):
                    q = [0, 0, 0]; q[a], q[v], q[k] = t, e[i], m + (w[j] - m) * f; P.append(q)
        s.solid(bone, P, mat, r=r, piv=piv, **kw)

    # ---------------------------------------------------------------- kinematics
    def matrices(s, pose=None):
        out, pose = {}, pose or {}

        def get(n):
            if n not in out:
                b = s.bones[n]; d = pose.get(n, {})
                m = about(b.piv, b.rot + np.array(d.get('r', (0, 0, 0)), float), d.get('p', (0, 0, 0)))
                out[n] = get(b.parent) @ m if b.parent else m
            return out[n]
        for n in s.bones: get(n)
        return out

    def faces_of(s, p):
        """[(vertices, normal)] of a part, mirrored for right-hand twins (winding reversed)."""
        if p.twin is None: return [(f.v, f.n) for f in p.faces]
        return [(f.v[::-1] * (-1, 1, 1), f.n * (-1, 1, 1)) for f in p.twin.faces]

    def finish(s):
        """Scale to model units and drop the mech so that its feet stand on y=0."""
        for b in s.bones.values(): b.piv *= s.k
        for p in s.prims:
            p.planes = p.planes * (1, 1, 1, s.k); p.ctr = p.ctr * s.k; p.rad *= s.k
            for f in p.faces or (): f.v = f.v * s.k
        m = s.matrices()
        low = min((m[p.bone][:3, :3] @ v.T).T[:, 1].min() + m[p.bone][1, 3] for p in s.prims if 'foot' in p.bone for v, _ in s.faces_of(p))
        for b in s.bones.values():
            if b.name != 'root': b.piv[1] -= low
        for p in s.prims:
            p.planes[:, 3] -= p.planes[:, 1] * low; p.ctr = p.ctr - (0, low, 0)
            for f in p.faces or (): f.v = f.v - (0, low, 0)
        return s


def extrude(lo, hi, face, tone):
    """Side quads and top of a raised panel (lo and hi have matching vertices in face winding)."""
    out = []
    for i in range(len(lo)):
        a, b, c, d = lo[i - 1], lo[i], hi[i], hi[i - 1]
        n = np.cross(b - a, d - a); L = np.linalg.norm(n)
        if L < 1e-9: continue
        n /= L
        if n @ ((a + b) / 2 - lo.mean(0)) < 0: n = -n
        out.append(Face([a, b, c, d], n, 'bevel', uv_axes(n, np.eye(3)), tone=tone))
    out.append(Face(hi, face.n, 'main', face.axes, tone=tone))
    return out


def euler(m):
    """Matrix in file coordinates -> Bedrock rotation (inverse of rot())."""
    sy = -m[2, 0]
    y = math.asin(max(-1, min(1, sy)))
    if abs(sy) < .99999:
        x, z = math.atan2(m[2, 1], m[2, 2]), math.atan2(m[1, 0], m[0, 0])
    else:
        x, z = math.atan2(-m[1, 2], m[1, 1]), 0
    return (-math.degrees(x), math.degrees(y), -math.degrees(z))


def spline(pts, n):
    """Unit tangents at n equally spaced arc positions of a Catmull-Rom curve."""
    p = np.asarray(pts, float); p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.linspace(0, 1, 24, endpoint=False)[:, None]; out = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    q = np.vstack(out + [p[-2][None]]); L = np.r_[0, np.cumsum(np.linalg.norm(np.diff(q, axis=0), axis=1))]
    s = np.linspace(0, L[-1], n + 1); r = np.stack([np.interp(s, L, q[:, i]) for i in range(3)], 1)
    d = np.diff(r, axis=0)
    return d / np.linalg.norm(d, axis=1)[:, None]


def aim_chain(dirs):
    """Bone rotations that point a +Y chain along the given directions, each by the smallest possible turn."""
    P, out = np.eye(3), []
    for d in dirs:
        l = P.T @ d; c = l[1]
        if c < -.999: B = np.diag([1., -1., -1.])
        else:
            v = np.cross((0, 1, 0), l); K = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
            B = np.eye(3) + K + K @ K / (1 + c)
        r = euler(B); out.append(tuple(r)); P = P @ rot(r)
    return out


# -------------------------------------------------------------------- painting
def shade(col, f):
    return np.clip(np.asarray(col, float) * f, 0, 255)


def noise(rng, w, h, cell):
    a = rng.random((max(2, h // cell + 2), max(2, w // cell + 2)))
    im = Image.fromarray((a * 255).astype('uint8')).resize((w, h), Image.BICUBIC)
    return np.asarray(im, float) / 255 - .5


def paint(mat, w, h, rng, dist, decal=None):
    """RGB float array, glow mask (h, w), roughness style for one face."""
    kind, base = mat['kind'], np.array(mat['col'], float)
    a = np.ones((h, w, 3)) * base
    glow = np.zeros((h, w))
    n = noise(rng, w, h, 6)[..., None] * .10 + (rng.random((h, w, 1)) - .5) * .05
    a *= 1 + n
    line = shade(base, .38)
    hi = np.clip(base * 1.32 + 10, 0, 255)

    def frame():
        """Darkened rim with a worn, lit line inside it, plus dirt running down from the upper edge."""
        run = np.repeat(noise(rng, w, 2, 3)[:1], h, 0) + .1
        a[:] *= (1 - np.clip(run, 0, 1) * np.clip(1 - np.arange(h) / max(8, h * .7), 0, 1)[:, None] * .55)[..., None]
        a[:] *= (1.05 - .13 * np.arange(h) / h)[:, None, None]
        wear = (dist >= 1) & (dist < 2) & (noise(rng, w, h, 5) > .02)
        a[wear] = a[wear] * .72 + hi * .28
        a[dist < 1] *= .62

    if kind == 'plate':
        # clean plates: the seams are real geometry, so paint only adds sparse marks
        if min(w, h) > 15:
            z = rng.random()
            if z < .30:                                        # panel line with a kink
                up = w >= h; L = w if up else h; m = int(L * rng.uniform(.25, .75)); k = int((h if up else w) * rng.uniform(.35, .65))
                q = a if up else a.transpose(1, 0, 2); o = min(L - 2, m + 3)
                q[:k, m] = line; q[k, m:o + 1] = line; q[k:, o] = line
            elif z < .45:                                      # vent
                vx, vy = int(w * rng.uniform(.2, .5)), int(h * rng.uniform(.2, .6))
                for i in range(0, 7, 2): a[vy + i:vy + i + 1, vx:vx + max(5, w // 4)] = line
            elif z < .75:                                      # rivets
                for bx, by in ((4, 4), (w - 5, h - 5), (w - 5, 4)): a[by, bx] = line
        frame()
        scratch(a, rng, hi, w * h // 700)
    elif kind == 'camo':
        patch = noise(rng, w, h, 9)
        a[patch > .10] *= 1.10
        a[patch < -.14] *= .86
        dark = np.array(mat['dark'], float)
        for _ in range(max(1, w * h // 62)):      # short crossing strokes of the reference camouflage
            x, y, l = int(rng.integers(0, w)), int(rng.integers(0, h)), int(rng.integers(5, 13))
            t = 1 if rng.random() < .55 else 2
            if rng.random() < .5:
                a[y:y + t, x:x + l] = dark
                if rng.random() < .6: a[y:y + l // 2 + 1, x + l // 2:x + l // 2 + 1] = dark
            else:
                a[y:y + l, x:x + t] = dark
                if rng.random() < .6: a[y + l // 2:y + l // 2 + 1, x:x + l // 2 + 1] = dark
        frame()
    elif kind == 'crack':      # weathered black armour split by voronoi cracks
        k = max(2, w * h // 170)
        px, py = rng.random(k) * w, rng.random(k) * h
        yy, xx = np.mgrid[0:h, 0:w]
        d = np.sort(np.abs(xx[..., None] - px) * .8 + np.abs(yy[..., None] - py) + 0, axis=2)
        cell = np.argmin(np.abs(xx[..., None] - px) * .8 + np.abs(yy[..., None] - py), axis=2)
        a *= (1 + (rng.random(k)[cell] - .5) * .30)[..., None]
        edge = (d[..., 1] - d[..., 0]) if k > 1 else np.full((h, w), 9)
        a[edge < 1.0] = shade(base, .42)
        a[(edge >= 1.0) & (edge < 2.0)] *= 1.25
        frame()
    elif kind == 'line':       # clean paint with thin stepped panel lines
        for _ in range(w * h // 420):
            x, y = int(rng.integers(0, w)), int(rng.integers(0, h))
            for turn in range(int(rng.integers(2, 4))):
                l = int(rng.integers(4, 13))
                if turn % 2: a[y:y + l, x] *= .58; y = min(h - 1, y + l)
                else: a[y, x:x + l] *= .58; x = min(w - 1, x + l)
        frame()
    elif kind == 'digi':       # stone camouflage: blotches in three greys
        q = noise(rng, w, h, 7) + noise(rng, w, h, 3) * .7
        a[q > .14] *= 1.34
        a[q < -.10] *= .60
        a[q < -.24] *= .62
        frame()
    elif kind == 'hex':        # lattice of cubes seen from a corner
        yy, xx = np.mgrid[0:h, 0:w].astype(float); r = mat.get('cell', 9.); H = r * 3 ** .5 / 2
        row = np.floor(yy / (1.5 * r)); best = np.full((h, w), 1e9); cu, cv = np.zeros((h, w)), np.zeros((h, w))
        for dr in (-1, 0, 1):
            cy = (row + dr) * 1.5 * r; off = ((row + dr) % 2) * H; cx = np.round((xx - off) / (2 * H)) * 2 * H + off
            d = np.hypot(xx - cx, yy - cy); m = d < best; best[m] = d[m]; cu[m] = (xx - cx)[m]; cv[m] = (yy - cy)[m]
        edge = np.maximum(np.abs(cu), np.maximum(np.abs(cu * .5 + cv * .866), np.abs(cu * .5 - cv * .866))) > H - .75
        spoke = ((np.abs(cu) < .6) & (cv > 0)) | ((np.abs(cv * .866 + cu * .5) < .6) & (cu > 0)) | ((np.abs(cv * .866 - cu * .5) < .6) & (cu < 0))
        a[edge | spoke] = a[edge | spoke] * .45 + hi * .55
        frame()
    elif kind == 'rib':
        for y in range(0, h, 4):
            a[y] *= .55
            if y + 1 < h: a[y + 1] = a[y + 1] * .5 + hi * .5
        if w > 14:
            a[:, w // 3] *= .6; a[:, w - w // 3] *= .6
        frame()
    elif kind == 'glow':
        yy, xx = np.mgrid[0:h, 0:w]
        r = np.maximum(np.abs(xx - (w - 1) / 2) / max(1, w / 2), np.abs(yy - (h - 1) / 2) / max(1, h / 2))
        a = base * (1.0 - .35 * r[..., None]) + np.array([255, 255, 255.]) * (np.clip(.75 - r, 0, 1) * mat.get('hot', .7))[..., None]
        glow[:] = 1
    elif kind == 'warhead':
        yy, xx = np.mgrid[0:h, 0:w]
        r = np.hypot((xx - (w - 1) / 2) / (w / 2), (yy - (h - 1) / 2) / (h / 2))
        a[:] = shade(base, .30)
        a[r < .95] = shade(base, .75); a[r < .80] = base
        a[(r < .62)] = np.array([70, 92, 120.]); a[r < .34] = np.array([196, 226, 246.])
        a[(np.hypot((xx - w * .36) / w, (yy - h * .32) / h) < .12)] = 250
    else:                      # flat metal
        frame()

    if decal:
        decal(a, glow, w, h)
    return a, glow


def scratch(a, rng, hi, n):
    h, w = a.shape[:2]
    for _ in range(n):
        x, y = int(rng.integers(0, w)), int(rng.integers(0, h))
        l = int(rng.integers(1, 4))
        if rng.random() < .5: a[y, x:x + l] = a[y, x:x + l] * .6 + hi * .4
        else: a[y:y + l, x] *= .7


# ---- decals: drawn on one face, coordinates 0..1
def poly_decal(polys, col, glow=True):
    def f(a, g, w, h):
        im = Image.new('L', (w * 4, h * 4), 0)
        d = ImageDraw.Draw(im)
        for p in polys:
            if len(p) == 2:
                d.line([(x * w * 4, y * h * 4) for x, y in p], fill=255, width=7)
            else:
                d.polygon([(x * w * 4, y * h * 4) for x, y in p], fill=255)
        m = np.asarray(im.resize((w, h), Image.BOX), float) / 255
        on = m > .45
        a[on] = np.array(col, float) * (.8 + .2 * m[on])[:, None]
        if glow: g[on] = 1
    return f


FONT = {'M': ('10001', '11011', '10101', '10101', '10001', '10001', '10001'), 'K': ('10001', '10010', '10100', '11000', '10100', '10010', '10001'),
        '-': ('000', '000', '000', '111', '000', '000', '000'), '1': ('010', '110', '010', '010', '010', '010', '111')}


def text_decal(text, at, col, width=.46):
    def f(a, g, w, h):
        cols = sum(len(FONT[ch][0]) + 1 for ch in text) - 1
        px = max(1, int(round(w * width / cols)))
        x, y = int(at[0] * w), int(at[1] * h)
        for ch in text:
            for j, row in enumerate(FONT[ch]):
                for i, b in enumerate(row):
                    if b == '1': a[y + j * px:y + j * px + px, x + i * px:x + i * px + px] = col
            x += (len(FONT[ch][0]) + 1) * px
        a[y - 4 * px:y - 3 * px, int(at[0] * w):x - px] = col
    return f


# -------------------------------------------------------------------- ambient occlusion
RAYS = 36


def ao_faces(m):
    """Brightness grid for every authored face, ray cast against all solids in the rest pose. Fully buried -> None."""
    mats = m.matrices(); P = len(m.prims)
    W = []                                                   # world planes, padded to a common count
    for p in m.prims:
        R, t = mats[p.bone][:3, :3], mats[p.bone][:3, 3]; n = p.planes[:, :3] @ R.T
        W.append(np.c_[n, p.planes[:, 3] + n @ t])
    C = np.array([mats[p.bone][:3, :3] @ p.ctr + mats[p.bone][:3, 3] for p in m.prims]); rad = np.array([p.rad for p in m.prims])
    g = np.random.default_rng(7); D = g.normal(size=(RAYS, 3)); D /= np.linalg.norm(D, axis=1)[:, None]
    pts, nrm, slot = [], [], []; reach = 34.0
    for i, p in enumerate(m.prims):
        if p.twin is not None: continue
        R, t = mats[p.bone][:3, :3], mats[p.bone][:3, 3]
        for j, f in enumerate(p.faces):
            u, v = f.axes; U, V = f.v @ u, f.v @ v; c = f.v.mean(0)
            gu, gv = (int(np.clip(np.ptp(q) // 6, 3, 8)) for q in (U, V))
            q = np.array([c + u * (U.min() + (a + .5) / gu * np.ptp(U) - c @ u) + v * (V.min() + (b + .5) / gv * np.ptp(V) - c @ v) for b in range(gv) for a in range(gu)])
            for a in range(len(f.v)):                        # pull samples back into the polygon
                e = f.v[a] - f.v[a - 1]; o = np.cross(e, f.n); o /= np.linalg.norm(o) + 1e-9
                if o @ (c - f.v[a]) > 0: o = -o
                over, back = (q - f.v[a]) @ o, max(1e-6, -(c - f.v[a]) @ o)
                k = np.clip((over + .05) / np.maximum(over + back, 1e-6), 0, 1)[:, None]; q = q + (c - q) * k
            slot.append((i, j, gu, gv, sum(map(len, pts)) if not pts else slot_end)); slot_end = slot[-1][4] + len(q)
            pts.append((q @ R.T) + t); nrm.append(np.repeat((R @ f.n)[None], len(q), 0))
    X = (np.vstack(pts)).astype('f4'); N = np.vstack(nrm).astype('f4'); X = X + N * .22
    own = np.concatenate([[s[0]] * (s[2] * s[3]) for s in slot])
    bone = np.array([p.bone for p in m.prims])
    best = np.full((len(X), RAYS), reach, 'f4'); buried = np.zeros(len(X), bool)
    S = np.sign(N @ D.T); S[S == 0] = 1
    for i in range(P):
        near = np.where(np.linalg.norm(X - C[i], axis=1) < reach + rad[i])[0]
        if not len(near): continue
        A = W[i].astype('f4'); num = A[:, 3][None] - X[near] @ A[:, :3].T      # (pts, planes), >0 inside
        inside = (num > .05).all(1); buried[near[inside & (bone[own[near]] == bone[i]) & (own[near] != i)]] = True
        den = (D @ A[:, :3].T)[None] * S[near][:, :, None]                      # (pts, rays, planes)
        with np.errstate(divide='ignore', invalid='ignore'): t = num[:, None, :] / den
        lo = np.where(den < 0, t, -np.inf).max(2); hi = np.where(den > 0, t, np.inf).min(2)
        hit = (hi > np.maximum(lo, 0)) & ~((np.abs(den) < 1e-9) & (num[:, None, :] < 0)).any(2)
        if (own[near] == i).any(): hit[own[near] == i] = False
        best[near] = np.where(hit, np.minimum(best[near], np.maximum(lo, 0)), best[near])
    cw = np.abs(N @ D.T); A = (cw * (best / reach) ** .6).sum(1) / cw.sum(1)
    return {(i, j): (None if buried[at:at + gu * gv].all() else A[at:at + gu * gv].reshape(gv, gu)) for i, j, gu, gv, at in slot}


# -------------------------------------------------------------------- atlas + export
def pack(sizes, W, H):
    """Shelf packing, None when it does not fit."""
    order = sorted(range(len(sizes)), key=lambda i: (-sizes[i][1], -sizes[i][0]))
    pos, x, y, sh = [None] * len(sizes), 0, 0, 0
    for i in order:
        w, h = sizes[i]
        if x + w > W: x, y, sh = 0, y + sh, 0
        if y + h > H: return None
        pos[i] = (x, y); x += w; sh = max(sh, h)
    return pos


LEVELS, SW = 12, 3


def build(m, tex=1024, unit=1.0, paints=None):
    """-> geo.json dict, mesh dict, colour / glow / labPBR images. unit scales the exported geometry. paints = {name:
    materials} paints the same layout several times; the colour image is then a dict of images."""
    ao = ao_faces(m)
    faces = [(i, j) for (i, j), a in ao.items() if a is not None]
    F = lambda k: m.prims[k[0]].faces[k[1]]
    ext = {k: (np.ptp(F(k).v @ F(k).axes[0]), np.ptp(F(k).v @ F(k).axes[1])) for k in faces}
    painted = [k for k in faces if F(k).kind == 'main' and min(ext[k]) > 1.2 and ext[k][0] * ext[k][1] > 8]
    names = list(m.mats); sw_h = SW * len(names)
    for dens in np.arange(2.0, .2, -.05):
        sizes = [tuple(max(2, int(math.ceil(v * dens))) + 2 for v in ext[k]) for k in painted]   # 1 texel gutter
        pos = pack(sizes, tex, tex - sw_h)
        if pos: break
    uvs = {}

    def atlas(mats):
        rgb, mask, spec = (np.zeros((tex, tex, 4), 'uint8') for _ in range(3))
        for r, n in enumerate(names):                             # flat swatches: bevels and tiny faces, by brightness
            mt = mats[n]; col = np.array(mt['col'], float); y = tex - sw_h + r * SW
            for l in range(LEVELS):
                for t in range(3):                                # panel tones
                    f = (.42 + .74 * l / (LEVELS - 1)) * (.86, 1.0, 1.12)[t]
                    c = col if mt['kind'] == 'glow' else np.clip(col * 1.08 + 4, 0, 255) * f
                    x = (l * 3 + t) * SW
                    rgb[y:y + SW, x:x + SW] = (*np.clip(c, 0, 255), 255); spec[y:y + SW, x:x + SW] = (*mt.get('spec', (150, 200)), 0, 255)
                    if mt['kind'] == 'glow': mask[y:y + SW, x:x + SW] = 255
        for k, (w, h), (x, y) in zip(painted, sizes, pos):
            f, p = F(k), m.prims[k[0]]; mt = mats[p.mat]
            U, V = f.v @ f.axes[0], f.v @ f.axes[1]
            tx, ty = (U - U.min()) * dens + 1, (V - V.min()) * dens + 1
            g = np.random.default_rng(zlib.crc32(f'{m.seed}/{k}'.encode()))
            yy, xx = np.mgrid[0:h, 0:w] + .5; dist = np.full((h, w), 99.)
            poly = np.c_[tx, ty]; cx = poly.mean(0)
            for a in range(len(poly)):
                e = poly[a] - poly[a - 1]; L = np.hypot(*e)
                if L < .5: continue
                nn = np.array([-e[1], e[0]]) / L
                if nn @ (cx - poly[a]) < 0: nn = -nn
                dist = np.minimum(dist, (xx - poly[a][0]) * nn[0] + (yy - poly[a][1]) * nn[1])
            a, gl = paint(mt, w, h, g, dist, f.decal)
            k2 = np.asarray(Image.fromarray((np.clip(ao[k], 0, 1) * 255).astype('uint8')).resize((w, h), Image.BILINEAR), float)[..., None] / 255
            a = np.where(gl[..., None] > 0, a, a * np.clip(.40 + .66 * k2, 0, 1.04) * f.tone)
            rgb[y:y + h, x:x + w, :3] = np.clip(a, 0, 255); rgb[y:y + h, x:x + w, 3] = 255
            mask[y:y + h, x:x + w][gl > 0] = 255; spec[y:y + h, x:x + w] = (*mt.get('spec', (150, 200)), 0, 255)
            uvs[k] = np.c_[x + tx, y + ty] / tex
        return [Image.fromarray(a) for a in (rgb, mask, spec)]

    colour, glow, labpbr = atlas(m.mats)
    if paints: colour = {n: atlas(q)[0] for n, q in paints.items()}
    ps = set(painted)
    for k in faces:
        if k in ps: continue
        f = F(k); l = int(np.clip(round((float(ao[k].mean()) * .66 / .74 + (.40 - .42) / .74) * (LEVELS - 1)), 0, LEVELS - 1)); t = 0 if f.tone < .95 else 2 if f.tone > 1.05 else 1
        c = ((l * 3 + t) * SW + SW / 2, tex - sw_h + names.index(m.prims[k[0]].mat) * SW + SW / 2)
        uvs[k] = np.tile(np.array(c) / tex, (len(f.v), 1))
    mesh, quads, lit = {b: [] for b in m.bones}, 0, {b: 0 for b in m.bones}
    glows = lambda p, f: m.mats[p.mat]['kind'] == 'glow' or f.decal is not None
    src = {id(p): i for i, p in enumerate(m.prims)}
    for want, p in [(w, p) for w in (True, False) for p in m.prims]:       # glowing faces come first
        i = src[id(p.twin or p)]
        for j, f in enumerate((p.twin or p).faces):
            if (i, j) not in uvs or glows(p, f) != want: continue
            v, uv = f.v, uvs[i, j]
            if p.twin is not None: v, uv = v[::-1] * (-1, 1, 1), uv[::-1]
            v = v * (-unit, unit, unit)                       # file -> GeckoLib model space
            for a in range(1, len(v) - 1, 2):                 # fan of quads, last one may be a triangle
                q = [0, a, a + 1, min(a + 2, len(v) - 1)]; quads += 1; lit[p.bone] += want
                for b in q: mesh[p.bone] += [round(float(x), 2) for x in v[b]] + [round(float(x), 5) for x in uv[b]]
    r4 = lambda v: [round(float(q), 3) + 0. for q in v]
    bones = []
    for b in m.bones.values():
        e = {'name': b.name}
        if b.parent: e['parent'] = b.parent
        e['pivot'] = r4(b.piv * unit)
        if b.rot.any(): e['rotation'] = r4(b.rot)
        if mesh[b.name]: e['cubes'] = [{'origin': r4(b.piv * unit - .5), 'size': [1, 1, 1], 'uv': {}}]   # slot for the mesh
        bones.append(e)
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
        'identifier': 'geometry.' + m.name, 'texture_width': tex, 'texture_height': tex,
        'visible_bounds_width': 24, 'visible_bounds_height': 24, 'visible_bounds_offset': [0, 8, 0]}, 'bones': bones}]}
    print(f'{m.name}: {len(m.bones)} bones, {len(m.prims)} solids, {quads} quads, texel density {dens:.2f}')
    return geo, {b: q for b, q in mesh.items() if q}, lit, colour, glow, labpbr
