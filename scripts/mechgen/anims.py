"""Animations for PMB09-PMB13: key poses in sheet pixels, feet solved by two-bone IK, tentacles by spline curves.

A key is (time, {channel: value}). Channels: y, z (hip shift), hip, spine, body, head, any bone name -> added rotation;
L../R.. pairs: arm, fore, hand (right values are mirrored), foot = (z, y, pitch, outward); 'bone@p' position, 'bone@s'
scale; Ltu/Ltm/Ltl (and R..) tentacle control points or a curve name. Every channel eases between the keys naming it.
+rx: hanging limbs swing back, upright parts bow forward. +ry: turn right. -rz on the left side: away from the body.
"""
import json, math
import numpy as np
from core import rot, euler, spline, aim_chain
from mechs import REST, NSEG

FPS = 20
WING = (-123, 13.4, 12.2)      # turns PMB13's wing from raised to swept back and level
ALIAS = {'hip': 'hips', 'arm': '_upper_arm', 'fore': '_lower_arm', 'hand': '_hand', 'fingers': '_fingers'}
SIDE = {'L': 'left', 'R': 'right'}
CURVES = {
    'rest': REST,
    'raise': {'left_tu': [(34, 748, 78), (80, 860, 160), (150, 980, 130), (180, 1030, 20), (175, 1010, -110), (170, 985, -220)],
              'left_tm': [(30, 668, 72), (130, 690, 170), (240, 710, 150), (300, 725, 30), (290, 730, -100), (280, 725, -210)],
              'left_tl': [(42, 590, 74), (130, 520, 190), (250, 440, 160), (310, 420, 30), (290, 430, -100), (275, 435, -210)]},
    'coil': {'left_tu': [(34, 748, 78), (100, 840, 180), (170, 940, 220), (200, 980, 140), (190, 930, 70), (170, 880, 60)],
             'left_tm': [(30, 668, 72), (120, 700, 190), (230, 730, 240), (290, 720, 170), (280, 670, 90), (240, 650, 60)],
             'left_tl': [(42, 590, 74), (130, 560, 200), (250, 520, 250), (320, 480, 180), (300, 420, 90), (260, 400, 50)]},
    'stab': {'left_tu': [(34, 748, 78), (110, 850, 110), (150, 850, -20), (120, 740, -170), (80, 620, -330), (60, 560, -420)],
             'left_tm': [(30, 668, 72), (150, 690, 130), (220, 660, 0), (170, 580, -160), (90, 500, -320), (60, 470, -410)],
             'left_tl': [(42, 590, 74), (160, 520, 160), (240, 420, 30), (180, 360, -140), (90, 340, -300), (60, 330, -400)]},
    'spin': {'left_tu': [(34, 748, 78), (120, 790, 130), (250, 780, 130), (380, 760, 80), (500, 740, 0), (580, 730, -60)],
             'left_tm': [(30, 668, 72), (130, 660, 160), (260, 620, 170), (390, 590, 110), (500, 570, 30), (580, 560, -40)],
             'left_tl': [(42, 590, 74), (130, 500, 170), (250, 420, 190), (380, 380, 130), (490, 360, 40), (570, 350, -30)]},
    'limp': {'left_tu': [(34, 748, 78), (80, 740, 170), (130, 620, 210), (150, 480, 200), (160, 360, 180), (165, 300, 160)],
             'left_tm': [(30, 668, 72), (100, 640, 160), (180, 520, 190), (210, 390, 180), (220, 280, 150), (225, 230, 130)],
             'left_tl': [(42, 590, 74), (110, 620, 180), (220, 570, 260), (300, 460, 270), (345, 380, 230), (370, 350, 160)]},
    'slam': {'left_tu': [(34, 748, 78), (90, 880, 0), (120, 870, -180), (120, 740, -340), (110, 560, -430), (105, 430, -460)],
             'left_tm': [(30, 668, 72), (170, 780, 60), (270, 800, -80), (280, 680, -260), (250, 480, -370), (235, 350, -400)],
             'left_tl': [(42, 590, 74), (200, 640, 70), (340, 640, -20), (380, 520, -180), (350, 320, -290), (335, 200, -320)]}}


class Rig:
    """Unscaled model plus the leg solver."""
    def __init__(s, m):
        s.m = m; s.base = {n: b.rot for n, b in m.bones.items()}; s.rest = m.matrices()
        s.mk2 = 'left_tu0' in m.bones
        z = np.concatenate([f.v[:, 2] for p in m.prims if p.bone == 'left_foot' for f in p.faces if f.v[:, 1].min() < 20]); s.sole = (z.max(), -z.min())

    def leg(s, side, M, foot, out):
        b = s.m.bones; u, l, f = (f'{side}_{n}' for n in ('upper_leg', 'lower_leg', 'foot'))
        sg = 1 if side == 'left' else -1
        z, y, pitch, x = (list(foot) + [0] * 4)[:4]
        h, w = b[f].piv[1], abs(math.radians(pitch))              # tilted feet stand on the toe or the heel
        y += h * math.cos(w) + s.sole[int(pitch > 0)] * math.sin(w) - h
        F0 = s.rest[f]; A = (F0 @ np.r_[b[f].piv, 1])[:3] + np.array([x * sg, y, z])
        R, H = M[:3, :3], (M @ np.r_[b[u].piv, 1])[:3]; v = R.T @ (A - H)
        L1, L2 = b[u].piv[1] - b[l].piv[1], b[l].piv[1] - b[f].piv[1]
        d = math.hypot(v[0], v[1]); c = math.atan2(-v[0], -v[1] if v[1] < 0 else d * .2)
        L = min(math.hypot(d, v[2]), (L1 + L2) * .9995); L = max(L, abs(L1 - L2) + 25)
        k = math.pi - math.acos(np.clip((L1 * L1 + L2 * L2 - L * L) / (2 * L1 * L2), -1, 1))
        a = math.atan2(v[2], d) - math.atan2(L2 * math.sin(k), L1 + L2 * math.cos(k))
        ru, rl = np.degrees((a, 0, c)), np.degrees((k, 0, 0))
        G = R @ rot(ru) @ rot(rl); W = rot((pitch, 0, 0)) @ F0[:3, :3]
        out[u], out[l], out[f] = ru - s.base[u], rl - s.base[l], np.array(euler(G.T @ W)) - s.base[f]

    def solve(s, ch):
        """Channel values -> ({bone: added rotation}, {bone: position}, {bone: scale})."""
        r, p, sc = {}, {}, {}
        for k, v in ch.items():
            if k in ('y', 'z') or k[1:] in ('foot', 'tu', 'tm', 'tl'): continue
            t = p if k.endswith('@p') else sc if k.endswith('@s') else r; n = k.split('@')[0]
            if n[0] in SIDE and n[1:] in ALIAS:
                sg = 1 if n[0] == 'L' else -1; r[SIDE[n[0]] + ALIAS[n[1:]]] = np.array(v, float) * (1, sg, sg)
            elif n in ALIAS: r[ALIAS[n]] = np.array(v, float)
            else: t[n] = np.array(v, float)
        p['hips'] = np.array([0, ch.get('y', 0), ch.get('z', 0)], float) + p.get('hips', 0)
        r = {n: v for n, v in r.items() if n in s.m.bones}
        hip = s.m.matrices({n: dict(r=r.get(n, (0, 0, 0)), p=p.get(n, (0, 0, 0))) for n in ('root', 'hips')})
        # feet stay on the ground whatever the hips do; only the root carries them along
        s_root = hip['root']; inv = np.linalg.inv(s_root)
        for sd, side in SIDE.items(): s.leg(side, inv @ hip['hips'], ch.get(sd + 'foot', (0,)), r)
        if s.mk2:
            for sd, side in SIDE.items():
                for t in ('tu', 'tm', 'tl'):
                    v = ch.get(sd + t)
                    if v is None: v = REST['left_' + t]
                    for i, q in enumerate(aim_chain(spline(np.reshape(v, (-1, 3)), NSEG + 1))):
                        n = f'left_{t}{i}' if i < NSEG else f'left_{t}_tip'
                        q = (np.array(q) - s.base[n] + 180) % 360 - 180
                        r[n if side == 'left' else 'right' + n[4:]] = q * ((1, 1, 1) if side == 'left' else (1, -1, -1))
        return r, p, sc


def expand(keys, rig):
    """Mirror shorthand: 'arms' -> Larm+Rarm, 'feet', 'fores', 'hands', 't' (all tentacles), 't3' curves by name."""
    out = []
    for t, d in keys:
        e = {}
        for k, v in d.items():
            if k in ('arms', 'fores', 'hands', 'feet'):
                n = {'arms': 'arm', 'fores': 'fore', 'hands': 'hand', 'feet': 'foot'}[k]; e['L' + n] = v; e['R' + n] = v
            elif k == 't' or k[1:] in ('tu', 'tm', 'tl'):
                for sd in ('LR' if k == 't' else k[0]):
                    for q in (('tu', 'tm', 'tl') if k == 't' else (k[1:],)):
                        e[sd + q] = np.array(CURVES[v]['left_' + q], float).ravel() if isinstance(v, str) else v
            else: e[k] = v
        out.append((t, e))
    return out


def sample(keys, rig, length):
    """Per-channel smooth interpolation, zero/rest where a channel is not keyed at the start."""
    keys = expand(keys, rig); tracks = {}
    for t, d in keys:
        for k, v in d.items():
            if k != 'ease': tracks.setdefault(k, []).append((t, np.atleast_1d(np.array(v, float)), d.get('ease', 'smooth')))
    for k, tr in tracks.items():
        if tr[0][0] > 0:
            z = np.array(REST['left_' + k[1:]], float).ravel() if k[1:] in ('tu', 'tm', 'tl') else np.ones(3) if k.endswith('@s') else np.zeros_like(tr[0][1])
            tr.insert(0, (0, z, 'smooth'))

    def at(t):
        out = {}
        for k, tr in tracks.items():
            v = tr[-1][1]
            if t <= tr[0][0]: v = tr[0][1]
            else:
                for (a, x, _), (b, y, e) in zip(tr, tr[1:]):
                    if t <= b:
                        u = (t - a) / (b - a); u = u * u * (3 - 2 * u) if e == 'smooth' else u ** 2.2 if e == 'hit' else 1 - (1 - u) ** 2.4 if e == 'out' else u
                        n = max(len(x), len(y)); v = np.pad(x, (0, n - len(x))) * (1 - u) + np.pad(y, (0, n - len(y))) * u; break
            out[k] = v if len(v) > 1 else float(v[0])
        return out
    return at


def simplify(ts, vs, tol):
    """Ramer-Douglas-Peucker on a vector track with linear interpolation."""
    keep = {0, len(ts) - 1}; st = [(0, len(ts) - 1)]
    while st:
        a, b = st.pop()
        if b - a < 2: continue
        u = ((ts[a + 1:b] - ts[a]) / (ts[b] - ts[a]))[:, None]
        e = np.abs(vs[a + 1:b] - (vs[a] * (1 - u) + vs[b] * u)).max(1); i = int(np.argmax(e))
        if e[i] > tol: i += a + 1; keep.add(i); st += [(a, i), (i, b)]
    return sorted(keep)


def bake(rig, fn, length, loop, sounds=()):
    n = max(1, int(round(length * FPS))); ts = np.arange(n + 1) * length / n
    fr = [rig.solve(fn(t)) for t in ts]; bones = {}
    for ci, (cn, k, tol) in enumerate((('rotation', 1, .4), ('position', rig.m.k, .12), ('scale', 1, .01))):
        for b in sorted({q for f in fr for q in f[ci]}):
            d = np.ones(3) if cn == 'scale' else np.zeros(3)
            v = np.array([f[ci].get(b, d) for f in fr]) * k
            if cn == 'rotation': v = np.degrees(np.unwrap(np.radians(v), axis=0)) if b != 'root' else v
            if np.abs(v - d).max() < .05: continue
            ids = simplify(ts, v, tol * (3 if '_t' in b[-6:] and b.split('_')[1][:2] in ('tu', 'tm', 'tl') else 1))
            f = lambda q: [round(float(x), 2) + 0. for x in q]
            if np.ptp(v, axis=0).max() < .02: tr = {'0.0': {'vector': f(v[0])}}
            else: tr = {str(round(float(ts[i]), 3)): {'vector': f(v[i])} for i in ids}
            bones.setdefault(b, {})[cn] = tr
    a = {'animation_length': length, 'bones': bones}
    if loop: a['loop'] = loop
    if sounds: a['sound_effects'] = {str(t): {'effect': e} for t, e in sounds}
    return a


# ----------------------------------------------------------------------------------------------- shared movement set
def common(name, rig):
    heavy = {'pmb09': 1.0, 'pmb10': .7, 'pmb11': .85, 'pmb12': .55, 'pmb12mk2': .55, 'pmb13': .55}[name]
    slim = name.startswith('pmb12'); H = rig.m.bones['hips'].piv[1]; q = H / 500
    T = lambda f, L, loop=None, snd=(): bake(rig, f, L, loop, snd)
    K = lambda keys, L, loop=None, snd=(): bake(rig, sample(keys, rig, L), L, loop, snd)
    sn, cs = (lambda t, L, p=0: math.sin(2 * math.pi * (t / L + p))), (lambda t, L, p=0: math.cos(2 * math.pi * (t / L + p)))

    def sway(d, t, L, amp=1.0, base='rest', back=0.0):
        """Living tentacles: every control point drifts on its own phase, further out along the chain."""
        if not rig.mk2: return d
        for si, sd in enumerate('LR'):
            for ti, tn in enumerate(('tu', 'tm', 'tl')):
                p = np.array(CURVES[base]['left_' + tn], float)
                for i in range(1, len(p)):
                    w = amp * i * 6; ph = ti * .27 + si * .13 - i * .14
                    p[i] += (w * sn(t, L, ph), w * .8 * sn(t, L, ph + .3), w * cs(t, L, ph + .1) + back * i * i * 5)
                d[sd + tn] = p.ravel()
        return d

    A = {}
    low = 16 + 16 * heavy
    def idle(t):
        L = 4; b = sn(t, L)
        d = {'y': -low * .35 - 3.5 * b, 'spine': (1.2 * b, 0, 0), 'body': (1.5 + 1.2 * b, 1.6 * sn(t, L, .2), 0), 'head': (-1.5 - 1.6 * b, 3 * sn(t, L, .1), 0),
             'Larm': (2 * sn(t, L, .1), 0, -2.5 - 1.5 * b), 'Rarm': (2 * sn(t, L, .16), 0, -2.5 - 1.5 * b), 'Lfore': (-4 - 2 * b, 0, 0), 'Rfore': (-4 - 2 * b, 0, 0)}
        for i, n in enumerate(('left_wing', 'right_wing')): d[n] = (0, 0, (1.6 + 1.6 * b) * (-1, 1)[i])
        return sway(d, t, L, 1.0)
    A['idle'] = T(idle, 4.0, True)

    def gait(L, S, lift, lean, arm, turn=0.0):
        """Walk cycle; stance foot slides from front to back, swing foot returns lifted. turn != 0: sidestep."""
        def f(t):
            d = {}
            for sd, ph in (('L', 0.), ('R', .5)):
                u = (t / L + ph) % 1; st = .58
                if u < st: k = u / st; z, y, pt = -1 + 2 * k, 0, 0 if k < .75 else (k - .75) * 4 * 16
                else:
                    k = (u - st) / (1 - st); z = 1 - 2 * (k * k * (3 - 2 * k)); y = math.sin(math.pi * k) * lift; pt = 16 * (1 - k * 2.2) if k < .75 else -10 * (1 - k) * 4 * .65
                if turn: d[sd + 'foot'] = (0, y * .8, 0, -z * S * .5 * turn * (1 if sd == 'L' else -1))
                else: d[sd + 'foot'] = (z * S, y, pt, 0)
            w = 2 * math.pi * t / L; s1, c2 = math.sin(w + .5), math.cos(2 * w - .6)
            d.update({'y': -low - 7 * q * c2, 'hip': (lean * .4, 5 * math.cos(w) * (not turn), 2.4 * s1), 'spine': (lean * .3, -4 * math.cos(w) * (not turn), -1.5 * s1),
                      'body': (lean * .3 + 1.5 * c2, -6 * math.cos(w) * (not turn), -1.5 * s1 - turn * 3), 'head': (-lean * .8 - 1.5 * c2, 4 * math.cos(w) * (not turn), 0),
                      'Larm': (arm * math.cos(w), 0, -4), 'Rarm': (-arm * math.cos(w), 0, -4), 'Lfore': (-10 - arm * .3 * (1 - math.cos(w)), 0, 0), 'Rfore': (-10 - arm * .3 * (1 + math.cos(w)), 0, 0),
                      'left_tail': (3 * c2, 0, 0), 'right_tail': (3 * c2, 0, 0), 'left_binder': (2.5 * c2, 0, 0) if name == 'pmb10' else (0, 0, 1.2 * c2), 'right_binder': (2.5 * c2, 0, 0) if name == 'pmb10' else (0, 0, -1.2 * c2)})
            return sway(d, t, L, 1.2, back=.5)
        return f
    L = 1.2 + .2 * heavy; L = round(L * 20) / 20; steps = ((round(L * .08, 2), 'walk_large'), (round(L * .58, 2), 'walk_large'))
    A['walk'] = T(gait(L, 82 * q, 46 * q, 6, 20 if not name == 'pmb09' else 9), L, True, steps)
    A['walk_left'] = T(gait(L, 82 * q, 40 * q, 2, 6, 1), L, True, steps); A['walk_right'] = T(gait(L, 82 * q, 40 * q, 2, 6, -1), L, True, steps)

    air = {'y': 10, 'Lfoot': (30, 42, 26), 'Rfoot': (70, 20, 34), 'body': (6, 0, 0), 'head': (-8, 0, 0), 'arms': (16, 0, -16), 'fores': (-18, 0, 0)}
    def fly(t):
        L = 2; b = sn(t, L)
        return sway({'y': 10 + 5 * b, 'Lfoot': (34 + 6 * b, 46 + 4 * b, 26), 'Rfoot': (74 - 6 * b, 24 + 4 * b, 34), 'hip': (10, 0, 0), 'body': (4 + b, 0, 0), 'head': (-12, 0, 0),
                     'Larm': (18 + 3 * b, 0, -18), 'Rarm': (18 - 3 * b, 0, -18), 'Lfore': (-20, 0, 0), 'Rfore': (-20, 0, 0)}, t, L, 1.0, back=1.6)
    A['fly'] = T(fly, 2.0, True)
    dash = {'y': -low * 1.7, 'z': -14, 'hip': (24, 0, 0), 'spine': (8, 0, 0), 'body': (6, 0, 0), 'head': (-34, 0, 0), 'Lfoot': (-46 * q, 0, 0, 8), 'Rfoot': (74 * q, 14, 26, 6), 'arms': (42, 0, -14), 'fores': (-22, 0, 0)}
    if name == 'pmb09': dash['arms'] = (22, 0, -10)
    if name == 'pmb11': dash.update(left_wing=(0, 26, 0), right_wing=(0, -26, 0), left_wing_tip=(0, 18, 0), right_wing_tip=(0, -18, 0))
    if name == 'pmb13': dash.update(jet(.3), **{'root': (0, 0, 0), 'root@p': (0, 0, 0), 'head': (-34, 0, 0), 'arms': (42, 0, -14), 'fores': (-22, 0, 0)}); dash.pop('feet')
    A['dash1'] = K([(0, {}), (.18, {'y': -low * 2.4, 'hip': (8, 0, 0)}), (.45, dash)], .45, None, ((.15, 'dash'),))
    def dash2(t):
        d = dict(expand([(0, dash)], rig)[0][1]); b = sn(t, .8); d['y'] += 4 * b; d['body'] = (6 + 1.2 * b, 0, 1.0 * cs(t, .8)); return sway(d, t, .8, .5, back=1.6)
    A['dash2'] = T(dash2, .8, True)
    A['stop'] = K([(0, dash), (.22, {'y': -low * 2.6, 'z': 26, 'hip': (-12, 0, 0), 'spine': (-4, 0, 0), 'body': (-6, 0, 0), 'head': (8, 0, 0), 'Lfoot': (-72 * q, 0, -6, 8), 'Rfoot': (26, 0, 0, 10), 'arms': (-14, 0, -24), 'fores': (-26, 0, 0)}),
                   (.75, {k: 0 if k in 'yz' else (0, 0, 0, 0) if 'foot' in k or k == 'feet' else (0, 0, 0) for k in dash})], .75, None, ((.12, 'onground'),))
    crouch = {'y': -low * 3.4, 'z': 12, 'hip': (16, 0, 0), 'spine': (8, 0, 0), 'body': (8, 0, 0), 'head': (-18, 0, 0), 'arms': (30, 0, -12), 'fores': (-26, 0, 0)}
    zero = lambda d: {k: 0 if k in 'yz' else (0,) * 4 if 'f' == k[0] and k == 'feet' or 'foot' in k else (0, 0, 0) for k in d if k != 'ease'}
    A['jump'] = K([(0, {}), (.4, crouch), (.55, {'ease': 'out', **air, 'z': 0, 'hip': (4, 0, 0), 'spine': (-4, 0, 0)}), (.8, {'arms': (18, 0, -18)})], .8, None, ((.4, 'jump'), (.45, 'dash')))
    A['onground'] = K([(0, {**air, 'hip': (4, 0, 0)}), (.12, {'ease': 'hit', **crouch, 'y': -low * 4, 'Lfoot': (-14, 0, 0, 10), 'Rfoot': (14, 0, 0, 10), 'arms': (-22, 0, -34)}), (.3, {'y': -low * 3.7}),
                       (.8, zero({**crouch, 'Lfoot': 0, 'Rfoot': 0}))], .8, None, ((.05, 'onground'), (.1, 'stomp')))
    A['hurt'] = K([(0, {}), (.12, {'ease': 'out', 'y': -low * 1.6, 'z': 22, 'hip': (-8, 8, 0), 'spine': (-8, 6, 3), 'body': (-14, 10, 4), 'head': (16, -8, -6), 'Larm': (-26, 0, -34), 'Rarm': (-8, 0, -40), 'fores': (-30, 0, 0), 'Rfoot': (46, 0, 0, 8)}),
                   (.32, {'body': (-9, 6, -3)}), (.8, zero(dict(y=0, z=0, hip=0, spine=0, body=0, head=0, Larm=0, Rarm=0, fores=0, Rfoot=0)))], .8, None, ((.05, 'impact2'),))
    kneel = {'y': -H * .40, 'z': 10, 'hip': (12, 0, 0), 'spine': (10, 0, 0), 'body': (14, 0, 4), 'head': (22, 0, 6), 'Lfoot': (-70 * q, 0, 0, 14), 'Rfoot': (104 * q, 14, 52, 8), 'Larm': (-22, 0, 4), 'Rarm': (-12, 0, -2), 'Lfore': (-20, 0, 0), 'Rfore': (-12, 0, 0)}
    if name == 'pmb09': kneel.update(Larm=(-54, 0, -26), Rarm=(-50, 0, -26), Lfore=(-14, 0, 0), Rfore=(-14, 0, 0))   # long gun arms
    if name == 'pmb13': kneel.update(Rarm=(-34, 0, -14), Rfore=(-28, 0, 0))              # keeps the rifle off the ground
    tl = {'t': 'limp'} if rig.mk2 else {}
    A['down'] = K([(0, {}), (.35, {'y': -low * 2.4, 'body': (-8, 0, 0), 'head': (-10, 0, 0)}), (.8, {'ease': 'hit', **kneel, **tl}), (.95, {'y': -H * .385}), (1.1, {'y': -H * .40})], 1.1, 'hold_on_last_frame', ((.35, 'mech'), (.75, 'stomp')))
    A['up'] = K([(0, {**kneel, **tl}), (.35, {'head': (-6, 0, 0), 'body': (10, 0, 0)}), (1.0, {**zero(kneel), **({'t': 'rest'} if rig.mk2 else {})})], 1.0, None, ((.1, 'mech'), (.8, 'gashon')))
    A['inactive'] = K([(0, {**kneel, 'body': (18, 0, 0), 'head': (30, 0, 0), **tl})], .5, True)
    A['boot'] = K([(0, {**kneel, 'body': (18, 0, 0), 'head': (30, 0, 0), **tl}), (.9, {'head': (30, 0, 0), 'body': (18, 0, 0)}), (1.3, {'head': (-4, 0, 0)}), (2.0, {'head': (-4, 18, 0)}), (2.6, {'head': (-4, -18, 0), **kneel_keep(kneel, 'head')}),
                   (3.7, {**zero(kneel), 'y': -low, 'body': (-6, 0, 0), 'arms': (-10, 0, -24), 'fores': (-30, 0, 0), **({'t': 'raise'} if rig.mk2 else {})}), (4.2, {'body': (-9, 0, 0), 'head': (-10, 0, 0)}),
                   (4.9, {'y': 0, 'body': (0, 0, 0), 'head': (0, 0, 0), 'arms': (0, 0, 0), 'fores': (0, 0, 0), **({'t': 'rest'} if rig.mk2 else {})})], 4.9, None, ((.9, 'mech'), (1.3, 'gashon'), (2.8, 'mech'), (3.6, 'walk_large')))
    A['death'] = K([(0, {}), (.25, {'ease': 'out', 'y': -low * 1.6, 'z': 20, 'body': (-16, 14, 4), 'head': (14, 0, 0), 'arms': (-20, 0, -44)}), (.7, {'body': (-6, -16, -5), 'arms': (4, 0, -26)}), (1.5, {**kneel, **tl}),
                    (2.0, {'body': (20, 0, 7), 'head': (34, 0, 8)}), (3.0, {'y': -H * .41, 'body': (30, 0, 9), 'head': (38, 0, 10), 'arms': (-74, 0, -20) if name == 'pmb09' else (-30, 0, 2), **({'Rarm': (-50, 0, -14)} if name == 'pmb13' else {})})], 3.0, 'hold_on_last_frame', ((.05, 'impact2'), (.7, 'mech'), (1.4, 'stomp')))
    return A, K, dict(low=low, H=H, q=q, zero=zero, dash=dash, crouch=crouch, sway=sway, T=T)


def jet(p):
    """PMB13 folded into an aircraft (p = 1): lying flat, chest plate up as the nose, wings swept back, engines astern."""
    d = {'root': (82, 0, 0), 'root@p': (0, 430, 480), 'beak': (-146, 0, 0), 'beak@p': (0, 12, -40), 'head': (-76, 0, 0), 'tail': (-14, 0, 0), 'arms': (12, 0, 8), 'fores': (-146, 0, 0), 'feet': (0, 0, 46)}
    for side, g in (('left', 1), ('right', -1)):
        for b, (x, y, z) in dict(wing=WING, nacelle=(-10, 0, 3), binder=(-38, 0, -24), fin=(-12, 0, -10), plate=(-20, 0, -14), knee_fin=(-18, 0, 0)).items(): d[f'{side}_{b}'] = (x, y * g, z * g)
    return {k: tuple(v * p for v in q) for k, q in d.items()}


def kneel_keep(kneel, *skip):
    return {k: v for k, v in kneel.items() if k not in skip}


# ----------------------------------------------------------------------------------------------- attacks per machine
def attacks(name, A, K, c, rig):
    low, q, zero, H = c['low'], c['q'], c['zero'], c['H']; stance = {'Lfoot': (-44 * q, 0, 0, 14), 'Rfoot': (42 * q, 0, 0, 14)}
    back = lambda *ds: {k: v for d in ds for k, v in zero(expand([(0, d)], rig)[0][1]).items() if k[1:] not in ('tu', 'tm', 'tl')}
    # generic melee: right then left straight, used by every machine with its own reach
    wind = {'y': -low * 1.8, 'z': 16, 'hip': (0, 14, 0), 'spine': (0, 10, 0), 'body': (4, 24, 0), 'head': (0, -34, 0), 'Rarm': (28, 0, -30), 'Rfore': (-86, 0, 0), 'Larm': (-38, 0, -8), 'Lfore': (-46, 0, 0), **stance}
    hit1 = {'ease': 'hit', 'y': -low * 2.3, 'z': -40, 'hip': (8, -16, 0), 'spine': (6, -12, 0), 'body': (8, -30, 0), 'head': (-8, 44, 0), 'Rarm': (-78, 0, 0), 'Rfore': (2, 0, 0), 'Larm': (26, 0, -26), 'Lfore': (-80, 0, 0)}
    hit2 = {'ease': 'hit', 'z': -62, 'hip': (8, 16, 0), 'spine': (6, 12, 0), 'body': (8, 32, 0), 'head': (-8, -46, 0), 'Larm': (-78, 0, 0), 'Lfore': (2, 0, 0), 'Rarm': (26, 0, -26), 'Rfore': (-80, 0, 0), 'Rfoot': (-84 * q, 0, 0, 12), 'Lfoot': (40 * q, 0, 10, 14)}
    A['punch'] = K([(0, {}), (.3, wind), (.42, hit1), (.55, {'body': (8, -32, 0)}), (.82, hit2), (.96, {'body': (8, 34, 0)}), (1.4, back(wind, hit1, hit2))], 1.4, None, ((.05, 'mech'), (.36, 'impact2'), (.76, 'impact2'), (.8, 'walk_large')))
    # charge: guard pose while accelerating, matches BossDashAttackDrillGoal (0.9 s of charging first)
    ram = {'y': -low * 2.6, 'z': -30, 'hip': (28, -14, 0), 'spine': (8, -8, 0), 'body': (6, -16, 0), 'head': (-34, 34, 0), 'Rarm': (-72, 0, 6), 'Rfore': (-30, 0, 0), 'Larm': (40, 0, -20), 'Lfore': (-30, 0, 0), 'Lfoot': (78 * q, 16, 28, 6), 'Rfoot': (-52 * q, 0, 0, 8)}
    if name.startswith('pmb12'): ram.update(Rarm=(-88, 0, -6), Rfore=(14, 0, 0), Larm=(66, 0, -30), Lfore=(-20, 0, 0))
    tn = lambda n: {'t': n} if rig.mk2 else {}
    A['dash_attack1'] = K([(0, {}), (.45, {**c['crouch'], **stance, **tn('coil')}), (.7, {'body': (12, 0, 0)}), (.9, {**ram, **tn('stab')})], .9, None, ((.1, 'charge'), (.8, 'dash')))
    def ram2(t):
        d = dict(expand([(0, {**ram, **tn('stab')})], rig)[0][1]); b = math.sin(2 * math.pi * t / .6); d['y'] += 4 * b; d['body'] = (6, -16, 2 * b); return d
    A['dash_attack2'] = c['T'](ram2, .6, True, ((.05, 'dash'),))

    if name == 'pmb09':
        cn = [f'{s}_cannon{i}' for i in (1, 2) for s in ('left', 'right')]
        brace = {'y': -low * 2.6, 'z': 10, 'hip': (8, 0, 0), 'body': (4, 0, 0), 'head': (-4, 0, 0), 'arms': (8, 0, -30), 'fores': (-6, 0, 0), 'Lfoot': (-62 * q, 0, 0, 26), 'Rfoot': (56 * q, 0, 0, 26)}
        def salvo(aim, times, L, extra, snd):
            keys = [(0, {}), (.5, {**brace, **extra, **{n: (aim, 0, 0) for n in cn}, 'body@p': (0, 0, 0)})]
            for i, t in enumerate(times):
                n = cn[i % 4] + '_barrel@p'
                keys += [(t - .02, {n: (0, 0, 0), 'body': extra.get('body', (4, 0, 0)), 'z': 10}), (t + .05, {'ease': 'out', n: (0, -46, 0), 'body': np.add(extra.get('body', (4, 0, 0)), (-5, 0, 0)), 'z': 22}), (t + .35, {n: (0, 0, 0)})]
            e = times[-1]; keys.append((e + .3, {'body': extra.get('body', (4, 0, 0)), 'z': 10, **{n: (aim, 0, 0) for n in cn}, **{k: v for k, v in brace.items() if k not in ('body', 'z')}}))
            keys.append((L, {**back(brace, extra), **{n: (0, 0, 0) for n in cn}}))
            return K(sorted(keys, key=lambda k: k[0]), L, None, snd)
        A['cannon'] = salvo(46, (.7, .9, 1.1, 1.3), 2.2, {}, ((.05, 'mech'), (.4, 'gashon'), (.7, 'canon'), (.9, 'canon'), (1.1, 'canon'), (1.3, 'canon'), (1.8, 'mech')))
        A['mortar'] = salvo(-14, (.8, 1.0, 1.2, 1.4), 2.4, {'y': -low * 4, 'hip': (-4, 0, 0), 'body': (-8, 0, 0), 'head': (2, 0, 0)}, ((.05, 'mech'), (.6, 'gashon'), (.8, 'canon'), (1.0, 'canon'), (1.2, 'canon'), (1.4, 'canon'), (2.0, 'mech')))
        aim = {'y': -low * 1.6, 'arms': (-50, 0, 6), 'fores': (-14, 0, 0), 'body': (3, 0, 0), **stance}
        g = [(0, {**aim})]
        for i in range(2):
            sd, t = 'LR'[i], .05 + .25 * i
            g += [(t, {sd + 'arm': (-50, 0, 6), 'body': (3, 0, 0)}), (t + .05, {'ease': 'out', sd + 'arm': (-60, 0, 6), 'body': (1, (-4, 4)[i], 0)}), (t + .2, {sd + 'arm': (-50, 0, 6)})]
        A['armgun'] = K(sorted(g, key=lambda k: k[0]) + [(.5, {**aim})], .5, None, ((.05, 'gatling'), (.3, 'gatling')))
        up = {'y': -low, 'z': 14, 'hip': (-4, 0, 0), 'body': (-14, 10, 0), 'head': (8, -8, 0), 'Rarm': (-150, 0, -12), 'Rfore': (-16, 0, 0), 'Larm': (18, 0, -22), 'Lfore': (-20, 0, 0), **stance}
        dn = {'ease': 'hit', 'y': -low * 3.4, 'z': -30, 'hip': (18, -6, 0), 'spine': (10, 0, 0), 'body': (20, -12, 0), 'head': (-24, 10, 0), 'Rarm': (-52, 0, 0), 'Rfore': (4, 0, 0), 'Rfoot': (-66 * q, 0, 0, 16), 'Lfoot': (50 * q, 0, 8, 16)}
        A['slam'] = K([(0, {}), (.45, up), (.6, {'Rarm': (-156, 0, -12)}), (.75, dn), (1.0, {'y': -low * 3.2}), (1.6, back(up, dn))], 1.6, None, ((.1, 'mech'), (.72, 'impact1'), (.75, 'stomp')))

    if name == 'pmb10':
        rd = {'y': -low * 2.2, 'hip': (4, 10, 0), 'spine': (2, 4, 0), 'body': (2, 6, 0), 'head': (-4, -18, 0), 'Rarm': (-66, 0, 16), 'Rfore': (-54, 0, -20), 'Larm': (12, 0, -26), 'Lfore': (-40, 0, 0), 'rifle_mount@p': (0, 92, -30), 'rifle': (-92, -20, -8), **stance}
        sh = [(0, {}), (.45, rd)]
        for t in (.6, .75, .9, 1.05, 1.2): sh += [(t - .01, {'rifle@p': (0, 0, 0), 'body': (2, 6, 0)}), (t + .04, {'ease': 'out', 'rifle@p': (0, 0, 24), 'body': (-1, 9, 0)}), (t + .13, {'rifle@p': (0, 0, 0), 'body': (2, 6, 0)})]
        A['rifle'] = K(sh + [(1.4, rd), (1.9, back(rd))], 1.9, None, ((.05, 'mech'), (.38, 'gashon'), (.6, 'gatling'), (.75, 'gatling'), (.9, 'gatling'), (1.05, 'gatling'), (1.2, 'gatling'), (1.6, 'mech')))
        A['charge_shot'] = K([(0, {}), (.45, rd), (1.2, {**rd, 'y': -low * 2.9, 'body': (4, 7, 0)}), (1.26, {'ease': 'out', 'rifle@p': (0, 0, 60), 'body': (-10, 14, 0), 'z': 26}), (1.7, {'rifle@p': (0, 0, 0), 'body': (0, 6, 0), 'z': 0}), (1.8, {k: v for k, v in rd.items() if k != 'body'}), (2.3, back(rd))], 2.3, None, ((.05, 'mech'), (.4, 'charge'), (1.22, 'laser1'), (2.0, 'mech')))
        br = {'y': -low * 2.4, 'z': 6, 'hip': (6, 0, 0), 'body': (8, 0, 0), 'head': (-12, 0, 0), 'arms': (6, 0, -34), 'fores': (-34, 0, 0), 'missile_rack': (0, 0, 10), **stance}
        mk = [(0, {}), (.4, br), (.3, {f'missile_hatch{i}': (0, 0, 0) for i in (1, 2, 3)}), (.55, {f'missile_hatch{i}': (-112, 0, 0) for i in (1, 2, 3)})]
        for i, t in enumerate((.6, .8, 1.0)): mk += [(t - .01, {f'missile_box{i + 1}': (0, 0, 0)}), (t + .05, {'ease': 'out', f'missile_box{i + 1}': (-9, 0, 0)}), (t + .3, {f'missile_box{i + 1}': (0, 0, 0)})]
        A['missile'] = K(sorted(mk + [(1.35, {**br, **{f'missile_hatch{i}': (-112, 0, 0) for i in (1, 2, 3)}}), (1.9, {**back(br), **{f'missile_hatch{i}': (0, 0, 0) for i in (1, 2, 3)}})], key=lambda k: k[0]), 1.9, None, ((.05, 'mech'), (.45, 'gashon'), (.6, 'missile'), (.8, 'missile'), (1.0, 'missile'), (1.6, 'mech')))
    if name in ('pmb10', 'pmb12', 'pmb12mk2', 'pmb13'):
        k0 = {'y': -low * 1.4, 'hip': (0, 26, 0), 'body': (6, 10, 0), 'head': (0, -30, 0), 'Rfoot': (80 * q, 60, 40, 0), 'arms': (-20, 0, -44), 'fores': (-50, 0, 0)}
        k1 = {'ease': 'hit', 'y': -low * .6, 'z': -30, 'hip': (-16, -34, 0), 'spine': (4, -6, 0), 'body': (-4, -10, 0), 'head': (12, 42, 0), 'Rfoot': (-250 * q, 230 * q, -46, -30), 'Larm': (-40, 0, -30), 'Rarm': (40, 0, -46), 'Lfoot': (0, 0, 0, 0)}
        A['kick'] = K([(0, {}), (.32, k0), (.48, k1), (.62, {'Rfoot': (-240 * q, 220 * q, -44, -30)}), (.95, {'Rfoot': (-60 * q, 0, 0, 8), 'y': -low * 2.4, 'hip': (6, -10, 0)}), (1.4, back(k0, k1))], 1.4, None, ((.05, 'mech'), (.45, 'impact2'), (.92, 'walk_large')))

    if name == 'pmb11':
        W = lambda a, b2, p=0: {'left_wing': (0, a, -p), 'right_wing': (0, -a, p), 'left_wing_tip': (0, b2, -p), 'right_wing_tip': (0, -b2, p)}
        sp = {'y': -low * 2.2, 'z': 6, 'body': (6, 0, 0), 'head': (-10, 0, 0), 'arms': (10, 0, -38), 'fores': (-40, 0, 0), 'left_plank': (0, 0, -22), 'right_plank': (0, 0, 22), **stance}
        ks = [(0, {}), (.5, {**sp, **W(-10, -8, 14)})]
        for i in range(6):
            t = .6 + i * .15; ks += [(t, {'body': (6, 0, 0), 'z': 6}), (t + .05, {'ease': 'out', 'body': (3, (3, -3)[i % 2], 0), 'z': 14})]
        A['swarm'] = K(ks + [(1.6, {**sp, **W(-10, -8, 14)}), (2.1, {**back(sp), **W(0, 0)})], 2.1, None, ((.05, 'mech'), (.45, 'gashon'), (.6, 'missile'), (.9, 'missile'), (1.2, 'missile'), (1.35, 'missile'), (1.8, 'mech')))
        cp = {'y': -low * 2.8, 'z': 4, 'hip': (4, -6, 0), 'body': (2, -4, 0), 'head': (-2, 8, 0), 'Larm': (-20, 0, -10), 'Lfore': (-50, 0, 0), 'Rarm': (12, 0, -28), 'Rfore': (-30, 0, 0), 'back_mast@p': (0, 236, 0), 'back_cannon@p': (0, 236, -30), 'back_arm': (0, 0, 0), 'Lfoot': (-60 * q, 0, 0, 20), 'Rfoot': (56 * q, 0, 0, 20)}
        ck = [(0, {}), (.35, {'back_mast@p': (0, 236, 0), 'back_cannon@p': (0, 236, -10), 'back_cannon': (0, 0, 0)}), (.65, {**cp, 'back_cannon': (-88, 0, 0)})]
        for t in (.8, 1.15, 1.5): ck += [(t - .01, {'back_cannon_barrel@p': (0, 0, 0), 'body': (2, -4, 0), 'z': 4}), (t + .05, {'ease': 'out', 'back_cannon_barrel@p': (0, 62, 0), 'body': (-7, -8, 0), 'z': 22}), (t + .28, {'back_cannon_barrel@p': (0, 0, 0), 'body': (2, -4, 0), 'z': 4})]
        A['cannon'] = K(ck + [(1.9, {**cp, 'back_cannon': (-88, 0, 0)}), (2.2, {'back_cannon': (0, 0, 0), 'back_mast@p': (0, 236, 0), 'back_cannon@p': (0, 236, -10)}), (2.5, {**back(cp)})], 2.5, None, ((.05, 'mech'), (.6, 'gashon'), (.8, 'canon'), (1.15, 'canon'), (1.5, 'canon'), (2.0, 'mech')))
        ct = {'y': -low * 3.2, 'hip': (14, 0, 0), 'spine': (8, 0, 0), 'body': (16, 0, 0), 'head': (-30, 0, 0), 'arms': (14, 0, -30), 'fores': (-40, 0, 0), 'container': (-14, 0, 0), 'container@p': (0, 40, 0), 'left_binder': (0, 0, -12), 'right_binder': (0, 0, 12), **stance}
        vk = [(0, {}), (.5, ct)]
        for t in (.6, .8, 1.0, 1.2): vk += [(t, {'container@p': (0, 40, 0)}), (t + .05, {'ease': 'out', 'container@p': (0, 22, 0)}), (t + .16, {'container@p': (0, 40, 0)})]
        A['vertical'] = K(vk + [(1.5, ct), (2.0, back(ct))], 2.0, None, ((.05, 'mech'), (.45, 'gashon'), (.6, 'missile'), (.8, 'missile'), (1.0, 'missile'), (1.2, 'missile'), (1.7, 'mech')))
        mp = {'y': -low * 3.6, 'z': 10, 'hip': (10, 0, 0), 'body': (8, 0, 0), 'head': (-16, 0, 0), 'arms': (-16, 0, -26), 'fores': (-50, 0, 0), 'left_pod': (-34, 0, -20), 'right_pod': (-34, 0, 20), 'Lfoot': (-30 * q, 0, 0, 40), 'Rfoot': (30 * q, 0, 0, 40)}
        A['mines'] = K([(0, {}), (.55, mp), (.75, {'y': -low * 3.6}), (.82, {'ease': 'out', 'y': -low * 2.8, 'body': (2, 0, 0)}), (1.1, mp), (1.7, back(mp))], 1.7, None, ((.05, 'mech'), (.5, 'gashon'), (.75, 'grenade'), (1.3, 'mech')))

    if name == 'pmb13':
        rd = {'y': -low * 1.8, 'hip': (3, 8, 0), 'spine': (2, 4, 0), 'body': (2, 8, 0), 'head': (-4, -20, 0), 'Rarm': (-68, 0, 24), 'Rfore': (4, 0, 8), 'Rhand': (0, 0, -8), 'Larm': (-34, 0, 26), 'Lfore': (-62, 0, 22), **stance}
        sh = [(0, {}), (.45, rd)]
        for t in (.6, .8, 1.0, 1.2): sh += [(t - .01, {'Rarm': rd['Rarm'], 'body': (2, 8, 0), 'z': 0}), (t + .04, {'ease': 'out', 'Rarm': (-74, 0, 24), 'body': (-1, 11, 0), 'z': 8}), (t + .16, {'Rarm': rd['Rarm'], 'body': (2, 8, 0), 'z': 0})]
        A['rifle'] = K(sh + [(1.45, rd), (1.9, back(rd))], 1.9, None, ((.05, 'mech'), (.38, 'gashon'), (.6, 'canon'), (.8, 'canon'), (1.0, 'canon'), (1.2, 'canon'), (1.6, 'mech')))
        sp = {**jet(.3), **rd, 'root': (0, 0, 0), 'root@p': (0, 0, 0)}
        for k in ('arms', 'fores', 'feet'): sp.pop(k)
        A['charge_shot'] = K([(0, {}), (.5, sp), (1.2, {**sp, 'y': -low * 2.6, 'body': (5, 9, 0)}), (1.26, {'ease': 'out', 'Rarm': (-88, 0, 24), 'body': (-10, 16, 0), 'z': 34}), (1.7, {'Rarm': rd['Rarm'], 'body': (0, 8, 0), 'z': 0}), (1.8, sp), (2.3, back(sp))], 2.3, None,
                             ((.05, 'mech'), (.4, 'gashon'), (.5, 'charge'), (1.22, 'laser2'), (1.9, 'mech')))
        ms = {'y': -low * 2.2, 'hip': (8, 0, 0), 'body': (10, 0, 0), 'head': (-16, 0, 0), 'arms': (14, 0, -34), 'fores': (-30, 0, 0), 'left_binder': (24, 0, -52), 'right_binder': (24, 0, 52), 'left_fin': (0, 0, -24), 'right_fin': (0, 0, 24), **stance}
        mk = [(0, {}), (.5, ms)]
        for i in range(5): mk += [(.6 + i * .15, {'z': 0, 'body': (10, 0, 0)}), (.65 + i * .15, {'ease': 'out', 'z': 12, 'body': (7, (3, -3)[i % 2], 0)})]
        A['missile'] = K(mk + [(1.45, {**ms, 'z': 0}), (1.95, back(ms))], 1.95, None, ((.05, 'mech'), (.45, 'gashon'), (.6, 'missile'), (.9, 'missile'), (1.2, 'missile'), (1.6, 'mech')))
        # take-off, transformation, two passes, back on its feet
        j = jet(1); up = {'y': 10, 'hip': (6, 0, 0), 'head': (-10, 0, 0), 'arms': (30, 0, -24), 'fores': (-20, 0, 0), 'Lfoot': (30, 46, 26), 'Rfoot': (64, 24, 34)}
        keys = [(0, {}), (.42, c['crouch']), (.6, {'ease': 'out', **up, 'spine': (0, 0, 0), 'body': (0, 0, 0), 'z': 0}), (.75, {**up, **{k: v for k, v in jet(.0).items() if k not in ('arms', 'fores', 'feet', 'head')}}),
                (1.25, {**j, 'y': 0, 'hip': (0, 0, 0)})]
        for i in range(13): keys.append((1.5 + i * .3, {'body': (0, 0, (3, -3)[i % 2])}))
        keys += [(5.25, {**j, 'body': (0, 0, 0)}), (5.7, {**jet(0), 'arms': (20, 0, -34), 'fores': (-30, 0, 0), 'hip': (-8, 0, 0), 'Lfoot': (20, 40, 20), 'Rfoot': (50, 20, 26), 'head': (4, 0, 0)}),
                 (6.0, {'ease': 'hit', **c['crouch'], 'y': -low * 4, 'Lfoot': (-20, 0, 0, 14), 'Rfoot': (20, 0, 0, 14), 'arms': (-20, 0, -40)}), (6.25, {'y': -low * 3.6}), (6.9, back(up, c['crouch'], jet(0)))]
        A['jet'] = K(keys, 6.9, None, ((.05, 'charge'), (.45, 'jump'), (.5, 'dash'), (.8, 'mech'), (1.15, 'gashon'), (1.2, 'dash'), (3.0, 'dash'), (5.3, 'mech'), (5.65, 'gashon'), (5.95, 'stomp')))

    if name.startswith('pmb12'):
        c0 = {'y': -low * 2, 'z': 18, 'hip': (0, 20, 0), 'spine': (0, 14, 0), 'body': (0, 30, 6), 'head': (4, -50, 0), 'Rarm': (-58, 0, -84), 'Rfore': (-36, 0, 0), 'Rhand': (-24, 0, 0), 'Larm': (-30, 0, -10), 'Lfore': (-50, 0, 0), **stance}
        c1 = {'ease': 'hit', 'y': -low * 3.2, 'z': -56, 'hip': (12, -26, 0), 'spine': (8, -18, 0), 'body': (12, -44, -6), 'head': (-10, 66, 0), 'Rarm': (-66, 0, 34), 'Rfore': (-4, 0, 0), 'Rhand': (16, 0, 0), 'Larm': (30, 0, -56), 'Lfore': (-24, 0, 0)}
        c2 = {'ease': 'hit', 'y': -low * 2.6, 'z': -80, 'hip': (10, 26, 0), 'spine': (6, 18, 0), 'body': (10, 46, 6), 'head': (-10, -68, 0), 'Larm': (-70, 0, 36), 'Lfore': (-4, 0, 0), 'Rarm': (34, 0, -58), 'Rfore': (-24, 0, 0), 'Rfoot': (-104 * q, 0, 0, 14), 'Lfoot': (52 * q, 0, 12, 14)}
        A['claw'] = K([(0, {}), (.32, c0), (.46, c1), (.6, {'body': (12, -47, -6), 'Larm': (-40, 0, -80)}), (.8, c2), (.98, {'body': (10, 49, 6)}), (1.4, back(c0, c1, c2))], 1.4, None, ((.05, 'mech'), (.38, 'saber'), (.72, 'saber'), (.78, 'walk_large')))
        b0 = {'y': -low * 2.6, 'z': 24, 'hip': (-4, 0, 0), 'spine': (-6, 0, 0), 'body': (-16, 0, 0), 'head': (4, 0, 0), 'arms': (44, 0, -52), 'fores': (-34, 0, 0), 'hands': (-20, 0, 0), **stance, **tn('coil')}
        b1 = {'ease': 'out', 'y': -low * 3.1, 'z': -8, 'hip': (8, 0, 0), 'spine': (4, 0, 0), 'body': (6, 0, 0), 'head': (-14, 0, 0), 'arms': (56, 0, -62), 'fores': (-14, 0, 0), **tn('raise')}
        bk = [(0, {}), (.6, b0), (1.0, {'body': (-19, 0, 0)}), (1.1, b1)] + [(1.2 + i * .1, {'body': (6, (.8, -.8)[i % 2], 0), 'z': -8 + i}) for i in range(12)]
        A['beam'] = K(bk + [(2.4, {k: v for k, v in b1.items() if k not in ('body', 'z')}), (3.0, {**back(b0, b1), **tn('rest')})], 3.0, None, ((.1, 'charge'), (1.05, 'laser2')))
        r0 = {'y': -low * 3.4, 'z': 0, 'hip': (18, 0, 0), 'spine': (12, 0, 0), 'body': (20, 0, 0), 'head': (16, 0, 0), 'arms': (-34, 0, 12), 'fores': (-96, 0, 0), **stance, **tn('coil')}
        r1 = {'ease': 'out', 'y': -low, 'z': 10, 'hip': (-6, 0, 0), 'spine': (-8, 0, 0), 'body': (-18, 0, 0), 'head': (-14, 0, 0), 'arms': (10, 0, -74), 'fores': (-30, 0, 0), 'hands': (-26, 0, 0), **tn('raise')}
        A['roar'] = K([(0, {}), (.6, r0), (.8, r1)] + [(.9 + i * .08, {'head': (-14, (3, -3)[i % 2], 0), 'body': (-18, (1, -1)[i % 2], 0)}) for i in range(10)] + [(1.75, {k: v for k, v in r1.items() if k not in ('head', 'body')}), (2.3, {**back(r0, r1), **tn('rest')})], 2.3, None, ((.1, 'charge'), (.72, 'stomp'), (.8, 'impact1')))

    if rig.mk2:
        z6 = {f'{s}_{t}0@s': (.02, .02, .02) for s in ('left', 'right') for t in ('tu', 'tm', 'tl')}; o6 = {k: (1, 1, 1) for k in z6}
        A['transform'] = K([(0, {**r0, 'y': -H * .3, **z6}), (1.2, {**z6, 'body': (24, 0, 0)})] + [(1.3 + i * .1, {'body': (24, (2.5, -2.5)[i % 2], 0)}) for i in range(7)] +
                           [(2.1, {**r0, 'y': -H * .3, **z6}), (2.45, {**{k: v for k, v in r1.items()}, **o6})] + [(2.6 + i * .1, {'head': (-14, (3, -3)[i % 2], 0)}) for i in range(8)] + [(3.4, {k: v for k, v in r1.items() if k != 'head'}), (4.0, {**back(r0, r1), 't': 'rest'})],
                           4.0, None, ((.1, 'charge'), (1.2, 'mech'), (2.3, 'impact1'), (2.4, 'stomp')))
        st = {'y': -low * 2.2, 'z': -10, 'hip': (8, 0, 0), 'body': (10, 0, 0), 'head': (-16, 0, 0), 'arms': (20, 0, -44), 'fores': (-40, 0, 0), **stance}
        tk = [(0, {}), (.35, {**st, 't': 'coil'})]
        for i, n in enumerate(('Ltu', 'Rtu', 'Rtm', 'Ltm', 'Ltl', 'Rtl')):
            t = .5 + i * .2; tk += [(t - .1, {n: 'coil'}), (t, {'ease': 'hit', n: 'stab', 'body': (12, (-5, 5)[n[0] == 'R'], 0)}), (t + .1, {n: 'stab'}), (t + .4, {n: 'coil'})]
        A['stab'] = K(sorted(tk + [(1.9, {**st, 't': 'coil'}), (2.4, {**back(st), 't': 'rest'})], key=lambda k: k[0]), 2.4, None, tuple((round(.45 + i * .2, 2), 'saber') for i in range(6)))
        A['tlaser'] = K([(0, {}), (.6, {**st, 't': 'raise'}), (1.0, {'t': 'raise'})] + [(1.05 + i * .2, {'ease': 'out', 'z': -10 + (i % 2) * 8, 'body': (6, (3, -3)[i % 2], 0)}) for i in range(6)] + [(2.2, {**st, 't': 'raise'}), (2.7, {**back(st), 't': 'rest'})], 2.7, None, ((.1, 'charge'),) + tuple((round(1.0 + i * .2, 2), 'laser1') for i in range(6)))
        s0 = {'y': -low * 2.4, 'hip': (4, 0, 0), 'body': (6, 26, 0), 'arms': (0, 0, -60), 'fores': (-20, 0, 0), 'feet': (0, 0, 0, 16)}
        A['spin'] = K([(0, {}), (.45, {**s0, 't': 'coil', 'root': (0, 30, 0)}), (.6, {'t': 'spin', 'ease': 'hit'}), (1.45, {'ease': 'lin', 'root': (0, -690, 0)}), (1.5, {**s0, 't': 'spin', 'body': (6, -20, 0)}), (1.75, {'ease': 'out', 'root': (0, -720, 0)}), (2.2, {**back(s0), 't': 'rest'})], 2.2, None, ((.1, 'mech'), (.55, 'saber'), (.85, 'saber'), (1.15, 'saber')))
        s1 = {'y': -low, 'z': 20, 'hip': (-6, 0, 0), 'body': (-16, 0, 0), 'head': (4, 0, 0), 'arms': (-140, 0, -20), 'fores': (-20, 0, 0), **stance, 't': 'raise'}
        s2 = {'ease': 'hit', 'y': -low * 4, 'z': -20, 'hip': (6, 0, 0), 'body': (8, 0, 0), 'head': (-10, 0, 0), 'arms': (-60, 0, -10), 'fores': (6, 0, 0), 't': 'slam'}
        A['tslam'] = K([(0, {}), (.5, s1), (.65, {'body': (-18, 0, 0)}), (.8, s2), (1.1, {'t': 'slam', 'y': -low * 3.8}), (1.8, {**back(s1, s2), 't': 'rest'})], 1.8, None, ((.1, 'mech'), (.78, 'impact1'), (.8, 'stomp')))
    return A


# ------------------------------------------------------------------ poses for mounted mech weapons, grab and PMB11's run
def mirror(d):
    """The same pose for the other side."""
    out = {}
    for k, v in d.items():
        if k[0] in SIDE and (k[1:] in ALIAS or k[1:] == 'foot'): out['LR'[k[0] == 'L'] + k[1:]] = v
        elif k in ('hip', 'spine', 'body', 'head'): out[k] = (v[0], -v[1], -v[2])
        else: out[k] = v
    return out


def armed(name, A, K, c, rig):
    low, q, zero = c['low'], c['q'], c['zero']; stance = {'Lfoot': (-44 * q, 0, 0, 14), 'Rfoot': (42 * q, 0, 0, 14)}
    back = lambda *ds: {k: v for d in ds for k, v in zero(expand([(0, d)], rig)[0][1]).items() if k[1:] not in ('tu', 'tm', 'tl')}
    tn = lambda n: {'t': n} if rig.mk2 else {}
    # ranged weapons: raised by 0.5 s, shots between 0.55 and 1.95 s (BossArmament.fire)
    def aim(pose, arms):
        keys = [(0, {}), (.45, pose)]
        for i in range(14): keys.append((.55 + i * .1, {**{a: np.add(pose[a], (-2.5 * (i % 2), 0, 0)) for a in arms}, 'z': 3 * (i % 2)}))
        return K(keys + [(2.0, {**pose, 'z': 0}), (2.4, {**back(pose), 'z': 0})], 2.4, None, ((.05, 'mech'), (.4, 'gashon'), (2.05, 'mech')))
    r = {'y': -low * 1.7, 'hip': (2, 4, 0), 'body': (2, 8, 0), 'head': (-3, -12, 0), 'Rarm': (-86, 0, 2), 'Rfore': (-3, 0, 0), 'Rhand': (0, 0, 0), 'Larm': (12, 0, -22), 'Lfore': (-36, 0, 0), **stance}
    A['aim_right'] = aim(r, ('Rarm',)); A['aim_left'] = aim(mirror(r), ('Larm',))
    A['volley'] = aim({'y': -low * 2.4, 'hip': (4, 0, 0), 'body': (3, 0, 0), 'head': (-6, 0, 0), 'Larm': (-86, 0, 2), 'Rarm': (-86, 0, 2), 'fores': (-3, 0, 0), 'Lfoot': (-60 * q, 0, 0, 22), 'Rfoot': (54 * q, 0, 0, 22)}, ('Larm', 'Rarm'))
    sh = {'y': -low * 2.4, 'hip': (6, 0, 0), 'body': (4, 5, 0), 'head': (-9, -6, 0), 'Rarm': (-20, 0, -26), 'Rfore': (-60, 0, 0), 'Larm': (10, 0, -30), 'Lfore': (-30, 0, 0), 'Lfoot': (-56 * q, 0, 0, 20), 'Rfoot': (52 * q, 0, 0, 20)}
    A['shoulder_right'] = aim(sh, ()); A['shoulder_left'] = aim(mirror(sh), ())
    # blow lands at 0.55 s
    w = {'y': -low * 1.6, 'z': 18, 'hip': (-4, 18, 0), 'spine': (-4, 12, 0), 'body': (-8, 28, 0), 'head': (4, -48, 0), 'Rarm': (-150, 0, -34), 'Rfore': (-34, 0, 0), 'Larm': (-34, 0, -14), 'Lfore': (-50, 0, 0), **stance}
    h = {'ease': 'hit', 'y': -low * 3, 'z': -54, 'hip': (14, -20, 0), 'spine': (10, -14, 0), 'body': (14, -34, 0), 'head': (-18, 54, 0), 'Rarm': (-58, 0, 26), 'Rfore': (-2, 0, 0), 'Larm': (30, 0, -40), 'Lfore': (-40, 0, 0), 'Rfoot': (-74 * q, 0, 0, 14), 'Lfoot': (50 * q, 0, 10, 14)}
    swing = lambda a, b: K([(0, {}), (.4, a), (.55, b), (.8, {'y': -low * 2.8}), (1.5, back(a, b))], 1.5, None, ((.05, 'mech'), (.46, 'saber'), (.56, 'impact2'), (.58, 'walk_large')))
    A['swing_right'] = swing(w, h); A['swing_left'] = swing(mirror(w), mirror(h))
    tk = {**h, 'Rarm': (20, 0, -50), 'Rfore': (-50, 0, 0), 'body': (26, -30, 0)}
    A['swing_shoulder'] = swing({**w, 'Rarm': (-10, 0, -40), 'Rfore': (-60, 0, 0)}, tk)

    if name in ('pmb10', 'pmb12', 'pmb12mk2'):
        o = {'y': -low * 2.2, 'z': 10, 'hip': (8, 0, 0), 'spine': (4, 0, 0), 'body': (6, 0, 0), 'head': (-14, 0, 0), 'arms': (-56, 0, -58), 'fores': (-22, 0, 0), 'Lfoot': (-60 * q, 0, 0, 12), 'Rfoot': (66 * q, 0, 10, 12), **tn('coil')}
        cl = {'ease': 'hit', 'y': -low * 2.8, 'z': -46, 'hip': (14, 0, 0), 'spine': (6, 0, 0), 'body': (10, 0, 0), 'head': (-28, 0, 0), 'arms': (-84, 0, 14), 'fores': (-10, 0, 6)}
        A['grab'] = K([(0, {}), (.35, o), (.55, cl), (.9, {'arms': (-82, 0, 16)}), (1.5, {**back(o, cl), **tn('rest')})], 1.5, None, ((.05, 'dash'), (.5, 'gashon')))
        up = {'y': -low * 1.2, 'z': 6, 'hip': (-4, 0, 0), 'spine': (-2, 0, 0), 'body': (-5, 0, 0), 'head': (2, 0, 0), 'arms': (-84, 0, 13), 'fores': (-14, 0, 8), **stance, **tn('coil')}
        keys = [(0, {**cl, 'ease': 'smooth', **stance, **tn('coil')}), (.35, up)]
        for t in (.65, 1.15, 1.65): keys += [(t - .12, {'arms': (-82, 0, 9), 'body': (-7, 0, 0)}), (t, {'ease': 'hit', 'arms': (-86, 0, 18), 'body': (1, 0, 0)}), (t + .12, {'arms': (-84, 0, 13), 'body': (-5, 0, 0)})]
        keys += [(2.0, {'y': -low * 2, 'z': 26, 'hip': (-8, 0, 0), 'body': (-16, 0, 0), 'head': (10, 0, 0), 'arms': (-104, 0, 12), 'fores': (-40, 0, 8)}),
                 (2.18, {'ease': 'hit', 'y': -low * 2.8, 'z': -44, 'hip': (14, 0, 0), 'body': (18, 0, 0), 'head': (-28, 0, 0), 'arms': (-74, 0, -14), 'fores': (0, 0, 0), **tn('stab')}), (2.4, {'arms': (-70, 0, -18)}),
                 (3.0, {**back(up, cl), **tn('rest')})]
        A['hold'] = K(keys, 3.0, None, ((.1, 'mech'), (.65, 'gashon'), (1.15, 'gashon'), (1.65, 'gashon'), (2.15, 'impact1')))

    if name == 'pmb11':
        W = lambda a, b, p=0: {'left_wing': (0, a, -p), 'right_wing': (0, -a, p), 'left_wing_tip': (0, b, -p), 'right_wing_tip': (0, -b, p)}
        fly = {'y': 8, 'z': 0, 'hip': (30, 0, 0), 'spine': (8, 0, 0), 'body': (8, 0, 0), 'head': (-44, 0, 0), 'Lfoot': (50, 60, 34), 'Rfoot': (84, 40, 40), 'arms': (30, 0, -34), 'fores': (-24, 0, 0), **W(-8, -6, 10)}
        keys = [(0, {}), (.42, {**c['crouch'], **W(14, 10)}), (.62, {'ease': 'out', **fly, 'hip': (0, 0, 0)}), (1.25, fly)]
        for i in range(12): keys.append((1.45 + i * .2, {'body': (8, 0, (2.5, -2.5)[i % 2]), 'y': (12, 4)[i % 2]}))
        land = {'ease': 'hit', **c['crouch'], 'y': -low * 3.8, 'Lfoot': (-20, 0, 0, 14), 'Rfoot': (20, 0, 0, 14), 'arms': (-20, 0, -40), **W(0, 0)}
        keys += [(3.95, {**fly, 'hip': (-6, 0, 0)}), (4.35, land), (4.7, {'y': -low * 3.5}), (5.4, {**back(land, fly), **W(0, 0)})]
        A['skybomb'] = K(keys, 5.4, None, ((.05, 'charge'), (.45, 'jump'), (.5, 'dash'), (1.2, 'dash'), *((1.4 + i * .4, 'grenade') for i in range(6)), (4.3, 'stomp')))
        bs = {'ease': 'out', 'y': -low * 1.2, 'z': 0, 'hip': (-18, 0, 0), 'spine': (-4, 0, 0), 'body': (-6, 0, 0), 'head': (18, 0, 0), 'arms': (-34, 0, -30), 'fores': (-30, 0, 0), 'Lfoot': (-40 * q, 26, -10, 8), 'Rfoot': (20, 14, 0, 8), **W(-14, -8, 8)}
        br = {'y': -low * 2.6, 'z': 0, 'hip': (8, 0, 0), 'spine': (0, 0, 0), 'body': (6, 0, 0), 'head': (-12, 0, 0), 'arms': (8, 0, -36), 'fores': (-36, 0, 0), **stance, **W(-10, -8, 14)}
        A['backstep'] = K([(0, {}), (.16, {'y': -low * 2, 'body': (8, 0, 0)}), (.3, bs), (.62, {'hip': (-18, 0, 0)}), (.8, br), (1.3, {**br, 'body': (3, 0, 0)}), (1.7, {**back(bs, br), **W(0, 0)})], 1.7, None, ((.12, 'dash'), (.3, 'grenade'), (.75, 'onground'), (.87, 'missile'), (1.07, 'missile'), (1.27, 'missile')))


def make(name, model):
    """model: unscaled Model. -> animation.json dict"""
    rig = Rig(model); A, K, c = common(name, rig); attacks(name, A, K, c, rig); armed(name, A, K, c, rig)
    return {'format_version': '1.8.0', 'animations': {'animation.pmb.' + k: v for k, v in A.items()}}
