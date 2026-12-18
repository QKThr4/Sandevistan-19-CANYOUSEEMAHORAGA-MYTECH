from PIL import Image
import json
D='/home/claude/w/src/main/resources/assets/sandevistan/'
def new(): return Image.new('RGBA',(16,16),(0,0,0,0))
def H(c): c=c.lstrip('#'); return (int(c[0:2],16),int(c[2:4],16),int(c[4:6],16),255)
def rect(im,x1,y1,x2,y2,c):
    for y in range(y1,y2+1):
        for x in range(x1,x2+1): im.putpixel((x,y),H(c) if isinstance(c,str) else c)
def px(im,pts,c):
    for x,y in pts: im.putpixel((x,y),H(c))
def outline(im,c='#0b0f14'):
    src=im.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x,y))[3]: continue
            for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
                nx,ny=x+dx,y+dy
                if 0<=nx<16 and 0<=ny<16 and src.getpixel((nx,ny))[3]: im.putpixel((x,y),H(c)); break
    return im
ACC=[('#3fe8f2','#1ba9bd','#b6fbff'),('#b46bff','#7a3ad0','#e3c9ff'),('#ffcf4a','#d89a12','#fff0b0')]
def deck(t):
    a,ad,al=ACC[t]; im=new()
    rect(im,1,5,14,10,'#2b3440'); rect(im,1,5,14,5,'#47556a')            # tampa
    rect(im,2,6,13,9,'#10161d'); rect(im,3,7,12,8,a); rect(im,3,7,12,7,al); rect(im,3,8,12,8,ad)  # tela
    rect(im,1,11,14,13,'#39465a'); rect(im,1,11,14,11,'#5b6b83')
    for x in range(2,14,2): px(im,[(x,12)],'#10161d')                       # teclas
    px(im,[(13,12)],a)
    rect(im,12,2,12,4,'#47556a'); px(im,[(12,1)],a)                          # antena
    if t>=1: px(im,[(2,2),(3,2)],a)
    if t>=2: px(im,[(5,2),(6,2),(7,2)],a)
    return outline(im)
def induct(t):
    a,ad,al=ACC[t]; im=new()
    cx,cy=7.5,7.5
    for y in range(16):
        for x in range(16):
            d=((x-cx)**2+(y-cy)**2)**.5
            if d<=6.6:
                c='#b86a2a' if int(d)%2==0 else '#e09a4a'
                if d<=1.8: c='#2b3440'
                im.putpixel((x,y),H(c))
    for ang in range(0,360,45):
        import math
        x=int(round(cx+5.2*math.cos(math.radians(ang)))); y=int(round(cy+5.2*math.sin(math.radians(ang))))
        im.putpixel((x,y),H(ad))
    px(im,[(7,7),(8,7),(7,8),(8,8)],a); px(im,[(7,7)],al)
    # raio
    px(im,[(9,2),(8,3),(9,3),(8,4),(7,5)],al) if t>=1 else None
    px(im,[(2,12),(3,12),(3,13),(4,13)],a) if t>=2 else None
    return outline(im)
def ram(t=None):
    im=new()
    rect(im,0,4,15,11,'#1d6b3a'); rect(im,0,4,15,4,'#2f9a57')                     # pcb
    for x in (2,6,10): rect(im,x,5,x+2,8,'#12161c'); px(im,[(x,5)],'#3a4452')    # chips
    for x in range(1,15): px(im,[(x,11)],'#ffcf4a') if x%2 else px(im,[(x,11)],'#d89a12')
    px(im,[(14,6),(14,7)],'#3fe8f2'); px(im,[(0,7),(0,8)],'#0b0f14')
    # +
    rect(im,12,1,12,3,'#3fe8f2'); rect(im,11,2,13,2,'#3fe8f2')
    return outline(im)
def realoc():
    im=new()
    rect(im,0,6,15,13,'#7a1d27'); rect(im,0,6,15,6,'#b53a47')
    for x in (1,5): rect(im,x,7,x+2,10,'#12161c')
    for x in range(1,15): px(im,[(x,13)],'#ffcf4a') if x%2 else px(im,[(x,13)],'#d89a12')
    # setas de troca
    px(im,[(8,7),(9,7),(10,7),(11,7),(12,8),(11,9),(10,9)],'#ff7a85')
    px(im,[(12,7),(12,9),(11,8)],'#ffe0e3'); 
    rect(im,4,1,11,1,'#3fe8f2'); px(im,[(11,2),(10,3),(5,3),(4,2),(4,1)],'#3fe8f2'); px(im,[(5,0)],'#3fe8f2'); px(im,[(10,0)],'#3fe8f2')
    return outline(im)
def tendon(t):
    a,ad,al=ACC[t]; im=new()
    rect(im,7,0,8,1,'#e8e2d0'); px(im,[(7,0)],'#ffffff')
    rows=[(6,9),(5,10),(5,10),(4,11),(4,11),(4,11),(4,11),(5,10),(5,10),(6,9)]
    for y,(x1,x2) in enumerate(rows,start=2):
        rect(im,x1,y,x2,y,'#b3202c')
        for x in range(x1,x2+1):
            if (x+y)%3==0: im.putpixel((x,y),H('#e0505c'))
            elif x==x1: im.putpixel((x,y),H('#82131d'))
    rect(im,7,12,8,14,'#e8e2d0'); px(im,[(8,13),(8,14)],'#cfc8b4'); rect(im,6,15,9,15,'#cfc8b4')
    px(im,[(7,5),(8,5),(7,8),(8,8)],a); px(im,[(6,6),(9,6)],al)
    if t>=1: px(im,[(5,7),(10,7)],al)
    if t>=2: px(im,[(5,5),(10,5),(7,3),(8,3)],al)
    return outline(im)
def save(im,name):
    im.save(D+f'textures/item/{name}.png')
for t,suf in enumerate(('','_2','_3')):
    save(deck(t),'deck_quickhack'+suf); save(induct(t),'implante_inducao'+suf); save(tendon(t),'implante_tendoes_jenkins'+suf)
save(ram(),'implante_ram'); save(realoc(),'realocador_ram')
# folha
names=['deck_quickhack','deck_quickhack_2','deck_quickhack_3','implante_inducao','implante_inducao_2','implante_inducao_3','implante_ram','realocador_ram','implante_tendoes_jenkins','implante_tendoes_jenkins_2','implante_tendoes_jenkins_3']
W=Image.new('RGBA',(len(names)*17*6,16*6+4),(50,50,50,255))
for k,n in enumerate(names):
    i=Image.open(D+f'textures/item/{n}.png').resize((96,96),Image.NEAREST); W.paste(i,(k*17*6,2),i)
W.save('/tmp/fit/sheet2.png')
