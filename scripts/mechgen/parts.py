"""Turns the PMB09-PMB13 bosses into parts and weapons for the custom mech PMVC01, and writes the hand weapons of arms.py.

    python3 scripts/mechgen/parts.py [pmb09 pmb10 pmb11 pmb12 pmb13 pmb13rifle pmb12blade pmb11gatling pmb11cannon pmb10sniper]

The armour of every boss limb is moved onto the matching bone of the PMVC01 skeleton: its joint goes to the joint there
and it is scaled per axis, since a PMVC01 is much stockier than the bosses. Writes <set><piece>.geo.json,
<set><piece>.mesh and one texture folder per boss. pmb12 and pmb12mk2 share theirs.
"""
import json, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image
import arms, core, mechs
from core import Face, Model, Prim, about, rot
from generate import OUT, write_mesh

U = 2.0            # solids are kept at twice the output size, about the scale the painting code was made for
FAR = 2000.0       # weapons are lifted away from the mech so that they do not shade it
PRESETS = dict(gray=(150, 152, 155), darkgray=(74, 76, 81), white=(222, 223, 224), red=(168, 38, 34), green=(74, 98, 62),
               lightgreen=(128, 160, 84), blue=(46, 84, 150), orange=(212, 116, 36), rusty=(124, 80, 54))

# Bones of PMVC01 the parts hang on, by piece: (name, parent, pivot, rotation), left side only (mirrored).
TRUNK = [('root', None, (0, 0, 0)), ('roll', 'root', (0, 53, 0)), ('hips', 'roll', (0, 31.5, -3)), ('spine', 'hips', (0, 38.25, -5.25)),
         ('body', 'spine', (0, 43.5, -3)), ('body_rot', 'body', (0, 43.5, -3))]
PIECES = dict(
    head=TRUNK + [('head_parts', 'body_rot', (0, 68.5, -1.25))],
    body=TRUNK + [('body_parts', 'body_rot', (0, 43.5, -3))],
    arm=TRUNK + [('left_shoulder', 'body_rot', (18, 65.25, -3.75)), ('left_shoulder_parts', 'left_shoulder', (18, 65.25, -3.75)),
                 ('left_upper_arm', 'left_shoulder', (24.75, 65.25, -3.75), (0, 0, -90)), ('left_upper_arm_parts', 'left_upper_arm', (25.5, 57.75, -5.25)),
                 ('left_lower_arm', 'left_upper_arm', (24.75, 40.5, -3.75)), ('left_lower_arm_parts', 'left_lower_arm', (24.75, 40.5, -3.75)),
                 ('left_hand', 'left_lower_arm', (24.75, 16.5, -3.75))],
    legs=TRUNK[:4] + [('spine_parts', 'spine', (0, 31.5, -3)), ('left_upper_leg', 'hips', (15.75, 36.75, -3.75), (17.5, 0, 0)),
                      ('left_upper_leg_parts', 'left_upper_leg', (15.75, 36.75, -3.75)), ('left_lower_leg', 'left_upper_leg', (16.5, 20.25, -3.75), (-17.5, 0, 0)),
                      ('left_lower_leg_parts', 'left_lower_leg', (16.5, 20.25, -3.75)), ('left_foot', 'left_lower_leg', (16.5, 6, -3.75)),
                      ('left_foot_parts', 'left_foot', (16.5, 6, -3.75))])
HD, BD, SH, UA, LA, HA, SP, UL, LL, FT = ('head_parts', 'body_parts', 'left_shoulder_parts', 'left_upper_arm_parts', 'left_lower_arm_parts',
                                          'left_hand', 'spine_parts', 'left_upper_leg_parts', 'left_lower_leg_parts', 'left_foot_parts')

# (target bone, boss bones, boss point, the same point on the mech, scale per axis). The first boss bone is the reference:
# the others keep their rest pose relative to it.
MAPS = dict(
    pmb09=[(HD, ['head'], (0, 578, -140), (0, 68.5, -4), (.2, .15, .16)),
           (BD, ['body', 'spine'], (0, 570, 0), (0, 43.5, -2), (.2, .15, .16)), (BD, ['left_container'], (100, 690, 88), (17, 61, 12), (.13, .14, .12)),
           (SH, ['left_shoulder'], (95, 680, -10), (18, 65.25, -3.75), (.19, .155, .18)), (UA, ['left_upper_arm'], (150, 640, -10), (24.75, 65.25, -3.75), (.22, .295, .22)),
           (LA, ['left_lower_arm'], (150, 556, -10), (24.75, 40.5, -3.75), (.2, .105, .17)),
           (SP, ['hips', 'left_skirt'], (0, 495, 0), (0, 35, -4), (.18, .11, .15)), (UL, ['left_upper_leg'], (78, 462, 0), (16.5, 36.75, -3.75), (.17, .1, .16)),
           (LL, ['left_lower_leg'], (78, 104, 0), (16.5, 5.5, -3.75), (.17, .105, .16)), (FT, ['left_foot'], (78, 0, 0), (16.5, 0, -4), (.15, .105, .13))],
    pmb10=[(HD, ['head'], (0, 676, -5), (0, 69, -2), (.2, .19, .2)), (BD, ['body', 'spine'], (0, 545, 0), (0, 43.5, -2), (.2, .19, .16)),
           (SH, ['left_shoulder'], (92, 660, 0), (18, 65.25, -3.75), (.145, .16, .17)), (UA, ['left_upper_arm'], (122, 618, 0), (24.75, 65.25, -3.75), (.22, .2525, .22)),
           (LA, ['left_lower_arm'], (122, 520, 0), (24.75, 40.5, -3.75), (.2, .222, .2)), (HA, ['left_hand'], (122, 412, 0), (24.75, 16.5, -3.75), (.2, .19, .2)),
           (SP, ['hips', 'left_skirt'], (0, 440, 0), (0, 34.5, -4), (.19, .115, .15)), (SP, ['left_binder'], (90, 478, 52), (18, 38, 5), (.18, .09, .15)),
           (UL, ['left_upper_leg'], (72, 412, 0), (16.5, 36.75, -3.75), (.17, .11, .17)), (LL, ['left_lower_leg'], (72, 94, 0), (16.5, 5.5, -3.75), (.17, .12, .17)),
           (LL, ['left_shield'], (72, 240, -60), (16.5, 22, -12), (.15, .1, .13)), (FT, ['left_foot'], (72, 0, 0), (16.5, 0, -4), (.15, .115, .125))],
    pmb11=[(HD, ['head'], (0, 598, -2), (0, 69, -2), (.24, .21, .22)), (BD, ['body', 'spine'], (0, 490, 0), (0, 43.5, -2), (.21, .22, .17)),
           (BD, ['container'], (-90, 590, 80), (-17, 64, 11), (.14, .13, .13)), (BD, ['back_arm', 'back_mast', 'back_cannon', 'back_cannon_barrel'], (60, 575, 80), (10, 62, 11), (.14, .13, .13)),
           (SH, ['left_shoulder'], (92, 590, 0), (18, 65.25, -3.75), (.22, .2, .2)), (UA, ['left_upper_arm'], (126, 574, 0), (24.75, 65.25, -3.75), (.22, .238, .22)),
           (LA, ['left_lower_arm'], (126, 470, 0), (24.75, 40.5, -3.75), (.21, .24, .21)), (HA, ['left_hand'], (126, 370, 0), (24.75, 16.5, -3.75), (.2, .2, .2)),
           (SP, ['hips', 'left_skirt'], (0, 405, 0), (0, 34.5, -4), (.2, .13, .17)), (UL, ['left_upper_leg'], (66, 384, 0), (16.5, 36.75, -3.75), (.18, .113, .18)),
           (LL, ['left_lower_leg'], (66, 74, 0), (16.5, 5.5, -3.75), (.18, .125, .18)), (LL, ['left_pod'], (112, 150, 0), (24, 15, -3), (.11, .11, .12)),
           (FT, ['left_foot'], (66, 0, 0), (16.5, 0, -4), (.18, .13, .15))],
    pmb12=[(HD, ['head'], (0, 782, -4), (0, 67.5, -2), (.2, .17, .18)), (BD, ['body', 'spine'], (0, 650, 0), (0, 43.5, -2), (.2, .175, .17)),
           (SH, ['left_shoulder'], (92, 756, 0), (18, 65.25, -3.75), (.14, .15, .17)), (UA, ['left_upper_arm'], (138, 736, 0), (24.75, 65.25, -3.75), (.19, .2, .2)),
           (LA, ['left_lower_arm'], (138, 612, 0), (24.75, 40.5, -3.75), (.17, .185, .17)), (HA, ['left_hand', 'left_fingers'], (138, 482, 0), (24.75, 16.5, -3.75), (.17, .17, .17)),
           (SP, ['hips', 'left_skirt', 'left_side_skirt'], (0, 555, 0), (0, 35, -4), (.18, .1, .15)), (SP, ['left_tail'], (50, 600, 50), (9, 40, 4), (.17, .1, .15)),
           (UL, ['left_upper_leg'], (78, 506, 0), (16.5, 36.75, -3.75), (.17, .1, .16)), (LL, ['left_lower_leg'], (78, 104, 0), (16.5, 5.5, -3.75), (.16, .095, .15)),
           (FT, ['left_foot'], (78, 0, 0), (16.5, 0, -4), (.16, .1, .125))],
    pmb13=[(HD, ['head'], (0, 690, -5), (0, 68.5, -2), (.2, .17, .19)), (BD, ['body', 'spine'], (0, 565, 0), (0, 43.5, -2), (.2, .2, .16)),
           (SH, ['left_shoulder'], (92, 640, 0), (17.2, 65.25, -3.75), (.145, .17, .17)), (UA, ['left_upper_arm'], (124, 622, 0), (24.75, 65.25, -3.75), (.21, .281, .21)),
           (LA, ['left_lower_arm'], (124, 534, 0), (24.75, 40.5, -3.75), (.19, .273, .2)), (HA, ['left_hand'], (124, 446, 0), (24.75, 16.5, -3.75), (.19, .19, .2)),
           (SP, ['hips', 'left_skirt'], (0, 474, 0), (0, 34.5, -4), (.18, .12, .19)), (UL, ['left_upper_leg'], (66, 474, 0), (16.5, 36.75, -3.75), (.17, .1, .17)),
           (LL, ['left_lower_leg'], (66, 76, 0), (16.5, 5.5, -3.75), (.17, .088, .17)), (FT, ['left_foot'], (66, 0, 0), (16.5, 0, -4), (.15, .115, .12))])
# Boss bones that stay bones of a part, so that PMB13 can fold into a jet: piece -> (bone, parent, boss point, point on the mech, scale)
JOINTS = dict(pmb13=dict(
    body=[('beak', BD, (0, 668, -52), (0, 64.1, -10.3), (.2, .2, .16)), ('left_pack', BD, (60, 640, 50), (13, 58.5, 6), (.16, .17, .15)),
          ('left_wing', 'left_pack', (120, 716, 120), (22.5, 71.5, 16.5), (.125, .13, .15)), ('left_nacelle', 'left_pack', (128, 650, 150), (24, 60, 21), (.15, .16, .15)),
          ('left_fin', 'left_pack', (112, 730, 170), (20.6, 73.4, 23), (.15, .15, .14))],
    arm=[('left_plate', SH, (92, 668, -20), (18, 70, -7), (.145, .17, .17))],
    legs=[('tail', SP, (0, 492, 36), (0, 36.7, 1.4), (.16, .11, .15)), ('left_binder', SP, (74, 494, 34), (12, 36.9, 1.1), (.15, .105, .13)),
          ('left_knee_fin', LL, (100, 266, -10), (22.3, 22.2, -5.5), (.16, .095, .16))]))
PAINT = dict(pmb09=('gray', 'LM'), pmb10=('green', 'C'), pmb11=('rusty', 'BN'), pmb12=('darkgray', 'A'), pmb13=('red', 'RN'))      # own colour, painted materials


def move(P, src, bones, ref, a, b, s, target, twist=(0, 0, 0)):
    """Copies the solids of some boss bones to one bone of P: x -> b + s * (x - a), twisted about b."""
    M = src.matrices(); inv = np.linalg.inv(M[ref]); s = np.asarray(s, float) * U; b = np.asarray(b, float) * U; T = rot(twist)
    for p in src.prims:
        if p.twin is not None or p.bone not in bones: continue
        rel = inv @ M[p.bone]; R, t = rel[:3, :3], rel[:3, 3]
        q = Prim(); q.bone, q.mat, q.twin, q.faces = target, p.mat, None, []
        pt = lambda v: (((v @ R.T + t) - a) * s) @ T.T + b
        for f in p.faces:
            n = (R @ f.n) / s @ T.T; n /= np.linalg.norm(n)
            v = (R @ f.axes[1]) * s @ T.T; v = v - n * (v @ n); v /= np.linalg.norm(v)
            q.faces.append(Face(pt(f.v), n, f.kind, (np.cross(v, n), v), f.decal, f.tone))
        n = (p.planes[:, :3] @ R.T); at = pt(p.planes[:, :3] * p.planes[:, 3:])       # a point on every plane
        n = n / s @ T.T; n /= np.linalg.norm(n, axis=1)[:, None]
        q.planes = np.c_[n, (n * at).sum(1)]
        twins = [o for o in src.prims if o.twin is p]                 # one-sided armour stays on its side
        P._add(q, 'L' if p.bone.startswith('left_') and not twins else None, bool(twins))      # a pair on a centre bone keeps both halves


def weapon(P, name, bones):
    """bones = [(name, parent, pivot, rotation)] around the mounting point; every left_ bone gets its right twin."""
    for n, par, piv, r in bones:
        P.bone(f'left_{name}_{n}', f'left_{name}_{par}' if par else None, np.array(piv, float) * U + (0, FAR, 0), r)


def weapons(name, P, src):
    """-> {weapon: bone prefix}. Shoulder guns point up at rest, hand guns down."""
    up = lambda v: (v[0], v[1] + FAR / U, v[2])
    if name == 'pmb13': return []
    if name == 'pmb09':
        w, s = 'pmb09cannon', (.17, .17, .17); a = (91, 772, 104); at = lambda *q: tuple((np.array(q) - a) * s)
        weapon(P, w, [('root', None, (0, 0, 0), (0, 0, 0))] + [q for i, x in ((1, 60), (2, 122)) for q in (
            (f'cannon{i}', 'root', at(x, 772, 104), (0, 0, 0)), (f'barrel{i}', f'cannon{i}', at(x, 832, 104), (0, 0, 0)))])
        for i in (1, 2):
            move(P, src, [f'left_cannon{i}'], f'left_cannon{i}', a, up((0, 0, 0)), s, f'left_{w}_cannon{i}')
            move(P, src, [f'left_cannon{i}_barrel'], f'left_cannon{i}_barrel', a, up((0, 0, 0)), s, f'left_{w}_barrel{i}')
        return [w]
    if name == 'pmb10':
        r, k = 'pmb10rifle', 'pmb10missile'
        weapon(P, r, [('root', None, (0, 0, 0), (0, 0, 0))])
        for b in ('rifle', 'rifle_barrel'): move(P, src, [b], b, (-182, 600, 100), up((0, 0, 0)), (.15, .15, .15), f'left_{r}_root')
        s = (.115, .125, .125); a = (216, 742, 0); weapon(P, k, [('root', None, (0, 3, 0), (-20, 0, 0))] + [
            (f'hatch{i}', 'root', ((x - 216) * s[0], 3 + 104 * s[1], -66 * s[2]), (-112, 0, 0)) for i, x in ((1, 136), (2, 216), (3, 296))])
        for i in (1, 2, 3):
            move(P, src, [f'missile_box{i}'], f'missile_box{i}', a, up((0, 3, 0)), s, f'left_{k}_root')
            move(P, src, [f'missile_hatch{i}'], f'missile_hatch{i}', a, up((0, 3, 0)), s, f'left_{k}_hatch{i}')
        move(P, src, ['missile_rack'], 'missile_rack', a, up((0, 3, 0)), s, f'left_{k}_root')
        return [r, k]
    if name == 'pmb11':
        w = 'pmb11wing'; s = (.12, .13, .13); a = (130, 680, 10)
        weapon(P, w, [('root', None, (0, 0, 0), (-20, 0, 0))])
        for b in ('left_binder', 'left_plank', 'left_wing', 'left_wing_tip'):
            # these hang on the body: keep their own rest rotation about their own joint
            piv = src.bones[b].piv; at = (piv - a) * s
            move(P, src, [b], b, piv, up(at), s, f'left_{w}_root', tuple(src.bones[b].rot))
        return [w]
    w = 'pmb12mk2tentacle'; seg, n = 5.4, 8; k = seg / mechs.SEG
    curl = (-30, -14, 10, 30, 34, 26, 16, 8)
    weapon(P, w, [('root', None, (0, 0, 0), (0, 0, 0))] + [(f'seg{i}', f'seg{i - 1}' if i else 'root', (0, i * seg, 0), (curl[i], 0, 0)) for i in range(n)]
           + [('claw', f'seg{n - 1}', (0, n * seg, 0), (4, 0, 0))])
    x, y, z = mechs.TENT[0][1]
    for i in range(n):
        move(P, src, [f'left_tu{i}'], f'left_tu{i}', (x, y + i * 40, z), up((0, i * seg, 0)), (.24, k, .24), f'left_{w}_seg{i}')
    move(P, src, ['left_tu_tip'], 'left_tu_tip', (x, y + 400, z), up((0, n * seg, 0)), (.2, .15, .2), f'left_{w}_claw')
    q = [np.array(up(v)) * U for v in ((-6, -2, -5), (6, -2, -5), (-6, -2, 5), (6, -2, 5), (-4.5, 5, -4), (4.5, 5, -4), (-4.5, 5, 4), (4.5, 5, 4))]
    P.solid(f'left_{w}_root', q, 'A')
    return [w]


def tone(mats, own, painted, colour):
    """Materials repainted in a preset colour; the second armour material keeps its brightness relative to the first."""
    if colour == own: return mats
    out = {k: dict(v) for k, v in mats.items()}; first = sum(mats[painted[0]]['col'])
    for k in painted:
        f = sum(mats[k]['col']) / first if k != 'M' else .72
        out[k]['col'] = tuple(c * f for c in PRESETS[colour])
        if 'dark' in mats[k]: out[k]['dark'] = tuple(c * .42 for c in PRESETS[colour])
    return out


def dump(path, d): path.write_text(json.dumps(d, separators=(',', ':')) + '\n')


def run(name):
    if name in arms.WEAPONS: return run_weapon(name)
    src = mechs.ALL['pmb13unarmed']() if name == 'pmb13' else mechs.ALL['pmb12mk2' if name == 'pmb12' else name]()
    P = Model(name + 'parts', 1, src.mats, src.seed)
    for piece in PIECES.values():
        for n, par, piv, *r in piece:
            if n not in P.bones: P.bone(n, par, np.array(piv, float) * U, *r)
    for target, bones, a, b, s in MAPS[name]: move(P, src, bones, bones[0], a, b, s, target)
    joints = {}
    for piece, rows in JOINTS.get(name, {}).items():
        for n, par, a, b, s in rows:
            P.bone(n, par, np.array(b) * U, tuple(src.bones[n].rot)); move(P, src, [n], n, a, b, s, n)
            joints.setdefault(piece, []).extend(dict.fromkeys((n, core.swap(n))))
    if name == 'pmb13':           # fairing over the backpack of the frame; the spine of the jet
        for mat, q in (('R', [(9, 76, 3), (9, 77, 22), (8, 72, 35), (8, 61, 34), (8, 50, 16), (8, 50, 3)]), ('K', [(3.5, 78, 6), (3.5, 79.5, 20), (3, 74, 37), (3, 60, 36.5), (3, 50, 19), (3, 50, 10)]),
                       ('W', [(6.6, 74, 24), (6.6, 74.5, 28), (6, 70.5, 36), (6, 67, 36), (6, 67, 30)])):
            P.solid('body_parts', [np.array((k * x, y, z)) * U for x, y, z in q for k in (-1, 1)], mat)
        # exhaust of the engines, shown by the game while it flies
        nozzle = np.array((24.3, 31.8, 21.3)); P.bone('left_flame', 'left_nacelle', nozzle * U); joints['body'] += ['left_flame', 'right_flame']
        P.solid('left_flame', [(nozzle + (r * np.cos(t), y, r * np.sin(t))) * U for y, r in ((0, 3), (-5, 3.7), (-13, 2.4), (-25, .3)) for t in np.arange(8) * np.pi / 4], 'E', panels=False, bevel=0)
    tent = []
    if name == 'pmb12':
        for n, piv in mechs.TENT:
            k = .125; b0 = np.array((piv[0] * .2, 43.5 + (piv[1] - 650) * .175, -2 + piv[2] * .17)); par = 'spine' if n == 'left_tl' else 'body_rot'
            for i in range(mechs.NSEG + 1):
                old = f'{n}{i}' if i < mechs.NSEG else n + '_tip'; at = b0 + (0, i * mechs.SEG * k, 0)
                P.bone(old, par, at * U, tuple(src.bones[old].rot)); par = old; tent += [old, core.swap(old)]
                move(P, src, [old], old, src.bones[old].piv, at, (k, k, k), old)
    arsenal = weapons(name, P, src)
    own, painted = PAINT[name]
    geo, mesh, lit, colours, glow, spec = core.build(P, 512, 1 / U, {c: tone(P.mats, own, painted, c) for c in PRESETS})

    bones = {b['name']: b for b in geo['minecraft:geometry'][0]['bones']}

    def write(file, names, lift=0.0, rename=lambda n: n):
        out = []
        for n in names:
            b = json.loads(json.dumps(bones[n])); b['name'] = rename(n)
            if 'parent' in b: b['parent'] = rename(b['parent'])
            b['pivot'][1] -= lift
            for c in b.get('cubes', ()): c['origin'][1] -= lift
            out.append(b)
        q = {rename(n): [v - lift if i % 5 == 1 else v for i, v in enumerate(mesh[n])] for n in names if n in mesh}
        g = json.loads(json.dumps(geo)); g['minecraft:geometry'][0]['bones'] = out; g['minecraft:geometry'][0]['description']['identifier'] = 'geometry.' + file
        dump(OUT / f'geckolib/models/{file}.geo.json', g); write_mesh(OUT / f'meshes/{file}.mesh', q, {rename(n): lit[n] for n in names})
        return sum(map(len, q.values())) // 20

    count = {}
    for piece, spec_ in PIECES.items():
        names = [n for b in spec_ for n in dict.fromkeys((b[0], core.swap(b[0])))]
        for set_ in ((name, 'pmb12mk2') if name == 'pmb12' else (name,)):
            count[set_ + piece] = write(set_ + piece, names + joints.get(piece, []) + (tent if set_ == 'pmb12mk2' and piece == 'body' else []))
    for w in arsenal:
        for side, suffix in (('right', ''), ('left', '_left')):
            pre = f'{side}_{w}_'
            count[w + suffix] = write(w + suffix, [n for n in P.bones if n.startswith(pre)], FAR / U, lambda n: n[len(pre):])
    print(count)
    paint(name, colours, own, glow, spec)


def run_weapon(name):
    """The right hand version goes to <name>, its mirror image to <name>_left."""
    m, unit, own, painted = arms.model(name)
    geo, mesh, lit, colours, glow, spec = core.build(m, 512, unit, {c: tone(m.mats, own, painted, c) for c in PRESETS})
    for file, left in ((name, False), (name + '_left', True)):
        g = json.loads(json.dumps(geo)); g['minecraft:geometry'][0]['description']['identifier'] = 'geometry.' + file; q = mesh
        if left:
            for b in g['minecraft:geometry'][0]['bones']:
                b['pivot'][0] = -b['pivot'][0]
                for c in b.get('cubes', ()): c['origin'][0] = -c['origin'][0] - c['size'][0]
            q = {}
            for n, v in mesh.items():
                v = np.array(v, float).reshape(-1, 4, 5)[:, ::-1].copy(); v[..., 0] *= -1; q[n] = v.reshape(-1).tolist()
        dump(OUT / f'geckolib/models/{file}.geo.json', g); write_mesh(OUT / f'meshes/{file}.mesh', q, lit)
    paint(name, colours, own, glow, spec)


def paint(name, colours, own, glow, spec):
    tex = OUT / f'textures/entity/parts/{name}'; tex.mkdir(parents=True, exist_ok=True)
    pal = lambda im, k: im.convert('RGB').quantize(k, dither=Image.Dither.NONE)
    for c, im in colours.items(): im.convert('RGB').save(tex / f'{c}.png', optimize=True); pal(spec, 32).save(tex / f'{c}_s.png', optimize=True)
    a = np.asarray(colours[own]).copy(); a[np.asarray(glow)[..., 3] == 0] = 0        # emissive pass: lights only
    Image.fromarray(a).save(tex / 'glow.png', optimize=True)


if __name__ == '__main__':
    with ProcessPoolExecutor(4) as pool: list(pool.map(run, sys.argv[1:] or [*MAPS, *arms.WEAPONS]))
