# Heirloom Fields

Crops with soil fertility and cross-breeding.

- Mod id: `heirloomfields`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
Crops with soil fertility and cross-breeding.

## Content
50 crops and 8 hybrids, trellis climbers, giant crops, paddy rice, mushroom beds, fertility farmland, compost bin, seed case and pouch, field and processing tools.

## How it plays
Decided 2026-12-22 (the scaffold registers content only so far):
- Soil has one fertility bar. Farming drains it and compost restores it; low fertility means slower growth and lower grades. No crop rotation.
- Cross-breeding happens at a breeding bench: two seeds give a chance at a better or hybrid seed. The bench follows concept 2 (art/concepts/breeding_bench_2.png): a glass cloche over a seedling, magnifying glass and labeled seed drawers, two blocks wide (placed like a bed).
- Climate works as for trees: the wrong one lowers yield, vanilla watering rules apply, paddy rice needs standing water, and seasons are optional and always configurable.

## How it was built (2026-12-22, choices made while building)

- **Traits:** seeds carry Yield, Speed, Flavor and Hardiness, one to five stars, as trees do; a harvest carries the flavor stars as its grade (`heirloomfields:grade`).
- **Soil:** hoe as usual; farmland becomes fertility farmland (poor below 40, rich from 80) the first time a seed, compost, the probe or the watering can touches it. Vanilla crops on it drain it too, but only our crops grow slower on poor soil.
- **Climbers:** grapes, peas, beans, hops, cucumbers, vanilla and black pepper also grow on plain farmland; on a trellis they give more, are picked instead of broken and climb up to three trellises.
- **Rice:** planted on soil under one block of standing water it is a paddy; on farmland it grows slower.
- **Giant crops:** a ripe 2 by 2 patch on soil of 70 or more can become four giant blocks.
- **Mushrooms:** a mushroom or mushroom spawn used on top of a mushroom bed; the first spawn is crafted from a vanilla mushroom and compost. Shiitake also grows on mycelium, in any light (spawn used on mycelium is always shiitake).
- **Trellises** (2026-12-22, from play): A-frames that join their neighbors into runs, corners and crossings; a trellis stacked on another stands on two rails.
- **Block icons** (2026-12-22, from play): every block item shows its block model; seeds and plants stay flat.
- **Breeding:** the same seed twice improves traits; eight pairs can give a hybrid instead. One seed of each goes in, two come out.
- **Stations:** the hand mill and mortar are turned with an empty hand, the threshing block struck with a flail; sneaking takes the load back. Drying uses the campfire and smoker.
- **Wild seeds:** grass (by biome), village house chests, the wandering trader, threshing and breeding.
- **Climate:** the wrong biome halves the produce; greenhouse glass above makes it right. Seasons do nothing until a mod or script sets one.
- **Watering can:** fill at water, pour on farmland; irrigation channels carry water 16 blocks from a source.

## Later
Wiki, listing and release, eating the raw produce (cooking belongs to Heirloom Kitchen), other loaders and versions.

## Dependencies
Barely Core (required). Arc Effects, Kitted, addon of another mod and guide book: not asked before tonight's scaffold; none assumed, Casey to confirm.

Arc Effects (optional): when it is installed, vanilla particle effects (fire, smoke, steam, sparks, crumbs and the like) and the mod's own animations can be replaced with Arc Effects ones, with a config option to turn this off. This applies only to the Heirloom mods' own blocks, tools and animals; vanilla effects elsewhere in the world are never changed. Without it, everything works as before.

Every number (food values, buffs and their lengths, spoil times and storage rates, station times, growth, breeding, soil, production and trade prices) is a config option; the values in the series numbers table are only defaults.

Config screen: every option is editable in game from the mod list's Config button, through Barely Core's config screen. The mod list shows the mod's icon and banner (`iconFile` and `bannerFile`).

## Look
Detailed 32px textures on normal blocks; vanilla shapes for anything vanilla already has; empty versions of new containers. See art/.

## Questions asked
- Q: What should playing the Heirloom mods feel like? A: Cozy but deep.
- Q: Which mod is built first? A: Orchards, then Fields, Pastures and Kitchen.
- Q: How are traits shown? A: Visible grades.
- Q: Public or private repositories? A: Public.
- Q: How far should each build go tonight? A: Scaffold with art.
- Q: New biomes for the trees? A: No, vanilla biomes and rare ancient trees.
- Q: Minecraft versions newer than NeoForge 26.3? A: Not asked; 26.4 exists and can be a later port.

## Compatibility (required for the first release)

- [x] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes"
- [x] SMWTI or Jade, or "adds no blocks or entities"
- [x] ModJS global, then the KubeJS bridge and datapack JSON (no KubeJS build for 26.3: datapack JSON)
