"""Every crop: the single list gen_assets.py writes to assets/heirloomfields/species.json, which the mod reads."""

# biome temperature ranges: snowy 0.0, taiga 0.25, forest 0.7, plains 0.8, jungle 0.95, savanna and desert 2.0
CLIMATES = {"cold": (0.0, 0.8), "temperate": (0.2, 1.0), "warm": (0.6, 2.0), "tropical": (0.9, 2.0), "any": (0.0, 2.0)}

# name: (game days from seed to ripe, climate, flags). Flags: regrow (picked, not broken), climber, giant, paddy, hybrid.
CROPS = {
    "barley": (1.5, "temperate", ""), "oat": (1.5, "cold", ""), "rye": (1.5, "cold", ""), "corn": (2.0, "warm", ""),
    "rice": (2.0, "warm", "paddy"), "millet": (1.5, "warm", ""), "buckwheat": (1.5, "cold", ""), "quinoa": (2.0, "cold", ""),
    "sorghum": (2.0, "warm", ""), "soybean": (2.0, "temperate", ""),
    "tomato": (2.0, "warm", "regrow giant"), "onion": (1.5, "temperate", "giant"), "garlic": (1.5, "temperate", ""),
    "pepper": (2.0, "warm", "regrow"), "chili": (2.0, "warm", "regrow"), "cabbage": (2.0, "cold", "giant"),
    "lettuce": (1.0, "temperate", "giant"), "spinach": (1.0, "cold", ""), "cucumber": (2.0, "warm", "climber"),
    "eggplant": (2.0, "warm", "regrow giant"), "zucchini": (2.0, "temperate", "regrow"), "sweet_potato": (2.0, "warm", "giant"),
    "radish": (1.0, "temperate", "giant"), "turnip": (1.0, "cold", "giant"), "celery": (2.0, "temperate", ""),
    "leek": (2.0, "cold", ""), "asparagus": (3.0, "temperate", "regrow"), "peas": (1.5, "temperate", "climber"),
    "beans": (1.5, "warm", "climber"),
    "strawberry": (2.0, "temperate", "regrow"), "blueberry": (3.0, "cold", "regrow"), "raspberry": (3.0, "temperate", "regrow"),
    "grape": (3.0, "temperate", "climber"), "pineapple": (3.0, "tropical", ""), "cantaloupe": (2.5, "warm", ""),
    "basil": (1.0, "warm", "regrow"), "mint": (1.0, "temperate", "regrow"), "rosemary": (1.5, "warm", "regrow"),
    "thyme": (1.5, "temperate", "regrow"), "sage": (1.5, "temperate", "regrow"), "ginger": (2.5, "tropical", ""),
    "turmeric": (2.5, "tropical", ""), "vanilla": (3.0, "tropical", "climber"), "black_pepper": (3.0, "tropical", "climber"),
    "saffron": (3.0, "temperate", ""), "tea": (3.0, "warm", "regrow"), "hops": (2.5, "cold", "climber"),
    "flax": (2.0, "temperate", ""), "cotton": (2.5, "warm", ""), "sunflower": (2.0, "temperate", ""),
    "triticale": (1.5, "cold", "hybrid"), "glass_gem_corn": (2.0, "warm", "hybrid"), "pineberry": (2.0, "temperate", "regrow hybrid"),
    "ghost_pepper": (3.0, "tropical", "regrow hybrid"), "purple_carrot": (1.5, "temperate", "hybrid"),
    "striped_tomato": (2.0, "warm", "regrow hybrid"), "moon_melon": (3.0, "temperate", "hybrid"), "sunroot": (2.0, "temperate", "hybrid"),
}

# Breeding pairs that can give a hybrid; "minecraft:" names are vanilla seeds.
HYBRIDS = {
    "triticale": ("rye", "minecraft:wheat_seeds"),
    "glass_gem_corn": ("corn", "millet"),
    "pineberry": ("strawberry", "pineapple"),
    "ghost_pepper": ("chili", "pepper"),
    "purple_carrot": ("minecraft:carrot", "minecraft:beetroot_seeds"),
    "striped_tomato": ("tomato", "eggplant"),
    "moon_melon": ("cantaloupe", "minecraft:melon_seeds"),
    "sunroot": ("sunflower", "sweet_potato"),
}

# The wandering trader also sells these seeds.
TRADER = "vanilla saffron tea black_pepper ginger turmeric pineapple cotton quinoa hops".split()

MUSHROOMS = "golden_oyster shiitake lions_mane white_button".split()
