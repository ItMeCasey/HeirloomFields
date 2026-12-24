# Scripting Heirloom Fields

## Recipes and drop tables

Everything is datapack JSON, so a datapack or a script that writes data can add, change and remove it:

| What | Where |
|---|---|
| Hand mill, threshing block, mortar | recipe types `heirloomfields:milling`, `heirloomfields:threshing`, `heirloomfields:grinding`: `ingredient`, `result`, optional `byproduct` and `strokes` |
| Hybrids | recipe type `heirloomfields:breeding`: `first`, `second`, `result` |
| Crafting and drying | vanilla recipe types |
| Crop, mushroom, giant and block drops | `data/heirloomfields/loot_table/blocks/` |
| Seeds from grass and village chests | `data/heirloomfields/loot_table/gameplay/` and `loot_modifiers/` |
| Wandering trader | `data/heirloomfields/villager_trade/` |

Tags: `heirloomfields:seeds` (what the breeding bench and pouch take), `heirloomfields:compostable`.

The paths above are for Minecraft 26.x. On 1.21.1 the recipe and loot folders are `recipe` and `loot_table`, and on 1.20.1 they
are `recipes` and `loot_tables`. On 1.20.1 and 1.21.1 the wandering trader's seeds are set in code, not in data.

## ModJS

Server and startup scripts get the `HeirloomFields` global.

| Call | What it gives |
|---|---|
| `on('harvest' \| 'bred' \| 'processed', event => ...)` | the event has `level()`, `pos()`, `what()` and `stack()` |
| `fertility(level, x, y, z)` | 0 to 100, or -1 when the block is not farmland |
| `setFertility(level, x, y, z, value)` | false when the block is not farmland |
| `crop(level, x, y, z)`, `stage(level, x, y, z)` | the crop's name or null; 0 to 3 or -1 |
| `species()` | every crop name |
| `grade(item)`, `traits(item)`, `setTraits(item, yield, speed, flavor, hardiness)` | stars, 1 to 5; `item` is an id, `Item.of(...)` or a game stack, and `setTraits` gives a game stack |
| `setSeason(name)` | `spring`, `summer`, `autumn`, `winter` or null; growth uses the configured multiplier |
| `season(level)` | the season crops grow by, or null for none |

## KubeJS

With KubeJS installed the mod writes `kubejs/startup_scripts/heirloomfields.js`, which puts the same calls in `global.HeirloomFields`.
There is no KubeJS build for NeoForge 26.3, so this has been compiled but never run; there the datapack JSON above is what scripts and packs change.
