"""Gera models/gear/sandevistan_item_<modelo>.bin a partir dos .bbmodel ORIGINAIS, com a rotacao exata de cada cubo
(o JSON de item do Minecraft so aceita +-45 graus, por isso o item e desenhado como malha)."""
import json, glob, math, struct, sys
SRC = sys.argv[1]
OUT = sys.argv[2]
NAMES = {'apogee': 'sandevistan', 'Dynalar': 'dynalar', 'falcon': 'falcon', 'zetatech': 'zetatech', 'warp_dancer': 'qiant'}
# vertices de cada face (x1/x2, y1/y2, z1/z2), mesma ordem do FaceBakery do Minecraft
FACES = {
    'down':  [('x1','y1','z2'),('x1','y1','z1'),('x2','y1','z1'),('x2','y1','z2')],
    'up':    [('x1','y2','z1'),('x1','y2','z2'),('x2','y2','z2'),('x2','y2','z1')],
    'north': [('x2','y2','z1'),('x2','y1','z1'),('x1','y1','z1'),('x1','y2','z1')],
    'south': [('x1','y2','z2'),('x1','y1','z2'),('x2','y1','z2'),('x2','y2','z2')],
    'west':  [('x1','y2','z1'),('x1','y1','z1'),('x1','y1','z2'),('x1','y2','z2')],
    'east':  [('x2','y2','z2'),('x2','y1','z2'),('x2','y1','z1'),('x2','y2','z1')],
}
NORMAL = {'down':(0,-1,0),'up':(0,1,0),'north':(0,0,-1),'south':(0,0,1),'west':(-1,0,0),'east':(1,0,0)}

def rot(p, o, r):
    # r = [rx, ry, rz] em graus; aplica X, depois Y, depois Z (mesma ordem do Blockbench)
    x, y, z = p[0]-o[0], p[1]-o[1], p[2]-o[2]
    a = math.radians(r[0]); c, s = math.cos(a), math.sin(a); y, z = y*c - z*s, y*s + z*c
    a = math.radians(r[1]); c, s = math.cos(a), math.sin(a); x, z = x*c + z*s, -x*s + z*c
    a = math.radians(r[2]); c, s = math.cos(a), math.sin(a); x, y = x*c - y*s, x*s + y*c
    return (x+o[0], y+o[1], z+o[2])

def rotn(n, r):
    return rot(n, (0,0,0), r)

for k, name in NAMES.items():
    f = sorted(glob.glob(SRC + '/*Sandevistan_%s.bbmodel' % k))[0]
    b = json.load(open(f))
    tris = []
    for e in b['elements']:
        if e.get('type', 'cube') != 'cube': continue
        inf = e.get('inflate', 0)
        fr = [e['from'][i] - inf for i in range(3)]
        to = [e['to'][i] + inf for i in range(3)]
        r = e.get('rotation') or [0, 0, 0]
        o = e.get('origin', [8, 8, 8])
        c = {'x1': fr[0], 'y1': fr[1], 'z1': fr[2], 'x2': to[0], 'y2': to[1], 'z2': to[2]}
        for fn, fd in e['faces'].items():
            if fd.get('texture') is None: continue
            u1, v1, u2, v2 = fd['uv']
            if abs(u2-u1) < 1e-6 or abs(v2-v1) < 1e-6: continue
            uvs = [(u1,v1),(u1,v2),(u2,v2),(u2,v1)]
            vs = [rot((c[a],c[bb],c[cc]), o, r) for a,bb,cc in FACES[fn]]
            n = rotn(NORMAL[fn], r)
            def V(i):
                p = vs[i]; u, v = uvs[i]
                return [p[0]/16, p[1]/16, p[2]/16, u/16, v/16, n[0], n[1], n[2]]
            tris.append(V(0)+V(1)+V(2))
            tris.append(V(0)+V(2)+V(3))
    tex = 'sandevistan:textures/item/sandevistan_3d_%s.png' % name
    d = struct.pack('>i', 1)
    t = tex.encode()
    d += struct.pack('>H', len(t)) + t + b'\x00' + struct.pack('>i', len(tris))
    for t3 in tris:
        d += struct.pack('>%df' % len(t3), *t3)
    open(OUT + '/sandevistan_item_%s.bin' % name, 'wb').write(d)
    print(name, len(tris), 'triangulos')
