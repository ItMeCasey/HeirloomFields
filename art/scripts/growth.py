# Growth stages, trellis climbers, rice, giant crops, mushroom beds and soil. Run from art/.
import glob, os, random, zipfile, io, colorsys, zlib
from pathlib import Path
from PIL import Image, ImageDraw, ImageEnhance
JAR=zipfile.ZipFile(Path.home()/".gradle/caches/fabric-loom/26.3/minecraft-client.jar")
def vanilla(n): return Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/block/{n}.png"))).convert("RGBA").resize((32,32),0)
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
GREEN=[c(h) for h in ("1f4a14","2f7018","4a9a26","7cbc34","a8d850")]
P="barley oat rye corn rice millet buckwheat quinoa sorghum soybean tomato onion garlic pepper chili cabbage lettuce spinach cucumber eggplant zucchini sweet_potato radish turnip celery leek asparagus peas beans strawberry blueberry raspberry grape pineapple cantaloupe basil mint rosemary thyme sage ginger turmeric vanilla black_pepper saffron tea hops flax cotton sunflower triticale glass_gem_corn pineberry ghost_pepper purple_carrot striped_tomato moon_melon sunroot".split()
def young(im):
    """The same plant before it ripens: everything that isn't leaf or stem turns green."""
    out=im.copy(); px=out.load()
    for y in range(32):
        for x in range(32):
            r,g,b,a=px[x,y]
            if not a: continue
            h,l,s=colorsys.rgb_to_hls(r/255,g/255,b/255)
            if l<.12 or (.18<h<.45 and s>.2): continue
            px[x,y]=tuple(int(v*255) for v in colorsys.hls_to_rgb(.27,max(.18,min(.55,l*.85)),.55))+(a,)
    return out
def shrink(im,k):
    box=im.getbbox(); body=im.crop(box); w,h=max(1,round(body.width*k)),max(1,round(body.height*k))
    out=Image.new("RGBA",(32,32)); out.alpha_composite(body.resize((w,h),0),(16-w//2,32-h)); return out
GRASS="barley oat rye corn rice millet sorghum triticale glass_gem_corn flax".split()
SPIKE="onion garlic leek asparagus saffron chives celery".split()
ROUND="cabbage lettuce spinach radish turnip cucumber zucchini cantaloupe moon_melon sunflower sunroot sweet_potato purple_carrot".split()
def sprout(n,seed):
    r=random.Random(seed); im=Image.new("RGBA",(32,32)); d=ImageDraw.Draw(im)
    for x in (7,16,24):
        x+=r.randrange(-2,3); top=31-r.randrange(5,10)
        if n in GRASS:
            for lean in (-3,0,3): d.line([(x,31),(x+lean,top+abs(lean))],fill=r.choice(GREEN[2:4]),width=1)
        elif n in SPIKE:
            d.line([(x,31),(x,top-2)],fill=GREEN[2],width=2); d.point((x+1,top-3),fill=GREEN[4])
        elif n in ROUND:
            d.line([(x,31),(x,top)],fill=GREEN[1]); d.ellipse([x-4,top-2,x,top+1],fill=GREEN[3],outline=GREEN[1]); d.ellipse([x,top-3,x+4,top],fill=GREEN[2],outline=GREEN[1])
        else:
            d.line([(x,31),(x,top)],fill=GREEN[1],width=2)
            d.polygon([(x,top+1),(x-4,top-2),(x-2,top+2)],fill=GREEN[3]); d.polygon([(x+1,top+1),(x+5,top-3),(x+3,top+2)],fill=GREEN[2])
    return im
os.makedirs("blocks/crops",exist_ok=True)
for n in P:
    m=Image.open(f"plants/{n}_mature.png").convert("RGBA")
    for i,im in enumerate((sprout(n,zlib.crc32(n.encode())),shrink(young(m),.55),shrink(young(m),.82),m)): im.save(f"blocks/crops/{n}_stage{i}.png")
# trellis and climbers
os.makedirs("blocks/trellis",exist_ok=True)
T=Image.new("RGBA",(32,32)); d=ImageDraw.Draw(T)
for k in range(-32,64,11):
    d.line([(k,0),(k+32,32)],fill=c("8a6436"),width=2); d.line([(k+32,0),(k,32)],fill=c("6b4a2a"),width=2)
d.rectangle([0,0,1,31],fill=c("5a3c20")); d.rectangle([30,0,31,31],fill=c("5a3c20")); T.save("blocks/trellis/trellis.png")
FRUIT={"grape":("5a2a8a","bunch"),"peas":("8cc83c","pod"),"beans":("5a9a28","pod"),"hops":("c4d86a","cone"),"cucumber":("2e7a22","long"),"vanilla":("5a3418","long"),"black_pepper":("2a1a18","string")}
def climber(name,stage):
    r=random.Random(zlib.crc32(name.encode())); im=T.copy(); d=ImageDraw.Draw(im); top=[22,14,4,0][stage]
    for x0 in (8,23):
        x=x0
        for y in range(31,top,-1):
            x=max(2,min(29,x+r.choice((-1,0,0,1)))); d.point([(x,y),(x+1,y)],fill=GREEN[1])
            if y%3==0:
                lx=x+r.choice((-5,2)); d.polygon([(lx,y),(lx+2,y-2),(lx+4,y),(lx+2,y+2)],fill=r.choice(GREEN[2:4])); d.point((lx+2,y),fill=GREEN[1])
    if stage>=2:
        col=c(FRUIT[name][0]) if stage==3 else GREEN[4]; dark=tuple(int(v*.6) for v in col[:3])+(255,)
        for x,y in ((5,8),(19,5),(11,18),(24,19),(16,26)):
            kind=FRUIT[name][1]
            if kind=="bunch":
                for i,j in ((0,0),(3,0),(6,0),(1,3),(4,3),(3,6)): d.ellipse([x+i-1,y+j,x+i+2,y+j+3],fill=col,outline=dark)
            elif kind=="pod": d.line([(x,y),(x+2,y+4),(x+2,y+8)],fill=dark,width=4); d.line([(x,y),(x+2,y+4),(x+2,y+7)],fill=col,width=2)
            elif kind=="cone": d.polygon([(x+2,y),(x+5,y+3),(x+2,y+8),(x-1,y+3)],fill=col,outline=dark)
            elif kind=="long":
                thin=name=="vanilla"; w=1 if thin else 3; bend=r.choice((-1,1))
                d.line([(x+1,y),(x+1+bend,y+4),(x+1,y+9)],fill=dark,width=w+2,joint="curve"); d.line([(x+1,y+1),(x+1+bend,y+4),(x+1,y+8)],fill=col,width=w,joint="curve")
                d.line([(x+1,y+2),(x+1,y+4)],fill=GREEN[4] if stage==3 and not thin else col)
            else:
                for j in range(0,9,2): d.rectangle([x+(j%4)//2,y+j,x+(j%4)//2+1,y+j+1],fill=col)
    return im
for n in FRUIT:
    for i in range(4): climber(n,i).save(f"blocks/trellis/{n}_stage{i}.png")
# paddy rice: the crop stages with water across the foot
os.makedirs("blocks/rice",exist_ok=True)
water=Image.new("RGBA",(32,32)); d=ImageDraw.Draw(water)
d.rectangle([0,25,31,31],fill=(52,104,208,150))
for x in range(1,30,8): d.line([(x,25),(x+4,25)],fill=(170,210,255,220))
for i in range(4):
    im=Image.open(f"blocks/crops/rice_stage{i}.png").convert("RGBA"); im.alpha_composite(water); im.save(f"blocks/rice/paddy_rice_stage{i}.png")
# giant crops: side and top
os.makedirs("blocks/giant",exist_ok=True)
G={"cabbage":("8cc860","3c7a30","leaf"),"lettuce":("b4e070","5a9a30","leaf"),"radish":("d8284a","7a0c24","root"),"turnip":("f0e8f0","8a3a8a","root"),
 "onion":("e8a840","8a4a10","rib"),"tomato":("e83a20","8a1408","rib"),"eggplant":("5a2a80","20083a","smooth"),"sweet_potato":("b85068","5a1c30","root")}
for n,(lt,dk,style) in G.items():
    r=random.Random(zlib.crc32(n.encode())); a,b=c(lt),c(dk)
    mix=lambda t: tuple(int(q+(p-q)*max(0,min(1,t))) for p,q in zip(a[:3],b[:3]))+(255,)
    for face in ("side","top"):
        im=Image.new("RGBA",(32,32))
        for y in range(32):
            for x in range(32):
                dist=((x-11)**2+(y-10)**2)**.5/30
                t=.95-dist+(r.random()<.1)*.15-(r.random()<.1)*.15
                if n=="turnip" and y<13 and face=="side": t=.1+(y/40)
                if x in(0,31) or y in(0,31): t-=.25
                im.putpixel((x,y),mix(t))
        d=ImageDraw.Draw(im)
        if style=="leaf":
            for x0,y0,x1,y1 in ((-8,4,20,40),(12,-6,40,30),(2,14,30,44),(-10,-10,18,18)):
                d.arc([x0,y0,x1,y1],180,360,fill=mix(1.0),width=2); d.arc([x0,y0+2,x1,y1+2],200,340,fill=mix(.3),width=1)
        if style=="rib":
            for x in (5,13,21,27):
                pts=[(16+(x-16)*.45,1),(x,16),(16+(x-16)*.45,30)] if face=="side" else [(16,16),(x,1)]
                d.line(pts,fill=mix(.3),width=2,joint="curve")
        if style=="root":
            for _ in range(10): x,y=r.randrange(2,27),r.randrange(3,29); d.line([(x,y),(x+r.randrange(3,7),y)],fill=mix(.25)); d.line([(x,y+1),(x+3,y+1)],fill=mix(.85))
        if style=="smooth": d.line([(7,6),(7,18)],fill=mix(1.0),width=2); d.point((8,4),fill=mix(1.0))
        if face=="top":
            for k in range(7):
                ang=k*6.283/7+.3; co,si=__import__("math").cos(ang),__import__("math").sin(ang)
                tip=(16+13*co,16+13*si); side=(16+7*co-4*si,16+7*si+4*co); other=(16+7*co+4*si,16+7*si-4*co)
                d.polygon([(16,16),side,tip,other],fill=GREEN[2+k%2],outline=GREEN[0]); d.line([(16,16),tip],fill=GREEN[4])
            d.ellipse([13,13,18,18],fill=GREEN[1])
        elif n in("eggplant","tomato"):
            for x in range(1,32,6): d.polygon([(x-2,0),(x+4,0),(x+1,6)],fill=GREEN[2],outline=GREEN[0])
        im.save(f"blocks/giant/{n}_{face}.png")
# mushroom bed and mushrooms
os.makedirs("blocks/mushroom",exist_ok=True); r=random.Random(8)
for face,cols in (("side",("5a3a22","6e4a2c","4a2e1a")),("top",("4a3020","5c3e28","3c2616"))):
    im=Image.new("RGBA",(32,32))
    for y in range(0,32,2):
        for x in range(0,32,2): ImageDraw.Draw(im).rectangle([x,y,x+1,y+1],fill=c(r.choice(cols)))
    d=ImageDraw.Draw(im)
    for _ in range(30): x,y=r.randrange(30),r.randrange(30); d.line([(x,y),(x+2,y+r.choice((-1,1)))],fill=c(r.choice(("c8a868","e8e0c8"))))
    if face=="side":
        for x in range(0,32,8): d.rectangle([x,0,x+1,31],fill=c("7a5a34"))
        d.rectangle([0,0,31,3],fill=c("9a7444")); d.rectangle([0,28,31,31],fill=c("8a6436"))
    else: d.rectangle([0,0,31,31],outline=c("9a7444"),width=3)
    im.save(f"blocks/mushroom/bed_{face}.png")
for n in ("golden_oyster","lions_mane","white_button"):   # shiitake is drawn by shiitake.py
    m=Image.open(f"items/processed/{n}.png").convert("RGBA")
    for i,k in enumerate((.35,.65,1.0)): shrink(m,k).save(f"blocks/mushroom/{n}_stage{i}.png")
# farmland by fertility, recolored from vanilla
os.makedirs("blocks/soil",exist_ok=True)
for wet,base in (("dry","farmland"),("wet","farmland_moist")):
    v=vanilla(base); a=v.getchannel("A")
    for level,(bri,sat,flecks,fc) in {"poor":(1.3,.6,26,"c8b088"),"normal":(1.0,1.0,0,""),"rich":(.72,1.15,30,"6a8a30")}.items():
        im=ImageEnhance.Color(ImageEnhance.Brightness(v.convert("RGB")).enhance(bri)).enhance(sat).convert("RGBA"); r=random.Random(3)
        for _ in range(flecks): im.putpixel((r.randrange(32),r.randrange(32)),c(fc))
        im.save(f"blocks/soil/farmland_{level}_{wet}.png")
def sheet(rows,out,label=110,cell=72,bg=(120,170,225,255)):
    S=Image.new("RGBA",(label+cell*max(len(f) for _,f in rows),cell*len(rows)),bg); d=ImageDraw.Draw(S)
    for y,(n,fs) in enumerate(rows):
        d.text((4,y*cell+cell//2-5),n,fill="black")
        for x,f in enumerate(fs): S.alpha_composite(Image.open(f).convert("RGBA").resize((64,64),0),(label+x*cell+4,y*cell+4))
    S.save(out)
# growth sheet in two columns so it stays readable
for k,part in enumerate((P[:29],P[29:])):
    sheet([(n,[f"blocks/crops/{n}_stage{i}.png" for i in range(4)]) for n in part],f"sheets/growth{k+1}.png")
g1,g2=Image.open("sheets/growth1.png"),Image.open("sheets/growth2.png")
W=Image.new("RGBA",(g1.width+g2.width+12,g1.height),(90,90,90,255)); W.paste(g1,(0,0)); W.paste(g2,(g1.width+12,0)); W.save("sheets/growth.png"); os.remove("sheets/growth1.png"); os.remove("sheets/growth2.png")
sheet([(n,[f"blocks/trellis/{n}_stage{i}.png" for i in range(4)]) for n in FRUIT]+[("paddy rice",[f"blocks/rice/paddy_rice_stage{i}.png" for i in range(4)])],"sheets/trellis_rice.png")
sheet([("giant "+n,[f"blocks/giant/{n}_{f}.png" for f in ("side","top")]) for n in G]+[(n,[f"blocks/mushroom/{n}_stage{i}.png" for i in range(3)]) for n in ("golden_oyster","shiitake","lions_mane","white_button")]+[("mushroom bed",["blocks/mushroom/bed_side.png","blocks/mushroom/bed_top.png"])]+[("soil "+w,[f"blocks/soil/farmland_{l}_{w}.png" for l in ("poor","normal","rich")]) for w in ("dry","wet")],"sheets/giant_soil.png")
