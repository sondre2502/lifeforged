# How Lifeforged works

What each system does, why it is needed, and which class does it. Players only need the [guide](guide.md); terrain data for
datapacks has [its own page](datapacks.md). Classes are in `common/src/main/java/stilllife/ftfbridge`; FTF is FreeTerraForged.

- [Basics](#basics)
- [Adapting Still Life](#adapting-still-life)
- [Climate translation](#climate-translation)
- [Latitude and biome sets](#latitude-and-biome-sets)
- [Coasts](#coasts)
- [Wetlands](#wetlands)
- [Mountain bands and the snow line](#mountain-bands-and-the-snow-line)
- [Snow](#snow)
- [Ground cover and rock](#ground-cover-and-rock)
- [Shores, rivers and forests](#shores-rivers-and-forests)
- [Cave floors](#cave-floors)
- [Notes on FreeTerraForged](#notes-on-freeterraforged)

## Basics

**One code base, two loaders.** Everything is in `common/`. `neoforge/` and `fabric/` hold one entry point each: it hands
over the config folder (`Platform`), registers the wetland pools feature, the `surface_layer` and `terrain` surface
conditions and the `terrain` placement filter, adds the features to their biomes (NeoForge: `biome_modifier` files;
Fabric: `BiomeModifications`) and opens and closes the world's settings.

**Settings are saved per world** (`WorldLock`, `<world>/stilllife_ftf_bridge.json`), because a world whose settings change
halfway generates chunks that don't match. Its `format` number tells which rules the world uses. Format 23 is current.
Older formats keep their rules: 22 (6.1.1) checks structures with exact terrain heights, 21 (6.1.0) also strongholds, both
slower; 20 (6.0.1-6.0.3) has the old wetland rule. Worlds older than that are read as new ones, with a warning, and their
old file is kept as `stilllife_ftf_bridge.json.old`.

**Hooks into FTF.** The essential members are checked at start-up (`FtfCompat`), with a readable message when one is
missing. Every other hook is optional (`require = 0`): if FTF changes that code, the feature switches itself off.

**Generation order.** Results must not depend on which chunk comes first, so decisions are made from the seed, the position
and FTF's terrain model, not from neighbouring chunks' blocks. Heights come from FTF's eroded height model
(`filteredChunkCache`), never from `ctx.lookup`, which answers differently once a region is cached.

## Adapting Still Life

*Package `slpatch`, `mixin/MultiPackResourceManagerMixin`.*

Still Life 0.3 is made for Lithosphere's terrain and for Minecraft 1.21.5. When the game puts its data packs together,
Lifeforged changes Still Life's files in memory; the jar on disk stays as it is, and nothing of Still Life's is in this
repository. An unknown Still Life version stops the world from loading, with a message. The changes:

- Lithosphere's terrain functions and carvers are hidden, and the noise router is Minecraft's own again: FTF makes the
  terrain. Deep Dark stays underground.
- What 1.21.1 reads differently from 1.21.5 is converted (carvers, music, wolf variants).
- **Ground** (`SurfaceEdits`): granite and diorite only where rock is exposed, snow patches also on rock, salt lakes, aspen
  swamps and river beds at any height instead of only at sea level, river beds by water depth.
- **Trees and plants** (`TerrainEdits`): Still Life's features get the [terrain filter](datapacks.md), so trees stay off
  cliffs and fresh scree and end in a ragged treeline. The hidden obsidian monoliths are left out.
- **Tags** (`TagEdits`): the 61 American biomes, which Still Life ships almost untagged, get the tags of their closest
  tagged relative, so villages, temples and animal variants appear there.

`still-life-patch/*.py` makes the same changes to a jar and is the reference: after changing either side,
`tools/CheckStillLifePatch.java` compares them file by file. Still Life Naturalized carries its own copy of the ground rules,
so its FTF build has to be made again when those change.

## Climate translation

*`StillLifeClimateBridge`, `mixin/SamplerDecorationMixin`.*

Still Life's biome table is thousands of boxes in six climate numbers. It was written for Lithosphere, whose terrain
makes those numbers in its own way. FTF makes them differently, so without Lifeforged beaches end up inland and mountain
biomes in valleys. Lifeforged hooks the point where FTF hands a climate point to the biome lookup
(`WorldgenPlans.SamplerDecoration.sample`) and rewrites it from FTF's terrain cell:

- **Continentalness**: from the distance to the coast (`Cell.controlPoint`), mapped so that 50, 110, ... 1380 blocks inland
  have the values Lithosphere has there.
- **Height**: FTF's land heights are measured once per world and mapped by percentile onto Lithosphere's (`Y_LITHO`), so
  "the highest 5% of land" means the same in both. Saved with the world (`heights`, `coast_edge`).
- **Weirdness**: from the mapped height, so valleys, slopes and peaks get Still Life's bands.
- **Erosion**: the biome set (-0.5 American, +0.5 Afro-Eurasian) plus Still Life's offset for lowland, highland or wetland.
- **Depth**: the share of the column below the surface, read as the same share of a Lithosphere column, so cave biomes keep
  their order from the surface to bedrock.
- **Temperature**: see [latitude](#latitude-and-biome-sets). **Humidity**: FTF's, see [coasts](#coasts).

![climate coast](images/climate-coast.png)
*One colour per biome, yellow = beach. Left and middle: Lifeforged with `latitude=ftf` and `still_life`; right: off.*

## Latitude and biome sets

*`latitude`, `pole_distance`, `american_share`, `biome_sets`, `biome_set_region_size`. `Landmasses`.*

`latitude=still_life` gives one equator, colder towards the poles, with a slow regional variation. `ftf` keeps FTF's own
temperature, whatever type the preset uses.

Still Life has two complete biome sets. `biome_sets` lays them out:
- `continents`: one per landmass. FTF joins neighbouring continent cells with land bridges
  (`UpliftContinentGenerator.isBridged`); all cells joined that way share a set. A landmass of more than 64 cells is split
  into blocks of 4 x 4 cells.
- `cells`: one per FTF continent cell.
- `regions`: irregular regions, `biome_set_region_size` percent of an average continent's land each.
- `halves`: American west of a wandering line, Afro-Eurasian east of it.

In `regions` and `halves`, `american_share` is met on each continent. Where two sets meet on land, the set is read at a
point moved by a smooth warp of up to about 384 blocks, so the border is ragged instead of a straight line.

![biome set modes](images/biome-set-modes.png)
*One continent: `continents`, `regions`, `halves` (orange American, green Afro-Eurasian, grey in both).*

## Coasts

**Beaches** (`beach_max_height`, `beach_shallows`). Mapping heights by percentile puts much of FTF's taller coast into
Still Life's beach band. Coast higher than `beach_max_height` takes the band above it instead, and sea up to
`beach_shallows` deep becomes beach, as in Still Life's own worlds.

![beaches map](images/beaches-map.png)
*Beach biomes along 5 km of coast, without and with the limit.*

**Coast-only biomes** (`coastal_biomes`, `CoastalBiomes`). Still Life's coastal rainforest, pine woods and others need a
band that low FTF coasts never reach. Coastal land past the beach takes that band where it gives a coast-only biome.

**Coastal moisture** (`coastal_moisture_reach`, `CoastalMoisture`). FTF's *Coastal Moisture Boost* depends on height, not on
the sea, so it wets all low land. Lifeforged takes the boost out and puts it back by distance from the sea: in full at the
shore, none beyond `coastal_moisture_reach`. The snow model also reads humidity without FTF's rain shadow, which would dry
out every summit. FTF's formula is compared with Lifeforged's copy when a world is built; if they differ, FTF's humidity is
used as it is and the log says so.

**Coastal cliffs** (`uplift_smoothing`, `UpliftSmoothing`). `UpliftContinentGenerator.apply` cuts raised land to nearly sea
level inside a band along every coast (`customPeak < 0.05`), which leaves a cliff where high land meets the
band (still so in 1.0.0054). Lifeforged lets the land climb back over `uplift_smoothing` blocks instead.

![uplift cliff profile](images/uplift-cliff-profile.png)
*Height across the cliff, without and with smoothing.*

## Wetlands

*`wetlands`, `Wetness`.* Still Life's wetlands sit in one erosion band. Each column gets a score from its strongest water
source: river floodplain (`Cell.alluvialWetland`), river valley floor and delta islands (`Cell.riverMask`), or low ground
between landforms (`Cell.terrainProminence`, which leaves FTF's uplift out). Dry air lowers the score, so floodplains can be
wet in any climate and basins only in humid ones. Above the threshold, and where the ground 8 blocks around is level, the
column gets the wetland band whatever its height, up to the alpine band. Away from river mouths wetlands stay 110 blocks
inland. On a humid 3 x 3 km test area this took wetlands from 36% to 7% of dry land, and their share on steep ground from
65% to 19%.

![wetlands before and after](images/wetlands-6.1.png)
*3 x 3 km of a humid coast. Left 6.0.3, right 6.1.0. Green = wetland biomes, blue = water.*

Water counts at its surface when the ground is checked, so marsh reaches the banks of rivers and delta channels. Floodplains
and delta islands also get reeds, grass and ferns (`floodplain_reeds`, `floodplain_plants`), and steep-slope painters such as
Still Life's `stone_cliff` stay off low river banks (`Wetness.softBank`).

![wetlands on a delta](images/wetlands-delta.png)
*A river delta, 768 x 768 blocks.*

**Aspen swamps and salt lakes** (`aspen_swamps`, `salt_lakes`) need the wetland band with *dry* air. On American landmasses,
flat low ground whose climate lies in one of their boxes (`ASPEN_SWAMP`, `SALT_LAKE`) gets it in patches. Salt lakes need
flatter ground (2 blocks over 32), because their water lies in sheets. FTF's own lakes in a salt lake climate, and the low
ground within 12 blocks of them, are salt lakes as well. FTF gives all lake water a river biome; that is undone for them
(`TerrainBiomeRoleSelectionMixin`).

**Pools** (`wetland_pools`, `salt_lake_water`, `WetlandPoolsFeature`). Still Life floods its wetlands only at sea level.
Lifeforged places water in the top ground block at any height, only where the ground around holds it: pools 1-2 blocks deep
with a muddy rim in swamps, more of them on floodplains, and one block of water over calcite with round islands on salt
lakes. On stepped salt lake ground the water comes as small round pools.

![wetland pools](images/wetland-pools.png)
*256 x 256 blocks of a bayou, ground under trees. Left without, right with pools.*

**FTF's wetland water** keeps Still Life's biome (`TerrainBiomeRoleSelectionMixin`, tag `wetland_biomes`): FTF's own test
does not know muskegs, flooded prairie or salt lakes as wetlands and would replace them.

> **Streams Reflowing** restyles other mods' water by default and removes these pools. Set `allWaterBanks=0` in
> `config/streamsreflowing.properties`.

## Mountain bands and the snow line

*`snow_line_equator`, `snow_line_tundra`, `peak_line_variation`, `mountain_cooling`. `StillLifeClimateBridge.snowLine`,
`bandLine`, `bandHeight`; `AlpineCooling`, `ValleyFloor`.*

- **The curve.** Each column's snow line comes from the temperature at sea level there: `snow_line_tundra` at Still Life
  temperature -0.56 (the warm edge of the tundra), rising to `snow_line_equator` at 1, and falling to the sea at -0.8, where
  Still Life's arctic begins. With `latitude=ftf` FTF's altitude cooling is taken out first (`ftfSeaTemperature`).
- **`auto` and the vertical scale.** The world's mountains are measured once (97th to 99.5th percentile of land) against a
  reference preset. `auto` lines are sea level + 587 and + 187 blocks times that scale, and every distance from the line is
  divided by it. Saved with the world, so it never shifts.
- **Bands.** Snowy or bare peaks start where the snow zone covers about 70% of the ground, the alpine band lies under them,
  highlands under that. Below Still Life height 140 nothing moves.
- **Wander** (`peak_line_variation`). The line moves up and down across a range, lower in gullies, higher on ridges.
- **Cooling** (`mountain_cooling`). Warm, dry mountains would have desert scrub right under the snow. Under a snow cap the
  alpine band is looked up at a lower temperature, but only where that gives a cold alpine biome (tag `cold_alpine`).

`snowLineDistance` is the distance from the curve; the snow uses it. `capLineDistance` is moved by the climate's snowiness;
the treeline and alpine ground use it. Gentle lowland counts 80 blocks lower there, so valley floors are never thinned.

![snow line](images/snow-line.png)
*A mountainside. Left: a level snow line; right: with the wander.*

## Snow

*`mountain_snow`, `natural_snow_layers`. `SnowModel`, `SnowField`, `MountainSnow`, `NaturalSnow`, `SnowCaps`,
`mixin/ScreeFeatureMixin`, `mixin/DecorateSnowFeatureMixin`.*

FTF's erosion decorator turns Still Life's snow into stone, tuff and moss; Lifeforged keeps it off snow except on cliffs.
Then one model decides, per column, whether snow lies there and how deep:

- **Shelter** (0..1): gullies, hollows, lee and shaded slopes hold snow; ribs, windward crests and sunny faces lose it. Wind
  and sun follow the latitude.
- **Coverage**: the share of ground holding snow. None 170 blocks below the line, about 35% at it, about 75% at 100 above,
  95% high up. The line is higher in dry and lower in wet climates. Below the line only real mountain ground gets snow.
- **Gentle ground** near sea level gets none, except big soft patches just before Still Life's arctic (`polarLine`).
- A column holds snow when its shelter is at least 1 - coverage. Depth grows inwards from a patch's edge.

`MountainSnow.chunk` then lays or bares snow ground after FTF's erosion pass. Stepped slopes are decided as a whole, so a
staircase is one snowfield or rock, not stripes. `NaturalSnow` sets the layers from the real ground and keeps snow on
leaves only inside snowfields. Still Life's arctic and frozen biomes (tag `keeps_own_surface`), seas, beaches, rivers and
ice formations are left alone. With `mountain_snow=false` the lowest 24 blocks of a snowy cap are patchy.

With the preset's Erosion Decorator off, `mountain_snow` runs in the snow layer pass instead (needs `natural_snow_layers`
and the Smooth Layer Decorator), and `ground_cover` and `shores` do nothing.

## Ground cover and rock

*`ground_cover`. `GroundCover`, `TalusField`, `Provinces`.* FTF uses one mix of tuff, andesite and moss for all steep ground.
Lifeforged keeps FTF's rule for bare rock and treats scree as a deposit: the fall line is traced uphill to the nearest rock
face, and gravel, broken rock and blocks are sorted along the way down, with moss and soil taking the toe back in wet
climates. High bare ground gets fields of frost scree. Steep ground with no face above gets thin rocky soil. Sand appears
only where the ground is sand already, and river banks are left alone.

The land is divided into rock provinces some 600-900 blocks across. Each has its own amount of debris, how fast plants
return, and a place on a dark-to-pale ladder that varies over a few kilometres.

*`rock_strata`. `Strata`, `DeepRock`, `mixin/ChunkStatusTasksMixin`.* Each province is a stack of rock units with contacts
relative to the regional ground level, flat, dipping or folded, so mountains change rock with height. `bedded` shows them on
bare rock; `deep` also replaces plain stone through the body of the land, at the start of a chunk's LIGHT step, when ores,
caves and structures are done. `deep` costs about 5-17% more generation time.

| Suite | Main | Grain | Beds | Markers | Style |
|---|---|---|---|---|---|
| `dark` | tuff | stone | stone | deepslate | weakly bedded |
| `grey` | stone | andesite | andesite | tuff | weakly bedded |
| `granitic` | stone | andesite | andesite | granite (dykes) | massive |
| `andesitic` | andesite | stone | stone | tuff | massive |
| `dolomite` | andesite | stone | tuff | diorite | bedded |
| `limestone` | diorite, or Create's limestone | calcite | calcite | andesite | bedded |
| `kaolin_buff` (Nature's Spirit, dry land) | light grey kaolin | light grey kaolin | grey kaolin | white kaolin | bedded |
| `kaolin_ochre` (Nature's Spirit, dry land) | kaolin | orange kaolin | orange kaolin | brown kaolin | bedded |

**Painted country** (`PaintedCountry`, tag `painted_country`): provinces whose climate and biome set are those of Still Life's
painted deserts are terracotta (`painted`), in coloured beds that sag, swell and pinch out but line up from hill to hill. At the end of the
surface step the bands replace the rock Still Life lays under the ground there, and steep faces lose their cover of sand.

![painted desert](images/painted-desert.png)
*A mountain in a painted desert, seen from the south and cut open at the front. Left without, right with the bands.*

Slate-like deepslate, flood basalt and, with Nature's Spirit, travertine and chert occur as further units of the stacks.

## Shores, rivers and forests

**Shores** (`shores`, `Shores`), at the end of FTF's erosion pass: gravel and broken rock below steep coasts, mud and clay in
warm, wet, shallow sea, and on lakes gravel, mud and clay shores with reeds and lily pads. This pass runs while the surface
is built, when only the chunks next door have biomes, so it must not look further than 12 blocks.

**Rivers.** Lifeforged writes no blocks on river banks. It places a few plants there (willows, birches, sugar cane, grass and
ferns), unless Still Life Naturalized is installed.

**Forests** (`forest_variety`, `Clearings`). Still Life's trees skip a tenth of the land, in ragged clearings mostly about 40
blocks across. The treeline and the plants above it: [`datapacks.md`](datapacks.md#lifeforgeds-own-mountain-plants).

## Cave floors

*`cave_floor_guard`. `CaveFloorGuard`, `SurfaceLayer`, `mixin/FastStrataSequenceRuleMixin`.*

FTF gives only part of the underground cave biomes; other caves keep the biome above them. Still Life's surface rules don't
check for that, so caves under snowy peaks had snow floors and caves under deserts sand. Once per world Lifeforged rewrites
the surface rule FTF builds, so rules for surface biomes apply only in the column's **surface layer**: the run of solid
blocks that reaches up to open air or standing water. Datapacks can use the same condition,
`stilllife_ftf_bridge:surface_layer`. `vanilla` uses Minecraft's `above_preliminary_surface` instead, which misses small
pockets near the surface; `off` leaves Still Life's rules alone.

![cave floors](images/cave-floors.png)
*A snowy peak and a desert in cross-section (dark = cave air). Left of each pair: off; right: `exact`.*

## Notes on FreeTerraForged

What Lifeforged relies on or works around, as of 1.0.0054. Read from FTF's source; numbers without a class are measured.

- **Rivers and lakes** come from a drainage network (`cell/rivermap/voronoi`), with meanders, deltas, braided floodplains,
  oxbow lakes and lake islands. `TerrainType.LAKE` is real lakes. `TerrainType.WETLAND` is only the back swamps of a
  floodplain, slightly above the river's water.
- **`Cell.alluvialWetland`** (0..1) covers a floodplain's whole valley floor and raises FTF's humidity there.
  **`Cell.terrainProminence`** is a landform's own height, without uplift and before rivers.
- **Uplift** is a smooth curve, a share of the height from the sea to the top of the world.
- **Water columns round up**: a bed less than a whole block under the water surface is dry, so rivers and lakes have dry
  strips exactly at water level.
- **The erosion decorator** runs while the surface is built, when only the chunks next door have biomes.
- **Cave biomes** are laid out in square cells of `undergroundBiomeSize`; only `undergroundBiomeCoverage` of the cells get
  one, and none do near the surface.
