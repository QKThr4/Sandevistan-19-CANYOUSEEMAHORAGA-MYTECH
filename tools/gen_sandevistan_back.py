"""Gera models/gear/sandevistan_back_<modelo>.bin a partir do mesh do item (sandevistan_item_*.bin): rotacao rigida (x,-z,y), escala 0.55; brilho = texels coloridos da textura. Ajuste G/base antigo conforme o ambiente."""
import struct, numpy as np
from scipy.spatial import cKDTree
G='/home/claude/w/src/main/resources/assets/sandevistan/models/gear/'
def rd(f):
    b=open(f,'rb').read(); o=0
    n=struct.unpack_from('>i',b,o)[0];o+=4
    out=[];texs=[]
    for _ in range(n):
        l=struct.unpack_from('>H',b,o)[0];o+=2; texs.append(b[o:o+l].decode()); o+=l
        g=b[o];o+=1
        nt=struct.unpack_from('>i',b,o)[0];o+=4
        for i in range(nt):
            tri=np.array(struct.unpack_from('>24f',b,o)).reshape(3,8);o+=96
            out.append((g,tri))
    return out,texs
S=0.55
for nm in ('sandevistan','falcon','dynalar','zetatech','qiant'):
    item,texs=rd(G+f'sandevistan_item_{nm}.bin'); back,_=rd('/tmp/base622i/src/main/resources/assets/sandevistan/models/gear/'+f'sandevistan_back_{nm}.bin')
    cb=np.array([x[1][:,:3].mean(0) for x in back]); gb=np.array([x[0] for x in back])
    def T(v): return np.array([v[0],-v[2],v[1]])*S
    ci=np.array([T(x[1][:,:3].mean(0)) for x in item])
    tree=cKDTree(cb); t=(cb.min(0)+cb.max(0))/2-(ci.min(0)+ci.max(0))/2
    for it in range(15):
        d,idx=tree.query(ci+t); t=(cb[idx]-ci).mean(0)
    d,idx=tree.query(ci+t)
    print(nm,'t',t.round(4),'err',d.mean().round(4),'glow tris',int(gb[idx].sum()))
    from PIL import Image
    ASSETS='/home/claude/w/src/main/resources/assets/'
    tp=texs[0]; tp=tp.split(':')[-1]
    TEX=Image.open(ASSETS+'sandevistan/'+tp).convert('RGBA')
    parts={0:[],1:[]}
    for k,(g,tri) in enumerate(item):
        uv=tri[:,3:5].mean(0); pxl=TEX.getpixel((min(TEX.width-1,max(0,int(uv[0]*TEX.width))),min(TEX.height-1,max(0,int(uv[1]*TEX.height)))))
        gl=1 if (pxl[3]>10 and max(pxl[:3])-min(pxl[:3])>=50) else 0  # brilha so o que e colorido (neon) na textura
        nt=tri.copy()
        for i in range(3):
            nt[i,:3]=T(tri[i,:3])+t
            n=tri[i,5:8]; nt[i,5:8]=[n[0],-n[2],n[1]]
        parts[gl].append(nt)
    out=struct.pack('>i',2)
    for gl in (0,1):
        tx=texs[0].encode()
        out+=struct.pack('>H',len(tx))+tx+bytes([gl])+struct.pack('>i',len(parts[gl]))
        for tri in parts[gl]: out+=struct.pack('>24f',*tri.reshape(-1))
    open(f'/tmp/fit/sandevistan_back_{nm}.bin','wb').write(out)
