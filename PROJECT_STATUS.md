# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: Every loader and version from 1.20.1 to 26.x is built and passes the self test; the new builds are not pushed, not seen on a real client and not released.
Spend: PixelLab subscription generations

## Design
- [x] First-release art decisions (w:2)
- [x] Mechanics decisions: soil, rotation, breeding, climate (w:3)

## Artwork
- [x] Art list (w:1)
- [x] Crop growth stages and hybrids (w:5)
- [x] Produce, seed and processed items (w:4)
- [x] Trellis, giant crops, rice, mushrooms, soil (w:4)
- [x] Station and tool models (w:3)
- [x] Icon and banner (w:1)

## Build
- [x] Repository, scaffold and Command Center through modflow (w:2)
- [~] Blocks and items registered with art, seen in a hidden client, not yet by Casey (w:3)
- [x] Two-wide breeding bench block, seen in a hidden client (w:2)
- [x] Crops, trellis climbers, paddy rice, giant crops and mushroom beds (w:5)
- [x] Soil fertility and compost bin (w:3)
- [x] Breeding bench with traits, grades and eight hybrids (w:4)
- [x] Climate, greenhouse glass, watering and the season hook (w:2)
- [x] Field and processing tools and stations (w:4)
- [x] Wild seed sources and crafting recipes (w:3)
- [x] Hoppers and pipes reach the bench (both halves), stations, compost bin and seed case (w:2)
- [x] One outline and collision box for each block state, at the model's average size and built once (self tested), and no model faces z-fight (w:2)
- [x] Stations, compost bin, seed case and bench show the real items they hold, and the bin its fill level: self tested, seen in a hidden client with hoppers and a chunk reload, not yet by Casey (w:3)
- [x] Recipe viewers: every page, recipe and item in BEI, JEI and REI, before and after a reload (`client_tour.py --compat`); no EMI build for 26.3 (w:3)
- [x] ModJS global: every call, event and a script reload run with ModJS installed (`scripts/modjs_test.py`) (w:2)
- [x] KubeJS: datapack JSON, as 26.3 has no KubeJS build; the helper script is there for versions that do (w:1)
- [x] SMWTI overlay: fertility, traits, breeding and composting, seen in a hidden client (w:1)
- [~] Arc Effects particles: run on a server, not seen (w:1)
- [x] Casey plays it and approved it (w:2)
- [x] Station and tool sounds: our own clips, picked by Casey (w:2)

## Branding and listing
- [x] Banners, CurseForge description and listing kit (w:2)
- [x] Gallery pictures rendered with Diorama, captured in game and uploaded to CurseForge (w:2)
- [x] CurseForge project created and id recorded (w:1)
- [x] Wiki built (w:2)
- [x] Wiki live (w:1)

## Ports
- [x] NeoForge, Forge and Fabric on 26.1.2, 26.2, 26.3 and 26.4: all 12 pass the self test, on Barely Core 2026.12.29 (w:5)
- [ ] The new builds seen on a real client (w:3)
- [ ] CI green for all 12 (w:1)
- [ ] Ports released (w:2)
- [x] 1.21.1 and 1.20.1 on NeoForge, Forge and Fabric (w:5)
- [~] Recipe viewers, Jade, SMWTI and scripting on 1.20.1 and 1.21.1: compiled, server side run; viewer pages not seen in game (w:3)

## Testing and release
- [x] Shared CI installed and green (w:1)
- [~] First release on CurseForge: uploaded, waiting for approval (w:1)
- [x] Jade lines and a KubeJS bridge, checked with and without Jade; KubeJS has no 26.3 build (w:2)
- [ ] Release 2026.12.2 with Jade and KubeJS, with its description and wiki updates (w:1)
- [x] Released as 2026.12.3 on GitHub, Maven and CurseForge (w:1)
