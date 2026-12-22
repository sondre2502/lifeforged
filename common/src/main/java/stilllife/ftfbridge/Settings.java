package stilllife.ftfbridge;

/**
 * Settings a world is generated with. Saved per world in stilllife_ftf_bridge.json, so editing the
 * properties file never changes chunks of an existing world.
 *
 * @param stillLifeLatitude   true = Still Life's latitude temperature, false = FreeTerraForged's temperature
 * @param poleDistance        blocks from the equator to the coldest band (still_life latitude only)
 * @param americanShare       share of FTF continents that get Still Life's American biome set
 * @param humidSwamps         format 20 worlds: very humid, low land gets Still Life's wetland climate
 * @param swampHumidity       format 20 worlds: FTF humidity (-1..1) from which it does
 * @param swampMaxHeight      format 20 worlds: highest such ground, on Lithosphere's height scale (sea = 63)
 * @param aspenSwamps         Still Life aspen swamps on cool, fairly dry lowland (American continents): 0 = none, 1 = about
 *                            a quarter of that land, up to 2
 * @param saltLakes           Still Life salt lakes on warm-to-hot dry lowland far inland (American continents), same scale
 * @param wetlandPools        shallow pools of standing water in Still Life's swamps, marshes, bogs and other wetlands at any
 *                            height (Still Life only floods them at sea level, where Lithosphere's terrain puts them)
 * @param upliftSmoothing     blocks over which continental uplift climbs back from FTF's coastal band (instead of a cliff); 0 = FTF's cliff
 * @param beachMaxHeight      coastal land more than this many blocks above the sea is never a beach biome; 0 = no limit
 * @param beachShallows       sea up to this many blocks deep (not deep ocean) gets beach biomes; 0 = ocean biomes everywhere
 * @param saltLakeWater       share of a salt lake's flat ground covered by one block of water over calcite (wetland_pools only)
 * @param peakLineVariation   blocks by which the height where the high-mountain biome bands start (alpine, then snowy peaks)
 *                            wanders: up and down across a range, lower in gullies, higher on ridges; 0 = a level line
 * @param biomeSets           how Still Life's two biome sets are laid out: "continents" (one per landmass: FTF continents
 *                            joined by continent bridges count as one), "cells" (one per FTF continent cell),
 *                            "regions" (regions of biomeSetRegionSize, several per continent) or "halves" (each continent
 *                            American in the west, Afro-Eurasian in the east)
 * @param biomeSetRegionSize  regions mode: size of one region, in percent of the land of an average FTF continent
 * @param caveFloorGuard      where Still Life's ground blocks (snow blocks, sand, mud ...) may go, for caves FreeTerraForged
 *                            leaves in a surface biome: "exact" (only ground open to the sky or under standing water),
 *                            "vanilla" (Minecraft's above_preliminary_surface check: misses pockets near the surface) or
 *                            "off" (Still Life's own rules: cave floors get them too)
 * @param mountainCooling     latitude=still_life: how much cooler (Still Life temperature) the climate is for choosing the
 *                            biome of the alpine band, under a snow cap and only into a cold alpine biome (tag
 *                            stilllife_ftf_bridge:cold_alpine); 0 = Still Life's own biomes
 * @param naturalSnowLayers   with FTF's smooth snow layers on: the bridge sets each spot's snow depth from the real ground
 *                            (drifts against steps and in hollows, thin on ridges and steep slopes, none on cliffs)
 * @param mountainSnow        snow ground shaped by wind (by latitude), sun (south faces bare higher) and gullies / hollows
 *                            (couloirs and late patches below the snow line), more or less by the biome's climate
 * @param forestVariety       natural clearings in forests
 * @param shores              rocky shores, mud flats, lake shores with reeds and lily pads, dune grass
 * @param groundCover         the bridge picks FTF's scree, talus and thin-soil blocks to suit the climate, and lays
 *                            rockfall gravel and boulders at the foot of cliffs, instead of FTF's one generic mix
 * @param rockStrata          ground_cover only: what bare rock is made of: "off" (the stone the world has), "bedded" (the
 *                            rock of the column's rock province, in beds, where rock is bare) or "deep" (the same rock
 *                            through the body of the land too)
 * @param snowLineEquator     the snow line at the equator, in blocks (Y). With snowLineTundra it gives each place its snow
 *                            line from the temperature there: linear from the warm edge of the tundra (temperature -0.56)
 *                            to the equator (1), then falling to the sea at the cold edge of the tundra (-0.8). The
 *                            mountain biome bands are placed under it (highlands stretched, alpine band under the line,
 *                            snowy or bare peaks above)
 * @param snowLineTundra      the snow line at the warm edge of the tundra, in blocks (Y)
 *                            (both: AUTO = worked out from the world's measured land heights when the world is created)
 * @param coastalMoistureReach blocks from the sea over which FreeTerraForged's Coastal Moisture Boost fades out
 *                            (CoastalMoisture); 0 = FTF's own boost, which wets all low land at any distance
 * @param coastalBiomes       low coastal land past the beach gets Still Life's coast-only biomes (CoastalBiomes)
 * @param wetlands            how common wetlands are (Wetness): 0 = only where FTF marks one, 1 = default, up to 2;
 *                            OLD_WETLANDS = the rules of format 20 worlds (humidSwamps, swampHumidity, swampMaxHeight)
 */
record Settings(
   boolean stillLifeLatitude,
   double poleDistance,
   double americanShare,
   boolean humidSwamps,
   double swampHumidity,
   double swampMaxHeight,
   double aspenSwamps,
   double saltLakes,
   boolean wetlandPools,
   double upliftSmoothing,
   double beachMaxHeight,
   double beachShallows,
   double saltLakeWater,
   double peakLineVariation,
   String biomeSets,
   double biomeSetRegionSize,
   String caveFloorGuard,
   double mountainCooling,
   boolean naturalSnowLayers,
   boolean groundCover,
   boolean mountainSnow,
   boolean shores,
   boolean forestVariety,
   String rockStrata,
   double snowLineEquator,
   double snowLineTundra,
   double coastalMoistureReach,
   boolean coastalBiomes,
   double wetlands
) {
   /** snow_line_equator / snow_line_tundra "auto": resolved from the world's measured land heights. */
   static final double AUTO = -1.0;
   /** `wetlands` of format 20 worlds: humid_swamps and swamp_max_height place their wetlands. */
   static final double OLD_WETLANDS = -1.0;

   /** One set per landmass: FTF continent cells joined by FTF's continent bridges share one set. */
   static final String SETS_CONTINENTS = "continents";
   /** One set per FTF continent cell, even where bridges join cells into one landmass. */
   static final String SETS_CELLS = "cells";
   static final String SETS_REGIONS = "regions";
   static final String SETS_HALVES = "halves";
   static final String GUARD_EXACT = "exact";
   static final String GUARD_VANILLA = "vanilla";
   static final String GUARD_OFF = "off";
   static final String STRATA_OFF = "off";
   static final String STRATA_BEDDED = "bedded";
   /** bedded, plus the regional rock through the whole body of the land (DeepRock). */
   static final String STRATA_DEEP = "deep";

   /** A rock_strata value as written in a file: off, bedded or deep (6.0.0's "regional": bedded; anything else: off). */
   static String rockStrataMode(String value) {
      if (value == null) {
         return STRATA_OFF;
      }
      String v = value.trim().toLowerCase(java.util.Locale.ROOT);
      return v.equals("regional") ? STRATA_BEDDED : v.equals(STRATA_BEDDED) || v.equals(STRATA_DEEP) ? v : STRATA_OFF;
   }

   /** A cave_floor_guard value as written in a file: exact, vanilla or off (true = exact, false = off; anything else: exact). */
   static String caveFloorGuardMode(String value) {
      if (value == null) {
         return GUARD_EXACT;
      }
      String v = value.trim().toLowerCase(java.util.Locale.ROOT);
      return v.equals(GUARD_VANILLA) ? GUARD_VANILLA : v.equals(GUARD_OFF) || v.equals("false") ? GUARD_OFF : GUARD_EXACT;
   }

   /** A biome_sets value as written in a file: continents, cells, regions or halves (anything else: continents). */
   static String biomeSetsMode(String value) {
      if (value == null) {
         return SETS_CONTINENTS;
      }
      String v = value.trim().toLowerCase(java.util.Locale.ROOT);
      return v.equals(SETS_REGIONS) || v.equals(SETS_HALVES) || v.equals(SETS_CELLS) ? v : SETS_CONTINENTS;
   }

   /** Options that became fixed behaviour or were removed (6.1), with the value they are fixed at. */
   private static final java.util.Map<String, String> REMOVED = java.util.Map.ofEntries(
      java.util.Map.entry("snow_caps", "true"), java.util.Map.entry("snow_cliff_steepness", "0"), java.util.Map.entry("snow_cap_fade", "24"),
      java.util.Map.entry("keep_wetland_biomes", "true"), java.util.Map.entry("column_depth", "true"),
      java.util.Map.entry("salt_lake_max_relief", "2"), java.util.Map.entry("salt_lake_slope_pools", "true"),
      java.util.Map.entry("biome_set_blend", "384"), java.util.Map.entry("pale_garden", "0"), java.util.Map.entry("dappled_forest", "0"),
      java.util.Map.entry("sulfur_caves", "0")
   );

   /** The removed options a file sets to something else than their fixed value, as "key=value, ...", or "". */
   static String removed(java.util.function.UnaryOperator<String> file) {
      StringBuilder out = new StringBuilder();
      for (String key : new java.util.TreeSet<>(REMOVED.keySet())) {
         String v = file.apply(key);
         if (v != null && !v.trim().replaceFirst("\\.0$", "").equalsIgnoreCase(REMOVED.get(key))) {
            out.append(out.isEmpty() ? "" : ", ").append(key).append('=').append(v.trim());
         }
      }
      return out.toString();
   }

   /** Defaults for a fresh properties file. */
   static final Settings DEFAULT = new Settings(
      true, 50000.0, 0.5, true, 0.7, 80.0, 1.0, 1.0, true, 1600.0, 8.0, 4.0, 0.35, 40.0, SETS_CONTINENTS, 25.0, GUARD_EXACT, 0.25,
      true, true, true, true, true, STRATA_DEEP, AUTO, AUTO, 700.0, true, 1.0
   );
}
