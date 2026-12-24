# Changelog

How each feature works: [`docs/how-it-works.md`](docs/how-it-works.md). Worlds keep the settings they were made with.

## 6.1.3
- Looking up biomes in places that are not being generated (commands, map and seed tools, other mods) is hundreds of times
  faster. Generated land is the same as before. Such an answer can differ from the land right at the edge of two biomes.

## 6.1.2
- **New land generates faster**, with the same biomes and terrain. Lifeforged worked out exact ground heights for distant places
  that only cave and structure placement asks about, and repeated the climate of every column for each step of height.
- In new worlds, structures at the edge of two biomes can differ from 6.1.1. Existing worlds are not affected.
- `enabled=false` works with the original Still Life jar.

## 6.1.1
- The biome preview no longer stays black for a minute or more, and new worlds spend less time at 0%. Lifeforged measured the
  land with all its rivers; it now measures it without them, in a few seconds.
- Finding the places for strongholds in a new world is faster. Existing worlds keep their strongholds where they are.

A new world still waits at 0% for a while: FreeTerraForged works out its rivers then.

## 6.1.0

**Needs FreeTerraForged 1.0.0054 or newer. Start a new world:** FreeTerraForged's own terrain changed, so new chunks do not
match old ones.

**Easier to install**
- Uses the original Still Life 0.3 from Modrinth and adapts it in memory. No Python script and no `-ftf` jar any more (an
  existing `-ftf` jar still works).

**New**
- **Wetlands** grow where water would collect: along rivers, on floodplains and deltas, and in humid low basins. Before, all
  humid low land became swamp, hills included. One option, `wetlands` (0 to 2), replaces `humid_swamps`, `swamp_humidity`
  and `swamp_max_height`.
- **Painted deserts** have folded, coloured beds of terracotta, with sand and red sand on ledges and gentle ground.
- FreeTerraForged's lakes in hot, dry American country are **salt lakes** with a white bed and shore.
- **River deltas** are marsh up to the water, and floodplains get more pools, reeds, grass and ferns.

**Fixed**
- Works with FreeTerraForged's new terrain code. 6.0.2 stops at startup on FreeTerraForged 1.0.0046 and newer.
- Low river banks no longer turn into bare rock.
- Gravel, mud and reeds were missing in some chunks near humid coasts ("shores failed" in the log).
- Shores and floodplains keep the right climate next to FreeTerraForged's own changes there.


**Removed**
- VanillaBackport's Pale Garden, Dappled Forest and Sulfur Caves, and `sulfur_rock`. They were off by default. The mod itself
  is still needed.
- Eight fine-tuning options, now fixed at their defaults: `snow_caps`, `snow_cliff_steepness`, `snow_cap_fade`,
  `keep_wetland_biomes`, `column_depth`, `salt_lake_max_relief`, `salt_lake_slope_pools`, `biome_set_blend`. Also
  `wetland_max_height`, which FreeTerraForged made pointless.
- Support for worlds made with 6.0.0 or older. They open, but new chunks are generated as in a new world. Worlds made with
  6.0.1 to 6.0.3 keep their settings.

## 6.0.2
- Fixed a crash when a new world starts generating (`Thread limit exceeded replacing blocked worker`), seen with C2ME.

## 6.0.1
- FreeTerraForged's Coastal Moisture Boost acts on the coast only (`coastal_moisture_reach`), and snow ignores its Rain Shadow.
- Still Life's coastal biomes follow the whole coast (`coastal_biomes`).
- `auto` snow lines no longer depend on what lies at the origin.
- `bedded` and `deep` rock use the same rocks; `regional` is gone.
- Forest clearings cover a tenth of the land; the belts along forest edges are gone.
- Still Life's American biomes have biome tags, so villages and other structures appear there.

## 6.0.0
The mod is now called **Lifeforged**.
- One biome set per landmass.
- A snow line that follows the climate, fitted to each world's mountains, with mountain biomes under it.
- Snow in gullies, hollows and shade; thin snow follows the ground.
- Scree, thin rocky soil, and rock regions with tilted and folded layers, also underground.
- A ragged treeline with alpine plants above it; no trees on cliffs.
- Rocky shores, mud flats and lake reeds.
- `stilllife_ftf_bridge:terrain` for datapacks.

## 5.x
- **5.6**: cold alpine biomes under snow caps instead of desert scrub (`mountain_cooling`).
- **5.5**: no snow or sand on cave floors (`cave_floor_guard`); cave biomes reach down to bedrock.
- **5.4**: several biome sets on one continent (`biome_sets`).
- **5.3**: Fabric version; VanillaBackport is required.
- **5.2**: the snow line wanders (`peak_line_variation`).
- **5.1**: water in salt lakes; ragged borders between biome sets; FreeTerraForged's lakes and rivers left as they are.
- **5.0**: low beaches (`beach_max_height`, `beach_shallows`); wetlands keep their water.

## 4.x
- **4.8**: the cliff between raised land and the coast becomes a slope (`uplift_smoothing`).
- **4.5**: pools in wetlands at any height (`wetland_pools`).
- **4.4**: aspen swamps and salt lakes.
- **4.0**: snow stays on peaks; settings saved per world.

## 3.0.1
- Sondre's *Still Life x FreeTerraForged Bridge*: Still Life's biomes placed by FreeTerraForged's real terrain.

The full text of older entries is in this file's history on GitHub.
