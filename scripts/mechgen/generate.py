"""Builds the PMB09-PMB12 assets: python3 scripts/mechgen/generate.py [name ...]   (needs numpy, scipy, pillow)

Writes geckolib model + animation, meshes/<name>.mesh (read by client/geo/PolyMeshModels) and the textures.
"""
import json, struct, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image
import anims, core, mechs

OUT = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/pomkotsmechs'


def write_mesh(path, mesh, lit):
    """Big-endian: bone count, then per bone name (UTF), glowing quads, quads, and per quad 4 x (x y z u v) + normal."""
    with open(path, 'wb') as f:
        f.write(struct.pack('>i', len(mesh)))
        for bone, q in mesh.items():
            v = np.array(q, 'f8').reshape(-1, 4, 5); v[..., :3] /= 16
            n = np.cross(v[:, 2, :3] - v[:, 0, :3], v[:, 3, :3] - v[:, 1, :3]); n /= np.maximum(np.linalg.norm(n, axis=1), 1e-12)[:, None]
            f.write(struct.pack('>H', len(bone)) + bone.encode() + struct.pack('>ii', lit[bone], len(v)))
            f.write(np.c_[v.reshape(len(v), 20), n].astype('>f4').tobytes())


def run(name):
    animation = anims.make(name, mechs.ALL[name]())
    geo, mesh, lit, colour, glow, spec = core.build(mechs.ALL[name]().finish())
    (OUT / 'meshes').mkdir(exist_ok=True); tex = OUT / 'textures/entity'
    dump = lambda p, d: p.write_text(json.dumps(d, separators=(',', ':')) + '\n')
    dump(OUT / f'geckolib/models/{name}.geo.json', geo); dump(OUT / f'geckolib/animations/{name}.animation.json', animation)
    write_mesh(OUT / f'meshes/{name}.mesh', mesh, lit)
    for suffix, im in (('', colour), ('_glowmask', glow), ('_s', spec)): im.save(tex / f'{name}{suffix}.png', optimize=True)
    a = np.asarray(colour, float).copy(); on = np.asarray(glow)[..., 3] > 0      # powered down: dull, lights out
    a[..., :3] = a[..., :3] * .55 + a[..., :3].mean(-1, keepdims=True) * .1; a[on, :3] *= .3
    Image.fromarray(a.astype('uint8')).save(tex / f'{name}inactive.png', optimize=True)


if __name__ == '__main__':
    with ProcessPoolExecutor(5) as pool: list(pool.map(run, sys.argv[1:] or [n for n in mechs.ALL if n != 'pmb13unarmed']))
