# Fields station and tool block models. Run from art/.
import json, os, random, zipfile, io
from pathlib import Path
from PIL import Image, ImageDraw, ImageEnhance
O="../../HeirloomOrchards/art/"
src=open(O+"scripts/stations.py").read()
exec(src[src.index("def size(a,b,f):"):src.index("for name,els in MODELS.items():")]+src[src.index("def render("):src.index("S=Image.new(\"RGB\",(3*260")])
JAR=zipfile.ZipFile(Path.home()/".gradle/caches/fabric-loom/26.3/minecraft-client.jar")
def vanilla(n): return Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/block/{n}.png"))).convert("RGBA").resize((32,32),0)
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
r=random.Random(4); os.makedirs("blocks/station",exist_ok=True)
def noise(name,cols):
    im=Image.new("RGBA",(32,32))
    for y in range(0,32,2):
        for x in range(0,32,2): ImageDraw.Draw(im).rectangle([x,y,x+1,y+1],fill=c(r.choice(cols)))
    im.save(f"blocks/station/{name}.png"); return im
def pic(name,path):
    im=Image.open(path).convert("RGBA"); return im
TEX={"wood":pic("wood",O+"wood/pomewood/planks.png"),"frame":pic("frame",O+"wood/pomewood/stripped_log_side.png"),"dark":pic("dark",O+"wood/nutwood/planks.png"),
 "iron":vanilla("iron_block"),"stone":vanilla("smooth_stone"),"water":noise("channel_water",["3468d0","4478e0","2c5cc0"]),
 "scraps":noise("compost_scraps",["5a7a2a","8a6a2a","a84a2a","6a5a20","7a9a3a"]),"compost":noise("compost_ready",["2a1a0e","3a2414","1e120a","4a3018"]),
 "straw":noise("straw",["d8b848","e8cc60","b89830"]),"cloth":noise("scarecrow_cloth",["4a6a9a","567aae","3e5a86"]),"sack":noise("scarecrow_sack",["b89868","c8a878","a88858"]),
 "hat":noise("scarecrow_hat",["7a5226","8a6030","664420"]),"grain":noise("grain",["e8c860","d8b048","c89838"]),"dark_eye":noise("eye",["1a1008","241810"])}
glass=Image.new("RGBA",(32,32),(200,232,250,40)); d=ImageDraw.Draw(glass)
d.rectangle([0,0,31,31],outline=c("e8f4fc"),width=2); d.line([(6,22),(16,6)],fill=(240,252,255,190),width=2); d.line([(20,27),(25,19)],fill=(240,252,255,160),width=2)
glass.save("blocks/station/greenhouse_glass.png"); TEX["glass"]=glass
def B(a,b,t): return (a,b,t)
def bin_(level,t):
    e=[B([2,0,2],[14,1,14],"dark")]   # inside the posts, so no face lies flush with theirs
    for x,z in ((1,1),(13,1),(1,13),(13,13)): e.append(B([x,0,z],[x+2,14,z+2],"frame"))
    for y in (2,6,10): e+=[B([3,y,1],[13,y+3,2],"wood"),B([3,y,14],[13,y+3,15],"wood"),B([1,y,3],[2,y+3,13],"wood"),B([14,y,3],[15,y+3,13],"wood")]
    return e+([B([2,1,2],[14,level,14],t)] if level else [])
def case(filled):
    e=[B([0,0,8],[16,2,16],"dark"),B([0,14,8],[16,16,16],"dark"),B([0,2,8],[1,14,16],"dark"),B([15,2,8],[16,14,16],"dark"),B([1,2,15],[15,14,16],"wood"),B([1,7.5,9],[15,8.5,15],"dark")]
    if filled:
        cols=["grain","scraps","compost","straw","sack","grain"]
        for i,(x,y) in enumerate(((2,2),(6.5,2),(11,2),(2,8.5),(6.5,8.5),(11,8.5))): e+=[B([x,y,10],[x+3,y+3.5,13],cols[i]),B([x+.5,y+3.5,10.5],[x+2.5,y+4.5,12.5],"frame")]
    return e
scare=[B([7,0,7],[9,14,9],"frame"),B([5,9,6],[11,18,10],"cloth"),B([0,15,7],[16,17,9],"frame"),B([1,14.5,6.5],[5,17.5,9.5],"cloth"),B([11,14.5,6.5],[15,17.5,9.5],"cloth"),
 B([0,13,7],[2,15,9],"straw"),B([14,13,7],[16,15,9],"straw"),B([5,7,6],[11,9,10],"straw"),B([5,18,5],[11,24,11],"sack"),B([6,21,11],[7.5,22.5,11.5],"dark_eye"),B([8.5,21,11],[10,22.5,11.5],"dark_eye"),
 B([3,24,3],[13,25,13],"hat"),B([5,25,5],[11,28,11],"hat")]
mill=[B([2,0,2],[14,3,14],"wood"),B([3,3,3],[13,7,13],"stone"),B([3.5,7.5,3.5],[12.5,11,12.5],"stone"),B([7,11,7],[9,12,9],"iron"),B([10.5,11,7.5],[12,15,9],"frame")]
thresh=[B([0,0,0],[16,2,16],"dark"),B([1,2,1],[15,6,15],"wood"),B([0,6,0],[16,7,2],"frame"),B([0,6,14],[16,7,16],"frame"),B([0,6,2],[2,7,14],"frame"),B([14,6,2],[16,7,14],"frame")]
def mortar(fill):
    e=[B([4,0,4],[12,2,12],"stone"),B([3,2,3],[13,3,13],"stone"),B([3,3,3],[4,8,13],"stone"),B([12,3,3],[13,8,13],"stone"),B([4,3,3],[12,8,4],"stone"),B([4,3,12],[12,8,13],"stone")]
    return e+([B([4,3,4],[12,5,12],"grain")] if fill else [])+[B([9,5,7],[11,13,9],"frame")]
def channel(wet):
    e=[B([3,0,0],[13,2,16],"stone"),B([3,2,0],[5,6,16],"stone"),B([11,2,0],[13,6,16],"stone")]
    return e+([B([5,2,0],[11,5,16],"water")] if wet else [])
def flip(els): return [([a[0],a[1],16-b[2]],[b[0],b[1],16-a[2]],t) for a,b,t in els]   # open side toward the front
MODELS={"compost_bin_empty":bin_(0,"scraps"),"compost_bin_filling":bin_(8,"scraps"),"compost_bin_ready":bin_(12,"compost"),
 "seed_case_empty":flip(case(False)),"seed_case_full":flip(case(True)),"scarecrow":scare,"hand_mill":mill,"threshing_block_empty":thresh,
 "threshing_block_loaded":thresh+[B([2,6,2],[14,8,14],"straw"),B([4,8,4],[11,9,11],"grain")],"mortar_empty":mortar(False),"mortar_full":mortar(True),
 "irrigation_channel_dry":channel(False),"irrigation_channel_wet":channel(True),"greenhouse_glass":[B([0,0,0],[16,16,16],"glass")]}
REF={"wood":"heirloomorchards:block/pomewood_planks","frame":"heirloomorchards:block/stripped_pomewood_log","dark":"heirloomorchards:block/nutwood_planks","iron":"minecraft:block/iron_block","stone":"minecraft:block/smooth_stone"}
FILES={"water":"channel_water","scraps":"compost_scraps","compost":"compost_ready","cloth":"scarecrow_cloth","sack":"scarecrow_sack","hat":"scarecrow_hat","dark_eye":"eye","glass":"greenhouse_glass"}
os.makedirs("models",exist_ok=True)
for name,els in MODELS.items():
    used=sorted({t for _,_,t in els})
    J={"textures":{t:REF.get(t,"heirloomfields:block/"+FILES.get(t,t)) for t in used},"elements":[]}; J["textures"]["particle"]=J["textures"][used[0]]
    for a,b,t in els:
        J["elements"].append({"from":a,"to":b,"faces":{f:{"uv":[0,0,min(16,size(a,b,f)[0]),min(16,size(a,b,f)[1])],"texture":"#"+t} for f in ("north","south","east","west","up","down")}})
    json.dump(J,open(f"models/{name}.json","w"))
S=Image.new("RGBA",(4*230,4*240),(120,170,225,255)); D=ImageDraw.Draw(S)
for k,(n,els) in enumerate(MODELS.items()):
    x,y=(k%4)*230,(k//4)*240
    L=Image.new("RGBA",S.size); render(els,L,x+115,y+(170 if n=="scarecrow" else 120),44 if n=="scarecrow" else 52); S.alpha_composite(L)
    D.text((x+8,y+224),n,fill="black")
S.save("sheets/models.png")
# empty jar and pouch keep the filled item's own shape
jar=Image.open("items/processed/mushroom_spawn.png").convert("RGBA"); px=jar.load()
solid={(x,y) for y in range(32) for x in range(32) if px[x,y][3]}; top=min(y for _,y in solid); out=Image.new("RGBA",(32,32))
for x,y in solid:
    if y<top+6: out.putpixel((x,y),px[x,y]); continue
    edge=any((x+i,y+j) not in solid for i,j in ((1,0),(-1,0),(0,1),(0,-1)))
    out.putpixel((x,y),(86,128,176,255) if edge else (205,232,250,55))
for y in range(top+10,26): out.putpixel((10,y),(240,252,255,220))
out.save("items/empty/empty_jar.png")
bag=Image.open("items/processed/seed_pouch.png").convert("RGBA"); box=bag.getbbox(); body=bag.crop(box)
flat=Image.new("RGBA",(32,32)); w,h=body.width,int(body.height*.55)
flat.alpha_composite(body.resize((w,h),0),(16-w//2,box[3]-h)); flat.save("items/empty/empty_pouch.png")
# a full watering can: the drawn one with water at the spout
can=Image.open("items/processed/watering_can.png").convert("RGBA"); d=ImageDraw.Draw(can)
box=can.getbbox()
for dx,dy in ((0,3),(2,6),(-1,8)): d.ellipse([box[0]+dx+1,min(29,box[1]+10+dy),box[0]+dx+3,min(31,box[1]+12+dy)],fill=c("5a9af0"),outline=c("2c5cc0"))
os.makedirs("items/filled",exist_ok=True); can.save("items/filled/watering_can_full.png")
files=[("watering can (empty)","items/processed/watering_can.png"),("watering can full","items/filled/watering_can_full.png"),("flour sack","items/processed/barley_flour.png"),("empty sack","items/empty/empty_sack.png"),
 ("spawn jar","items/processed/mushroom_spawn.png"),("empty jar","items/empty/empty_jar.png"),("seed pouch","items/processed/seed_pouch.png"),("empty pouch","items/empty/empty_pouch.png")]
C=Image.new("RGBA",(4*150,2*165),(139,139,139,255)); D=ImageDraw.Draw(C)
for k,(n,f) in enumerate(files):
    x,y=(k%4)*150,(k//4)*165; C.alpha_composite(Image.open(f).convert("RGBA").resize((128,128),0),(x+11,y+6)); D.text((x+14,y+145),n,fill="black")
C.save("sheets/containers.png")
