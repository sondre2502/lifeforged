# Lifeforged guide

How to install it: [README](../README.md#install). How it works inside: [How it works](how-it-works.md).

- [Settings](#settings)
- [Existing worlds](#existing-worlds)
- [Other mods](#other-mods)
- [Problems](#problems)

## Settings

The first start writes `config/stilllife_ftf_bridge.properties`, with every setting explained. It applies to **new** worlds.
These are the ones most people change:

| Setting | Default | What it does |
|---|---|---|
| `latitude` | `still_life` | `still_life`: one warm equator. `ftf`: FreeTerraForged's warm and cold bands from your preset. |
| `pole_distance` | `50000` | Blocks from the equator to the coldest climate. Smaller = climates change faster. |
| `biome_sets` | `continents` | `continents`: one biome set per landmass. `regions`: several per continent (best for one-continent presets). Also `cells`, `halves`. |
| `american_share` | `0.5` | How much is in the American biome set, 0 to 1. |
| `snow_line_equator` | `auto` | Snow line at the equator (Y). `auto` = from this world's mountains (Y 820 with FreeTerraForged's Tall Mountains). |
| `snow_line_tundra` | `auto` | Snow line at the warm edge of the tundra (Y). `auto` = Y 304 with Tall Mountains. |
| `mountain_snow` | `true` | Snow where weather would put it. `false` = Still Life's solid white peaks. |
| `ground_cover` | `true` | Scree and rocky soil. `false` = FreeTerraForged's one mix. |
| `rock_strata` | `deep` | `off`, `bedded` (each mountain region its own rock, in tilted and folded layers, where rock is bare), `deep` (the same rocks through the whole land, also underground). Both use the same rocks. `deep` costs about 5-17% more generation time, most in mountains; set `bedded` to save it. |
| `forest_variety` | `true` | Natural clearings in forests. |
| `shores` | `true` | Rocky shores, mud flats, lake reeds. |
| `wetlands` | `1` | How common swamps, marshes, bogs and flooded grassland are on level ground along rivers and in humid low basins. `0` = only FreeTerraForged's own river wetlands, `2` = many. |
| `coastal_biomes` | `true` | Still Life's coast-only biomes (coastal temperate rainforest, pine woods ...) along the whole coast, about 370 blocks deep. `false` = only under steep coasts. |
| `coastal_moisture_reach` | `700` | Blocks inland over which the preset's Coastal Moisture Boost fades out. `0` = FreeTerraForged's own boost, which wets all low land. |

<details>
<summary>All other settings</summary>

| Setting | Default | What it does |
|---|---|---|
| `biome_set_region_size` | `25` | With `biome_sets=regions`: region size, percent of an average continent (1 to 100). |
| `mountain_cooling` | `0.25` | With `latitude=still_life`: cold alpine biomes instead of desert scrub under snow caps (0 to 1; 0 = off). |
| `peak_line_variation` | `40` | Blocks by which the snow line wanders, lower in gullies, higher on ridges (0 to 160). |
| `natural_snow_layers` | `true` | Thin snow follows the real ground; leaves keep snow only in snowfields. Needs the Smooth Layer Decorator. |
| `cave_floor_guard` | `exact` | `exact`: no snow or sand on cave floors. `vanilla`: Minecraft's check. `off`: Still Life's own rules. |
| `uplift_smoothing` | `1600` | Blocks over which FreeTerraForged's cliff between raised land and the coast becomes a slope (0 to 4000; 0 = off). |
| `beach_max_height` | `8` | Coast more than this above the sea is never beach (0 to 256; 0 = no limit). |
| `beach_shallows` | `4` | Sea up to this deep next to the shore is beach (0 to 32). |
| `wetland_pools` | `true` | Standing water in wetlands and salt lakes at any height. |
| `aspen_swamps` | `1` | How common aspen swamps are: 0, 1 = a quarter of suitable land, 2 = half (American biome set). |
| `salt_lakes` | `1` | How common salt lakes are, same scale (American biome set). |
| `salt_lake_water` | `0.35` | Share of a salt lake under water (0 to 0.8). |
| `enabled` | `true` | The whole mod on or off. Not saved per world. |

Snow lines are `auto` or a Y from 64 to 4064, and the tundra line may not be above the equator line. A value that is not
allowed is logged and the default is used.

</details>

**In FreeTerraForged's preset**, keep the *Erosion Decorator* on: scree, rock and shores need it. Keep the *Smooth Layer
Decorator* on for `natural_snow_layers`. Any preset and world height work.

**FreeTerraForged has its own equator** since 1.0.0049: choose an equator type for the temperature in the preset and set
`latitude=ftf`. It always lies at Z 0, wind and sun on the snow then don't follow latitude, and `mountain_cooling` does
nothing.

## Existing worlds

- A world keeps the settings it was made with, in `<world folder>/stilllife_ftf_bridge.json`. Editing the config never changes
  it. To change a world, edit that file and restart: only chunks generated afterwards change.
- **Coming from FreeTerraForged before 1.0.0054, start a new world.** Its terrain changed so much that new chunks don't
  match old ones.
- Worlds made with Lifeforged 6.0.1 to 6.0.3 keep their settings. Older ones open, but new chunks are generated as in a new
  world; their old settings are kept in `stilllife_ftf_bridge.json.old`.
- Settings that no longer exist are dropped from the config, with a line in the log.

## Other mods

| Mod | What changes |
|---|---|
| Nature's Spirit | Clay rock (kaolin) in about half of the dry mountain regions, travertine and chert, and more alpine plants. Its own biomes are kept out of the world. |
| Create | Its limestone is the main rock of limestone regions. |
| Still Life Naturalized | Its reeds and trees replace Lifeforged's along water. NeoForge only. [How to install it](#still-life-naturalized). |
| Streams Reflowing | Removes Lifeforged's pools unless you set `allWaterBanks=0` in `config/streamsreflowing.properties`. |
| VanillaBackport | Needed for its blocks. Its own biomes (Pale Garden, Dappled Forest, Sulfur Caves) are not placed. |
| C2ME, Lithium, ModernFix, FerriteCore | No known problems. |

### Still Life Naturalized

Use the FreeTerraForged build, 1.3.2-ftf, with Nature's Spirit and Lithostitched, and follow
[its own setup steps](https://github.com/sondre2502/still-life-naturalized#setup). It does not accept the original Still Life
jar yet: the game stops with "requires mr_still_life 0.3-ftf or above". Until it is updated, tell NeoForge to
skip that one check. In `config/fml.toml`, replace the line `dependencyOverrides = {}` with:

```toml
dependencyOverrides.still_life_naturalized = ["-mr_still_life"]
```

## Problems

### Mountains are cut off flat

The world got Still Life's height, 576 blocks, so everything stops at Y 511. This happens when a dedicated server creates the
world and loads FreeTerraForged's preset before Still Life. It cannot be repaired: create the world in single player and
copy it to the server.

### The world does not load, and the log names Still Life

Lifeforged only knows Still Life 0.3. When it worked, the log says `adapted the original Still Life in memory`.

### I changed a setting and nothing happened

The config is only for new worlds. Edit the world's own file ([existing worlds](#existing-worlds)).

### No scree, snow or rocky shores

Turn on the preset's *Erosion Decorator*, and check `ground_cover`, `mountain_snow` and `shores` in the world's file.

### Reporting something else

Include the coordinates, a screenshot, your mod versions, your preset, the world's `stilllife_ftf_bridge.json` and
`logs/latest.log` (Lifeforged's lines start with `[stilllife_ftf_bridge]`).
