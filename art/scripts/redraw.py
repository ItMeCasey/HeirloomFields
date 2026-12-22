# Drawn young/half-grown stages, climbers and giant crops replace the scripted ones. Run from art/.
import urllib.request, os, io
from PIL import Image, ImageDraw
P=open("scripts/fetch.py").read().split('P="')[1].split('"')[0].split()
ROOT="https://backblaze.pixellab.ai/file/"
ACC="36262a20-cef9-4b5c-9383-e88225a38f12"
def get(url): return Image.open(io.BytesIO(urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"art-fetch"}),timeout=60).read())).convert("RGBA")
def frame(oid,i): return get(f"{ROOT}pixellab-characters/objects/{ACC}/{oid}/rotations/frame_{i}.png")
def ground(im):   # sit every plant on the bottom row
    box=im.getbbox(); out=Image.new("RGBA",(32,32)); out.alpha_composite(im.crop(box),(box[0],32-(box[3]-box[1]))); return out
for stage,oid in ((1,"6ef3c45c-237e-4225-8c55-a13851c55561"),(2,"3e07904d-d956-48cc-8578-d649bd97baf7")):
    for i,n in enumerate(P): ground(frame(oid,i)).save(f"blocks/crops/{n}_stage{stage}.png")
T="9fa417ad-5d84-4c32-afbe-ee47d84bb005"
frame(T,0).save("blocks/trellis/trellis.png")
CL="grape peas beans hops cucumber vanilla black_pepper".split()
for k,n in enumerate(CL):
    for s,i in enumerate({"cucumber":(20,21,22,23),"vanilla":(24,25,26,27),"black_pepper":(32,30,38,39)}.get(n,range(1+k*4,5+k*4))): frame(T,i).save(f"blocks/trellis/{n}_stage{s}.png")
G="cabbage lettuce radish turnip onion tomato eggplant sweet_potato".split()
for i,n in enumerate(G):
    for j,face in enumerate(("side","top")):
        im=get(f"{ROOT}pixellab-tiles/{ACC}/947f7860-af74-41bc-946f-21a61a44bc87/tile_{i*2+j}.png"); px=im.load()
        for _ in range(6):          # fill stray white or clear corners from their neighbors
            for y in range(32):
                for x in range(32):
                    r,g,b,a=px[x,y]
                    if a<250 or (min(r,g,b)>215 and n!="turnip") or min(r,g,b)>244:
                        for dx,dy in ((1,0),(0,1),(-1,0),(0,-1)):
                            u,v=x+dx,y+dy
                            if 0<=u<32 and 0<=v<32:
                                q=px[u,v]
                                if q[3]>=250 and min(q[:3])<=215: px[x,y]=q; break
        im.save(f"blocks/giant/{n}_{face}.png")
for n in ("rice",):
    water=Image.new("RGBA",(32,32)); d=ImageDraw.Draw(water); d.rectangle([0,25,31,31],fill=(52,104,208,150))
    for x in range(1,30,8): d.line([(x,25),(x+4,25)],fill=(170,210,255,220))
    for i in range(4):
        im=Image.open(f"blocks/crops/rice_stage{i}.png").convert("RGBA"); im.alpha_composite(water); im.save(f"blocks/rice/paddy_rice_stage{i}.png")
def big(S,f,xy,s=64): S.alpha_composite(Image.open(f).convert("RGBA").resize((s,s),0),xy)
sky=(120,170,225,255)
S=Image.new("RGBA",(6*(4*66+20),10*80),sky); d=ImageDraw.Draw(S)
for k,n in enumerate(P):
    x,y=(k%6)*284,(k//6)*80
    for i in range(4): big(S,f"blocks/crops/{n}_stage{i}.png",(x+i*66+10,y+2))
    d.text((x+12,y+68),n,fill="black")
S.save("sheets/growth.png")
S=Image.new("RGBA",(110+4*104,8*104),sky); d=ImageDraw.Draw(S)
for y,n in enumerate(CL+["paddy rice"]):
    d.text((6,y*104+48),n,fill="black")
    for i in range(4): big(S,f"blocks/rice/paddy_rice_stage{i}.png" if n=="paddy rice" else f"blocks/trellis/{n}_stage{i}.png",(110+i*104,y*104+4),96)
S.save("sheets/trellis_rice.png")
S=Image.new("RGBA",(4*230,2*140),(100,100,100,255)); d=ImageDraw.Draw(S)
for k,n in enumerate(G):
    x,y=(k%4)*230,(k//4)*140
    big(S,f"blocks/giant/{n}_side.png",(x+8,y+4),96); big(S,f"blocks/giant/{n}_top.png",(x+112,y+4),96); d.text((x+60,y+112),n,fill="white")
S.save("sheets/giant.png")
