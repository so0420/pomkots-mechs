"""Keeps models in one piece: finds groups of solids that touch nothing else and joins each to its nearest neighbour by a rod."""
import numpy as np
from scipy.optimize import linprog, nnls


def shapes(m, prims):
    """Per solid, in the rest pose: unit normals, distances, corner points."""
    M, out = m.matrices(), []
    for p in prims:
        R, t = M[p.bone][:3, :3], M[p.bone][:3, 3]; L = np.linalg.norm(p.planes[:, :3], axis=1)[:, None]
        n = p.planes[:, :3] / L @ R.T; f = p.faces if p.faces is not None else p.twin.faces
        v = np.vstack([q.v for q in f]) * ((1, 1, 1) if p.faces is not None else (-1, 1, 1))
        out.append((n, p.planes[:, 3] / L[:, 0] + n @ t, v @ R.T + t))
    return out


def loose(m, need, pad, prims):
    """-> [(group, (overlap, i in the group, j outside) or None)] for every group but the largest. Overlap < 0: a gap."""
    H = shapes(m, prims); k = len(H); lo = np.array([h[2].min(0) for h in H]); hi = np.array([h[2].max(0) for h in H]); par = list(range(k)); near = []

    def find(a):
        while par[a] != a: a = par[a]
        return a
    for i in range(k):
        for j in np.flatnonzero(((lo[i] - pad <= hi[:i]) & (lo[:i] - pad <= hi[i])).all(1)):
            if find(i) == find(j): continue
            A = np.vstack([H[i][0], H[j][0]])             # largest ball inside both, negative when they are apart
            r = linprog([0, 0, 0, -1], np.c_[A, np.ones(len(A))], np.r_[H[i][1], H[j][1]], bounds=(None, None), method='highs')
            if r.status: continue
            if -r.fun > need: par[find(i)] = find(j)
            else: near.append((-r.fun, i, int(j)))
    g = {}
    for i in range(k): g.setdefault(find(i), []).append(i)
    out = []
    for c in sorted(g.values(), key=len, reverse=True)[1:]:
        s = set(c); e = [(q, i, j) if i in s else (q, j, i) for q, i, j in near if (i in s) != (j in s)]
        out.append((c, max(e) if e else None))
    return out, H


def closest(a, b):
    """Nearest points of two convex hulls."""
    w = 1e3 * max(np.ptp(a), np.ptp(b)); A = np.vstack([np.c_[a.T, -b.T], w * np.r_[np.ones(len(a)), np.zeros(len(b))], w * np.r_[np.zeros(len(a)), np.ones(len(b))]])
    x = nnls(A, np.r_[0, 0, 0, w, w], maxiter=5000)[0]; return x[:len(a)] @ a, x[len(a):] @ b


def attach(m, mat, unit=1.0, need=.25, pad=40.0, bone=None):
    """unit = size of a sheet pixel; bone = look at this moving part alone. Returns the number of rods."""
    count = 0; pick = lambda: [p for p in m.prims if bone in (None, p.bone)]
    for _ in range(5):
        prims = pick(); groups, H = loose(m, need * unit, pad * unit, prims); M = m.matrices(); todo = []
        for c, e in groups:
            if e is None: raise ValueError(f'{m.name}: {prims[c[0]].bone} is far from everything')
            _, i, j = e
            if prims[i].twin is not None and prims[i].bone.startswith('right_'): continue          # comes with its left twin
            todo.append((i, j))
        if not todo: break
        for i, j in todo:
            a, b = closest(H[i][2], H[j][2]); ca, cb = H[i][2].mean(0), H[j][2].mean(0)
            size = min(np.sort(np.ptp(H[i][2], axis=0))[1], np.sort(np.ptp(H[j][2], axis=0))[1]); r = float(np.clip(size * .28, 2.5 * unit, 12 * unit))
            dip = lambda p, q: p + (q - p) * min(.9, (r + 4 * unit) / max(np.linalg.norm(q - p), 1e-6))
            a, b = dip(a, ca), dip(b, cb); d = b - a; L = np.linalg.norm(d); d = d / L if L > 1e-6 else np.array([0, 1., 0])
            u = np.cross(d, (1, 0, 0) if abs(d[0]) < .8 else (0, 1, 0)); u /= np.linalg.norm(u); v = np.cross(d, u)
            pts = np.array([q + (u * np.cos(t) + v * np.sin(t)) * r for q in (a, b) for t in np.arange(8) * np.pi / 4])
            p = prims[i]; R = M[p.bone]
            twins = [o for o in m.prims if o.twin is p]
            m.solid(p.bone, (pts - R[:3, 3]) @ R[:3, :3], mat, panels=False, bevel=0, only=None if twins else 'L', sym=any(o.bone == p.bone for o in twins)); count += 1
    prims = pick(); left = [c for c, _ in loose(m, need * unit, pad * unit, prims)[0]]
    if left: raise ValueError(f'{m.name}: still loose: {[prims[c[0]].bone for c in left]}')
    return count
