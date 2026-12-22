# Terrain data for datapacks

Classes: `TerrainFilter`, `TerrainCondition`, `TerrainSpec`, `TerrainFacts`. How the systems behind the fields work:
[How it works](how-it-works.md).

Everything the bridge knows about a column's terrain is open to datapacks under one id, `stilllife_ftf_bridge:terrain`,
in two registries:
- as a **placement modifier** (a filter in a placed feature's `placement` list, after `heightmap`): the feature is placed
  only where the column matches;
- as a **surface rule condition** (in `minecraft:condition` rules): true where the column matches.

Both take the same JSON fields. Every field is optional and an empty object matches everywhere. In a world that is not a
FreeTerraForged world everything matches. A field that reads a bridge option is **ignored** (matches) when that option is
off in the world, so a feature written for the full bridge still generates, unfiltered by that field, in worlds without
it; the table says which option each field needs. Unknown names in the list fields (`talus`, `faces`, `rock_suites`, ...)
are a load error that lists the allowed names.

**Where the values come from.** FTF's cell of the column (slope, sediment, river zone, terrain category, water level),
the climate bridge (snow line, humidity, latitude), the rock provinces (`Provinces`, `Strata`), the talus model
(`TalusField`, as `ground_cover` uses it), and the snow model (`SnowModel` / `SnowField`, as `mountain_snow` uses it,
including its sun, wind and shelter terms). All of these are worked out from FTF's terrain model, not from blocks, so they
are the same from any chunk, in any order, before and after the chunk is built. Only `hollow`, `prefer_facing`, `faces`,
`forest_edge` and the ground height the snow fields are judged at read the real blocks (within 2 blocks of the column),
which feature placement may do; surface rules run before those blocks are final, so there `hollow` and `prefer_facing` use
FTF's model ground, and `faces` and `forest_edge` are refused.

**The talus fields are the model's answer.** They say what the talus model makes of the column (the deposit `ground_cover`
lays there), read without blocks. `ground_cover` leaves some tops alone (blocks it doesn't treat as erodible, sand outside
dry land, snow, and river banks, which the erosion pass leaves alone), and on those the model may still say "talus" (on
river banks it says `none`, or `rock` where FTF's own rule bares rock). Combine with `faces`
or a block predicate where the real top matters.

**Cost.** A filter runs for every placement attempt (thousands per chunk). One FTF cell copy per attempt; the province,
climate and talus facts are worked out once per column and thread and kept for the 12 most recently used chunks (shared
by the filter and the surface condition); the snow and exposure fields come from the snow field, one per chunk and thread
(shared with `mountain_snow`'s own passes); the talus window is the one `ground_cover`'s erosion pass built for the same
chunk on the same thread when it is still kept (4 per thread), otherwise it is read from FTF's cell cache (no world
access, so columns a chunk away are fine). Fields that aren't set cost nothing. A talus trace is a few microseconds, once
per column.

## Fields

"real" = reads real blocks (feature placement only; for surface rules see the notes).

| Field | Type, unit, range | Meaning | Needs | Typical |
|---|---|---|---|---|
| `min_slope`, `max_slope` | FTF steepness, 0..~2 | FTF's slope of the column (the preset's rock / scree / dirt steepness: 0.8 / 0.6 / 0.45). A feature with `min_slope` 0.45 or more (a steep-slope painter: Still Life's stone_cliff, steep_slope_*) also skips columns where `mountain_snow` keeps snow ground (`MountainSnow.deepSnow`, real blocks; feature placement only), so it does not paint snowfields into rock | | trees `max 0.6`; ledges `min 0.3` |
| `min_floodplain`, `max_floodplain` | 0..1 | river floodplains and the islands of deltas | | `min 0.3` |
| `min_sediment`, `max_sediment` | 0..1 | FTF erosion sediment (deposited soil: valley floors, foot slopes) | | valley gravel `min 0.25` |
| `river_zones` | list: `riverbed`, `banks`, `valley_floor`, `valley_fadeout`, `none` | FTF's river zone of the column | | |
| `terrain_categories` | list: `deep_ocean`, `shallow_ocean`, `coast`, `beach`, `river`, `lake`, `salt_lake` (a lake in the salt lake biome), `wetland`, `flatland`, `lowland`, `highland`, `island` | FTF terrain category | | |
| `max_above_water` | blocks | at most this far above the nearby river's water (river zones only) | | 2-3 |
| `min_hollow`, `max_hollow` | blocks, about -4..4 | how far the ground 2 blocks around lies above the column: + hollows, gullies, step feet; - ridges, edges | real (model in surface rules) | |
| `avoid_chutes` | bool | not in steep gullies (slope > 0.5 and hollow > 0.35) | real (model) | trees `true` |
| `min_temperature`, `max_temperature` | biome temperature | the biome's, cooled 0.05 per 40 blocks above Y 80 | | |
| `requires_rain` | bool | only in biomes with precipitation | | |
| `prefer_facing`, `facing_bias` | `north` / `south` / `east` / `west`, 0..1 | on slopes facing the other way, skipped this share of the time | real (model) | 0.3-0.4 |
| `facing_max_snow_line` | blocks | `prefer_facing` only below this snow-line distance, fading out over the 30 blocks above it | climate bridge | conifers `-100` |
| `ridge_thinning` | 0..1 | skipped up to this share on ground standing 16-48 blocks above the land 32 blocks around | | 0.5 |
| `min_snow_line`, `max_snow_line` | blocks | above (+) / below (-) where Still Life's snowy peaks begin here | climate bridge | belt `-70..-10` |
| `treeline` | `[from, to]` blocks | skipped more and more from `from` to `to` (snow-line distance), always above `to` | climate bridge | `[-110, -45]` |
| `treeline_shelter` | blocks per unit of `shelter` | raises the treeline in sheltered ground (gullies, benches), lowers it on ribs | climate bridge | 20-30 |
| `treeline_sun` | blocks per unit of `2 x insolation - 1` | raises it on sunny faces, lowers it on shady ones | climate bridge | 15-25 |
| `treeline_wind` | blocks per unit of `wind` | lowers it on windward slopes and crests, raises it in the lee | climate bridge | 10-20 |
| `treeline_ragged`, `treeline_ragged_size` | blocks; blocks (default 24) | plus smooth noise of +-this many blocks, in patches this wide | | 8-15 |
| `fade_in` | `[from, to]` blocks | the treeline upside down: never below `from`, skipped less and less up to `to` (snow-line distance), shifted by the same `treeline_*` terms; with `treeline` it makes a belt with soft, ragged edges on both sides | climate bridge | krummholz `[-72, -46]` |
| `min_insolation`, `max_insolation` | 0..1 | sun on the slope: 0.5 on flat ground, 0 in full shade, 1 at twice flat ground's light or more. The sun stands on the equator's side, low at high latitudes (so the contrast is strongest there, and weak near the equator) | climate bridge | sunny `min 0.55`; shady `max 0.4` |
| `min_wind`, `max_wind` | -1..1 | wind exposure: + slopes facing into the prevailing wind and crests (scoured), - lee slopes and the ground behind crests (loaded) | climate bridge | exposed `min 0.3` |
| `min_shelter`, `max_shelter` | -1..1 | the land's shape 2-32 blocks around: + gullies, couloirs, cirques, benches; - ribs, spurs, ridges | climate bridge | gullies `min 0.3` |
| `wind_thinning` | 0..1 | skipped up to this share, by wind exposure (none at <= 0, all of it at 1) | climate bridge | 0.3-0.5 |
| `shade_thinning` | 0..1 | skipped up to this share, by shade (none at insolation >= 0.5, all of it at 0) | climate bridge | 0.3-0.5 |
| `snow` | bool | `true`: the column holds snow (layers or snow ground) in `mountain_snow`'s model; `false`: bare | mountain_snow | `false` for plants |
| `min_snow_depth`, `max_snow_depth` | layers (8 = a block), 0..~19 | the model's snow depth (0 where bare) | mountain_snow | |
| `min_snow_margin`, `max_snow_margin` | score, -1..~1 | `>= 0` holds snow (higher = deeper inside a snowfield); just below 0 = bare but at a snowfield's edge; -1 far below any snow | mountain_snow | snow edge `-0.12..0` |
| `min_humidity`, `max_humidity` | -1..1 | Still Life's humidity | climate bridge | |
| `climates` | list: `cold`, `temperate`, `humid`, `arid` | `ground_cover`'s smooth climate class (cold: biome temperature < 0.3; arid: no rain or `c:is_dry`; humid / temperate by Still Life's humidity, with a wavy edge) | climate bridge | |
| `min_wetness`, `max_wetness` | 0..1 | how readily plants retake bare ground: 0 cold or dry, about 0.5-0.8 temperate, 0.85+ humid; fading out over the 90 blocks below the snow line | climate bridge | moss `min 0.3` |
| `talus` | list, see below | only on these talus kinds | ground_cover | |
| `avoid_talus` | list, see below | not on these kinds | ground_cover | trees `["fresh", "rock"]` |
| `min_talus_position`, `max_talus_position` | 0..1 | along the deposit: 0 at the apex below the face, 1 at the toe; fans count as 1; fails on columns that are no deposit | ground_cover | toe `min 0.6` |
| `min_face_distance`, `max_face_distance` | blocks, 0..15 or infinite | up the fall line to the rock face feeding the column (0 on bare rock; steep scree-angle ground counts as a face when there is no rock); infinite with no face within 15 | ground_cover | near cliffs `max 8` |
| `faces` | list: `open`, `ledge`, `face`, `cliff` | the real ground's shape from the blocks 5 x 5 around (`SnowModel.face`): `open` gentle ground; `ledge` a flat 3 x 3 (at most 1 block of relief) with at least two columns 2 blocks away standing 2+ higher, whatever the slope around; `face` about 1:1 (1-block risers); `cliff` steeper | real; refused in surface rules | trees `["open", "ledge"]` |
| `rock_families` | list: `grey`, `dark`, `pale` | the rock province's family (`pale` = limestone and dolomite hills) | ground_cover | |
| `rock_suites` | list: `grey`, `andesitic`, `dark`, `limestone`, `dolomite`, `granitic`, `kaolin_buff`, `kaolin_ochre`, `kaolin`, `painted` (terracotta) | the province's bedrock suite (kaolin only in dry land with Nature's Spirit) | ground_cover and rock_strata | |
| `min_greenness`, `max_greenness` | 0.3..1.4 | how readily plants take over the province's scree | ground_cover | |
| `min_bare_rock`, `max_bare_rock` | 0..1 | how much bare rock shows through the province's thin soil | ground_cover | |
| `forest_edge` | blocks | only within this many blocks of where forest meets open land | real; refused in surface rules | 8-12 |
| `clearings` | 0..1 | skipped in natural clearings, this share of the land | forest_variety | 0.1 |
| `requires_option` | `shores`, `ground_cover`, `mountain_snow`, `natural_snow_layers`, `forest_variety`; `!` before the name: only when it is off | only when this option is on (off) | | `"!ground_cover"` |
| `skip_with_natural_snow` | bool | not with `natural_snow_layers` (for features that set snow layers themselves) | | |
| `skip_if_loaded` | list of mod ids | not when one of these mods is installed | | |

"climate bridge" = the field needs the bridge's climate translation to know the world (always so in a Still Life FTF
world with the bridge enabled); otherwise it is ignored.

Talus kinds (`talus`, `avoid_talus`): `fine` (gravel and fine rock at the apex), `medium` (broken rock), `coarse` (blocks
and boulders at the toe), `mossy` (moss over blocks, wet climates), `overgrown` (the toe taken back by soil and plants),
`fan` (fines run out past the toe), `thin_soil`, `thin_gravel` and `outcrop` (steep ground with no face above), `rock`
(bare rock by FTF's rule: cliffs and ground above the rock line), `none`; groups `fresh` = fine, medium, coarse; `old` =
mossy, overgrown; `deposit` = fresh and old.

**Probability fields** (`facing_bias`, `ridge_thinning`, `treeline`, `fade_in`, `wind_thinning`, `shade_thinning`):
both use a hash of the column (with a salt per field), never the placement's random: tests that read blocks around the column can come out differently while a neighbouring chunk is still being decorated, and when that decided whether a roll drew from the shared random, every later placement of the feature in the chunk moved (two worlds of one seed differed in about 2% of their trees).

**Surface rules.** The condition is worked out once per column and used for every block of it. Heights come from FTF's
model ground (the top block by FTF's terrain model, within a block or two of the real one): snow line, treeline,
temperature and `max_above_water` at the model ground + 1 (where a feature would stand), the snow fields at the model
ground. The bridge's erosion pass (`ground_cover`) runs later and rewrites the top of steep ground and talus (and
`mountain_snow` then lays or bares snow ground), so surface rules with this condition matter on gentle ground and for
what lies under the top block; the talus fields let a rule agree with where the deposits will be.

## Examples

**1. A ragged treeline for a spruce feature.** Spruces thin out from 110 to 45 blocks below the snow line, but the line
climbs about 25 blocks into sheltered gullies and 20 on sunny faces, drops 15 on windward crests, and wanders +-12 blocks
in 24-block patches; no trees on fresh talus, bare rock, faces, cliffs or snow.
```json
{ "type": "stilllife_ftf_bridge:terrain",
  "max_slope": 0.6, "avoid_chutes": true,
  "treeline": [-110, -45],
  "treeline_shelter": 25, "treeline_sun": 20, "treeline_wind": 15,
  "treeline_ragged": 12, "treeline_ragged_size": 24,
  "wind_thinning": 0.4,
  "avoid_talus": ["fresh", "rock"],
  "faces": ["open", "ledge"],
  "snow": false }
```

**2. Shrubs only on old talus toes.** Pioneer shrubs on the lower part of deposits that are already mossy or overgrown, or
coarse at the toe, where plants can grow at all; on gentle ground only.
```json
{ "type": "stilllife_ftf_bridge:terrain",
  "talus": ["old", "coarse"], "min_talus_position": 0.6,
  "min_wetness": 0.15, "faces": ["open"], "snow": false }
```

**3. Moss and grass on cliff ledges.** Only on ledges inside cliff bands (a flat 3 x 3 with a wall behind) on steep land,
below the snow line, bare of snow, where it is wet enough.
```json
{ "type": "stilllife_ftf_bridge:terrain",
  "faces": ["ledge"], "min_slope": 0.45,
  "max_snow_line": -5, "snow": false, "min_wetness": 0.3 }
```

**4. A flower feature limited to limestone provinces.** Pale limestone and dolomite ranges, sunny gentle ground, not on
talus or rock, temperate or humid climate. (`rock_suites` needs `rock_strata` on; `"rock_families": ["pale"]` is the same
set of provinces and only needs `ground_cover`.)
```json
{ "type": "stilllife_ftf_bridge:terrain",
  "rock_suites": ["limestone", "dolomite"],
  "max_slope": 0.5, "min_insolation": 0.45,
  "avoid_talus": ["deposit", "rock"], "climates": ["temperate", "humid"] }
```

**5. Gravel on steep valley floors (surface rule).** The top of river banks and valley floors that are steep and hold
sediment, near the water, becomes gravel (combine with `stone_depth` / `stilllife_ftf_bridge:surface_layer` as usual):
```json
{ "type": "minecraft:condition",
  "if_true": { "type": "minecraft:stone_depth", "offset": 0, "surface_type": "floor", "add_surface_depth": false, "secondary_depth_range": 0 },
  "then_run": {
    "type": "minecraft:condition",
    "if_true": { "type": "stilllife_ftf_bridge:terrain",
                 "river_zones": ["banks", "valley_floor"], "min_slope": 0.2,
                 "min_sediment": 0.25, "max_above_water": 3 },
    "then_run": { "type": "minecraft:block", "result_state": { "Name": "minecraft:gravel" } } } }
```

**6. A brown subalpine belt (surface rule).** From 70 to 10 blocks below the snow line, on gentle, exposed ground (not in
sheltered hollows, not in the lee), cold or temperate, off talus and snow, the top becomes coarse dirt; the erosion pass
still lays its talus and alpine patches over it on steep ground.
```json
{ "type": "minecraft:condition",
  "if_true": { "type": "minecraft:stone_depth", "offset": 0, "surface_type": "floor", "add_surface_depth": false, "secondary_depth_range": 0 },
  "then_run": {
    "type": "minecraft:condition",
    "if_true": { "type": "stilllife_ftf_bridge:terrain",
                 "min_snow_line": -70, "max_snow_line": -10, "max_slope": 0.45,
                 "max_shelter": 0.3, "min_wind": -0.2, "climates": ["cold", "temperate"],
                 "avoid_talus": ["deposit", "rock", "outcrop"], "snow": false },
    "then_run": { "type": "minecraft:block", "result_state": { "Name": "minecraft:coarse_dirt" } } } }
```

Old datapacks may still carry `regional_mix` and `mix_salt`; they are ignored.

## Lifeforged's own mountain plants

Lifeforged's features (`data/stilllife_ftf_bridge/worldgen`, added by `neoforge/biome_modifier/alpine*.json` and on Fabric by
`StillLifeFtfBridge.RIVERSIDE` / `NATURES_SPIRIT`) and the trees of Still Life's FTF edition
(`still-life-patch/patch_terrain.py`) all use this filter. d = blocks above (+) or below (-) the snow line; "shift" =
`treeline_shelter` / `_sun` / `_wind` / `_ragged`.

| Zone | Features | Filter |
|---|---|---|
| Forest (Still Life trees and tree groups, patch_terrain) | every tree feature a biome places | `max_slope 0.65`, `faces [open, ledge]`, `avoid_talus [fresh, rock]`, `avoid_chutes`, `ridge_thinning 0.4`, `wind_thinning 0.25`, treeline broadleaf `[-145, -80]`, conifers `[-110, -50]`, shift 25 / 30 / 15 / 12 (patches 28), clearings; conifers lean north only up to 125 blocks below the line (`facing_max_snow_line -125`), so sunny faces carry the treeline higher |
| Treeline clumps and single small trees | `treeline_clumps` (2-4 small spruces, `treeline_spruce` 4-7 blocks, 1 placement every second chunk), `treeline_singles` (1 in 5 chunks) | clumps: fade_in `[-120, -84]`, treeline `[-62, -34]`; singles `[-115, -78]` / `[-52, -26]`; shift 25 / 30 / 15 / 12; `min_shelter 0` (not on ribs), `wind_thinning 0.5`, `max_slope 0.55-0.6`, `faces [open, ledge]`, `avoid_talus [fresh, rock]`, `snow false`, rain, `max_temperature 0.6` |
| Krummholz | `krummholz` (clumps of 1-2 block spruce bushes, 2 placements a chunk), `krummholz_ns` (Nature's Spirit firs) | fade_in `[-96, -70]`, treeline `[-44, -22]`, shift 30 / 30 / 15 / 12, `min_shelter 0.05` (sheltered spots), `wind_thinning 0.6`, `max_slope 0.6`, `faces [open, ledge]`, `avoid_talus [fresh, rock]`, `snow false`, rain, `max_temperature 0.6` |
| Belt ground, by biome group (Still Life's own disks, step `underground_ores`) | tundra (`alpine_tundra`, `boreal_alpine_tundra`, `snowy_boreal_alpine_tundra`): Still Life's `disk_coarse_dirt_tundra`, `disk_gravel_tundra`; heath (`alpine_heathlands`, `alpine_plains`): `forest/coarse_dirt_patches` (0.3 of its count), `disk_gravel_tundra`, moss ground (`belt_moss_ground`: Still Life's `moss_patch_forested` without its carpet vegetation, radius 2-6, 1 in 4 chunks, sheltered wet hollows); forest highlands: `forest/podzol_patches` (0.25 of its count), `disk_gravel_tundra`; dry highlands: `disk_gravel_tundra` | Still Life's own counts and noise counts; tundra/heath fade_in `[-80, -56]`, treeline `[-24, -8]`; forest/dry only on flanks: `min_slope 0.3`, fade_in `[-56, -36]`, treeline `[-18, -6]`; gravel only on exposed ribs and steep ground (`max_shelter -0.15`, `min_wind 0`, `min_slope 0.4`); `snow false` |
| Belt plants, by biome group (Still Life's own features, `vegetal_decoration`) | tundra: `berry_bushes`, `azure_bluet_alpine`, `bushes_common`, `groups/boreal_shrubs` (sheltered); heath: `azure_bluet_alpine`, `berry_bushes`, `groups/heathlands_shrubs` (sheltered), `allium_alpine`; dry: `dry_grass_normal` | Still Life's own counts; fade_in `[-80, -56]`, treeline `[-30, -12]`, `snow false`, `max_slope 0.8`, `faces [open, ledge]`; shrub groups `min_shelter 0.1-0.15` |
| Alpine flowers | `alpine_flowers`, `alpine_flowers_ns` | d `-80..-12`, `max_slope 0.45`, lean south |
| Old talus and toes | `talus_pioneers` / `talus_pioneers_toe`: `pioneer_bush`, `pioneer_spruce` (they root in a spot of coarse dirt, so they can stand on fines and blocks), else fern / grass on soil | `talus [old, coarse, fan]`, `min_talus_position 0.55` (1 a chunk) / `0.8` (2 a chunk), `snow false`, `max_snow_line -6`, `faces [open, ledge]` |
| Ledges in cliff bands | `ledge_turf` (the bench's top rock or gravel becomes moss or grass), `ledge_moss_dark` (dark rock: more of the bench's top as moss block), then `ledge_plants` (grass, fern), `ledge_shrubs` (spruce bushes) | `faces [ledge]`, `min_slope 0.3`, `max_snow_line 0`, `snow false`, cold / temperate / humid |
| Meadows (patch_terrain) | Still Life's grass, fern and flower patches | `wind_thinning 0.3-0.35`, grass also `ridge_thinning 0.25` |
| Calcite disks (patch_terrain) | Still Life's `pf_terrain/calcite_mountains` (calcite on rock beside snow blocks) | `requires_option "!mountain_snow"`: with the bridge's snow model and strata it no longer runs (it wrote into neighbouring chunks, so two worlds of one seed differed) |
| Snowy spruces (patch_terrain) | groups picking Still Life's snowy spruces / bushes | the group `snow true`; a plain twin `<group>_plain` `snow false` (with `mountain_snow` only) |

Only vanilla blocks and Still Life's own features are used. The Nature's Spirit variants load only with that mod, and
their vanilla twins then skip themselves (`skip_if_loaded`). Nothing is placed on river beds, banks or valley floors.
