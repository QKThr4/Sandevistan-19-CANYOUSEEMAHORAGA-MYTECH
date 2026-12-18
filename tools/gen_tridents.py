"""Tridentes de aco e ciber, desenhados na diagonal e simetricos (vanilla-like). Uso: python gen_tridents.py <pasta textures/item>"""
import sys
from PIL import Image
D=sys.argv[1] if len(sys.argv)>1 else '.'
def H(c): c=c.lstrip('#'); return (int(c[0:2],16),int(c[2:4],16),int(c[4:6],16),255)
def make(pal,accent=None):
    im=Image.new('RGBA',(16,16),(0,0,0,0))
    handle=[(1,14),(2,13),(3,12),(4,11),(5,10),(6,9),(7,8),(8,7)]
    for i,p in enumerate(handle): im.putpixel(p,H(pal['h1']))
    for (x,y) in handle[:7]: im.putpixel((x+1,y),H(pal['h2']))       # sombra do cabo
    cross=[(6,3),(7,4),(8,5),(9,6),(10,7),(11,8),(12,9)]
    prong_c=[(10,5),(11,4),(12,3),(13,2),(14,1)]
    prong_a=[(7,2),(8,1),(9,0)]
    prong_b=[(13,8),(14,7),(15,6)]
    for p in cross+prong_c+prong_a+prong_b: im.putpixel(p,H(pal['m']))
    for p in prong_c[1:]+prong_a[1:]+prong_b[:-1]+cross[:4]: im.putpixel(p,H(pal['l']))
    for p in [prong_c[-1],prong_a[-1],prong_b[-1]]: im.putpixel(p,H(pal['t']))
    im.putpixel((9,7),H(pal['m'])); im.putpixel((9,6),H(pal['l']))
    if accent:
        for p in [(3,12),(5,10)]: im.putpixel(p,H(accent))
        im.putpixel((9,6),H(accent)); im.putpixel((8,5),H(accent)); im.putpixel((10,7),H(accent))
    src=im.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x,y))[3]: continue
            for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
                nx,ny=x+dx,y+dy
                if 0<=nx<16 and 0<=ny<16 and src.getpixel((nx,ny))[3]: im.putpixel((x,y),H(pal['o'])); break
    return im
make({'h1':'#9aa7b6','h2':'#5d6a7a','m':'#8c99a8','l':'#d6dee6','t':'#ffffff','o':'#1a222c'}).save(D+'/tridente_aco.png')
make({'h1':'#4a5260','h2':'#2a2f38','m':'#3a4150','l':'#6b7585','t':'#9aa7b6','o':'#0b0f14'},'#33c8ff').save(D+'/tridente_ciber.png')
