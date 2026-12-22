# Fetch the PixelLab review packs and build sheets. Run from art/.
import urllib.request, os
from PIL import Image, ImageDraw
P="barley oat rye corn rice millet buckwheat quinoa sorghum soybean tomato onion garlic pepper chili cabbage lettuce spinach cucumber eggplant zucchini sweet_potato radish turnip celery leek asparagus peas beans strawberry blueberry raspberry grape pineapple cantaloupe basil mint rosemary thyme sage ginger turmeric vanilla black_pepper saffron tea hops flax cotton sunflower triticale glass_gem_corn pineberry ghost_pepper purple_carrot striped_tomato moon_melon sunroot".split()
X="barley_flour rye_flour rolled_oats cornmeal rice_flour buckwheat_flour millet_flour white_rice soybean_meal compost straw linen_thread linen_cloth cotton_thread cotton_cloth dried_herbs dried_tea cured_vanilla ground_black_pepper chili_powder turmeric_powder dried_ginger dried_saffron dried_hops raisins sunflower_kernels red_dye soil_probe seed_pouch scythe watering_can scarecrow mortar_and_pestle hand_mill threshing_flail compost_bin seed_display_case trellis mushroom_spawn golden_oyster shiitake lions_mane white_button fertilizer".split()
assert len(P)==58
BASE="https://backblaze.pixellab.ai/file/pixellab-characters/objects/36262a20-cef9-4b5c-9383-e88225a38f12/%s/rotations/frame_%d.png"
for folder,oid,names,suf in (("plants","9b2ab0b7-1087-4287-bed2-97f7ee9f79b2",P,"_mature"),("items/produce","17ef4807-2e19-461c-93f3-0d03fece25c0",P,""),
    ("items/seeds","567e149c-1ce3-4bd2-9823-4a2a9e0f5e22",P,"_seeds"),("items/processed","2601e99c-625c-45e5-a4d4-0a9520daf87b",X,"")):
    os.makedirs(folder,exist_ok=True)
    S=Image.new("RGBA",(10*108,((len(names)+9)//10)*112),(105,105,105,255)); d=ImageDraw.Draw(S)
    for i,n in enumerate(names):
        f=f"{folder}/{n}{suf}.png"
        open(f,"wb").write(urllib.request.urlopen(urllib.request.Request(BASE%(oid,i),headers={"User-Agent":"art-fetch"}),timeout=60).read())
        x,y=(i%10)*108,(i//10)*112; S.alpha_composite(Image.open(f).convert("RGBA").resize((96,96),0),(x+6,y+2)); d.text((x+3,y+100),n[:17],fill="white")
    S.save(f"sheets/{folder.split('/')[-1]}.png")
