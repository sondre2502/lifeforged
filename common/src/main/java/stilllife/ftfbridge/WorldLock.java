package stilllife.ftfbridge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** The settings a world was created with, saved next to its level.dat. */
final class WorldLock {
   static final String FILE_NAME = "stilllife_ftf_bridge.json";
   private static final int FORMAT = 22;
   /** The oldest format whose worlds keep their rules (Lifeforged 6.0.1). */
   private static final int OLDEST_FORMAT = 20;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static volatile WorldLock.Lock current;

   private WorldLock() {
   }

   static WorldLock.Lock current() {
      return current;
   }

   /** Settings of the running world, or of the properties file when no world is running (world-creation preview). */
   static Settings activeSettings() {
      WorldLock.Lock lock = current;
      return lock != null ? lock.settings : BridgeConfig.settings();
   }

   static void open(MinecraftServer server) {
      Path file = server.getWorldPath(LevelResource.ROOT).resolve(FILE_NAME).normalize();
      WorldLock.Lock lock;
      if (Files.exists(file)) {
         try {
            JsonObject o = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
            int saved = o.has("format") ? o.get("format").getAsInt() : 1;
            // worlds made before 6.0.1 are read as new ones: their terrain and biomes come from code that is gone (and
            // FreeTerraForged's own terrain has changed since), so their new chunks don't match the old ones either way
            boolean outdated = saved < OLDEST_FORMAT;
            int format = outdated ? FORMAT : saved;
            Settings d = Settings.DEFAULT;
            Settings s = new Settings(
               "still_life".equals(o.get("latitude").getAsString()),
               o.get("pole_distance").getAsDouble(),
               o.get("american_share").getAsDouble(),
               bool(o, "humid_swamps", d.humidSwamps()),
               num(o, "swamp_humidity", d.swampHumidity()),
               num(o, "swamp_max_height", d.swampMaxHeight()),
               num(o, "aspen_swamps", d.aspenSwamps()),
               num(o, "salt_lakes", d.saltLakes()),
               bool(o, "wetland_pools", d.wetlandPools()),
               num(o, "uplift_smoothing", d.upliftSmoothing()),
               num(o, "beach_max_height", d.beachMaxHeight()),
               num(o, "beach_shallows", d.beachShallows()),
               num(o, "salt_lake_water", d.saltLakeWater()),
               num(o, "peak_line_variation", d.peakLineVariation()),
               Settings.biomeSetsMode(text(o, "biome_sets", d.biomeSets())),
               num(o, "biome_set_region_size", d.biomeSetRegionSize()),
               Settings.caveFloorGuardMode(text(o, "cave_floor_guard", d.caveFloorGuard())),
               num(o, "mountain_cooling", d.mountainCooling()),
               bool(o, "natural_snow_layers", d.naturalSnowLayers()),
               bool(o, "ground_cover", d.groundCover()),
               bool(o, "mountain_snow", d.mountainSnow()),
               bool(o, "shores", d.shores()),
               bool(o, "forest_variety", d.forestVariety()),
               Settings.rockStrataMode(text(o, "rock_strata", d.rockStrata())),
               num(o, "snow_line_equator", d.snowLineEquator()),
               num(o, "snow_line_tundra", d.snowLineTundra()),
               num(o, "coastal_moisture_reach", d.coastalMoistureReach()),
               bool(o, "coastal_biomes", d.coastalBiomes()),
               // wetlands by water source came with format 21; format 20 worlds keep humid_swamps
               format < 21 ? Settings.OLD_WETLANDS : num(o, "wetlands", bool(o, "humid_swamps", true) ? d.wetlands() : 0.0)
            );
            lock = new WorldLock.Lock(file, s, doubles(o, "heights"), doubles(o, "coast_edge"), o.has("terrain") ? o.get("terrain").getAsString() : null, format);
            lock.landArea = num(o, "continent_land_area", 0.0);
            // the vertical scale of the snow zone and bands, worked out once from the measured heights
            lock.snowScale = num(o, "snow_scale", Double.NaN);
            String gone = Settings.removed(key -> o.has(key) ? o.get(key).getAsString() : null);
            if (!gone.isEmpty()) {
               StillLifeFtfBridge.LOG.warn("[{}] this world was made with options that no longer exist: {}. Its new chunks use the fixed behaviour.",
                  StillLifeFtfBridge.MOD_ID, gone);
            }
            if (outdated) {
               Path old = file.resolveSibling(FILE_NAME + ".old");
               Files.copy(file, old, StandardCopyOption.REPLACE_EXISTING);
               save(lock);
               StillLifeFtfBridge.LOG.warn(
                  "[{}] this world was made with Lifeforged 6.0.0 or older, which this version no longer supports: new chunks are generated"
                     + " as in a new world and will not match the old ones. Its old settings are kept in {}.",
                  StillLifeFtfBridge.MOD_ID, old.getFileName()
               );
            }
            StillLifeFtfBridge.LOG.info("[{}] using this world's saved settings: {}", StillLifeFtfBridge.MOD_ID, s);
         } catch (Exception e) {
            throw new IllegalStateException(
               "[" + StillLifeFtfBridge.MOD_ID + "] " + file + " is unreadable. Fix it, or delete it to re-apply the current config (new chunks may then not match old ones).",
               e
            );
         }
      } else {
         lock = new WorldLock.Lock(file, BridgeConfig.settings(), null, null, null, FORMAT);
         save(lock);
         StillLifeFtfBridge.LOG.info("[{}] saved settings for this world: {}", StillLifeFtfBridge.MOD_ID, lock.settings);
      }

      current = lock;
   }

   static void close() {
      current = null;
   }

   /** The measured land area of an average FTF continent (blocks squared), kept so regions keep their size in this world. */
   static synchronized void storeLandArea(WorldLock.Lock lock, double area) {
      lock.landArea = area;
      save(lock);
   }

   /** The snow lines and vertical scale this world resolved to (saved, so the world never shifts). */
   static synchronized void storeSnowScale(WorldLock.Lock lock, double equator, double tundra, double scale) {
      lock.snowEquator = equator;
      lock.snowTundra = tundra;
      lock.snowScale = scale;
      save(lock);
   }

   static synchronized void storeSurvey(WorldLock.Lock lock, StillLifeClimateBridge.Survey s, String terrain) {
      lock.heights = s.heights();
      lock.edge = s.edge();
      lock.terrain = terrain;
      save(lock);
   }

   private static synchronized void save(WorldLock.Lock lock) {
      Settings s = lock.settings;
      JsonObject o = new JsonObject();
      o.addProperty("format", lock.format);
      o.addProperty("latitude", s.stillLifeLatitude() ? "still_life" : "ftf");
      o.addProperty("pole_distance", s.poleDistance());
      o.addProperty("american_share", s.americanShare());
      if (lock.format < 21) {
         o.addProperty("humid_swamps", s.humidSwamps());
         o.addProperty("swamp_humidity", s.swampHumidity());
         o.addProperty("swamp_max_height", s.swampMaxHeight());
      } else {
         o.addProperty("wetlands", s.wetlands());
      }
      o.addProperty("aspen_swamps", s.aspenSwamps());
      o.addProperty("salt_lakes", s.saltLakes());
      o.addProperty("wetland_pools", s.wetlandPools());
      o.addProperty("uplift_smoothing", s.upliftSmoothing());
      o.addProperty("beach_max_height", s.beachMaxHeight());
      o.addProperty("beach_shallows", s.beachShallows());
      o.addProperty("salt_lake_water", s.saltLakeWater());
      o.addProperty("peak_line_variation", s.peakLineVariation());
      o.addProperty("biome_sets", s.biomeSets());
      o.addProperty("biome_set_region_size", s.biomeSetRegionSize());
      o.addProperty("cave_floor_guard", s.caveFloorGuard());
      o.addProperty("mountain_cooling", s.mountainCooling());
      o.addProperty("natural_snow_layers", s.naturalSnowLayers());
      o.addProperty("ground_cover", s.groundCover());
      o.addProperty("mountain_snow", s.mountainSnow());
      o.addProperty("shores", s.shores());
      o.addProperty("forest_variety", s.forestVariety());
      o.addProperty("rock_strata", s.rockStrata());
      // "auto" is saved as the heights it resolved to, once the world's land heights are measured
      o.addProperty("snow_line_equator", lock.snowEquator > 0.0 ? lock.snowEquator : s.snowLineEquator());
      o.addProperty("snow_line_tundra", lock.snowTundra > 0.0 ? lock.snowTundra : s.snowLineTundra());
      if (lock.snowScale > 0.0) {
         o.addProperty("snow_scale", lock.snowScale);
      }
      o.addProperty("coastal_moisture_reach", s.coastalMoistureReach());
      o.addProperty("coastal_biomes", s.coastalBiomes());

      if (lock.heights != null) {
         o.add("heights", array(lock.heights));
      }

      if (lock.edge != null) {
         o.add("coast_edge", array(lock.edge));
      }

      if (lock.landArea > 0.0) {
         o.addProperty("continent_land_area", lock.landArea);
      }

      if (lock.terrain != null) {
         o.addProperty("terrain", lock.terrain);
      }

      try {
         Path tmp = lock.file.resolveSibling(FILE_NAME + ".tmp");
         Files.writeString(tmp, GSON.toJson(o), StandardCharsets.UTF_8);
         Files.move(tmp, lock.file, StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception e) {
         StillLifeFtfBridge.LOG.error("[{}] could not save {}", StillLifeFtfBridge.MOD_ID, lock.file, e);
      }
   }

   private static boolean bool(JsonObject o, String key, boolean def) {
      return o.has(key) ? o.get(key).getAsBoolean() : def;
   }

   private static double num(JsonObject o, String key, double def) {
      return o.has(key) ? o.get(key).getAsDouble() : def;
   }

   private static String text(JsonObject o, String key, String def) {
      return o.has(key) ? o.get(key).getAsString() : def;
   }

   private static JsonArray array(double[] values) {
      JsonArray a = new JsonArray();
      for (double v : values) {
         a.add(v);
      }

      return a;
   }

   private static double[] doubles(JsonObject o, String key) {
      if (!o.has(key)) {
         return null;
      }

      JsonArray a = o.getAsJsonArray(key);
      double[] out = new double[a.size()];
      for (int i = 0; i < out.length; i++) {
         out[i] = a.get(i).getAsDouble();
      }

      return out;
   }

   static final class Lock {
      final Path file;
      final Settings settings;
      final int format;
      volatile double[] heights;
      volatile double[] edge;
      volatile String terrain;
      volatile double landArea;
      /** The resolved snow lines (0 = not yet / as in the settings) and the vertical scale (NaN = not yet). */
      volatile double snowEquator;
      volatile double snowTundra;
      volatile double snowScale = Double.NaN;

      Lock(Path file, Settings settings, double[] heights, double[] edge, String terrain, int format) {
         this.file = file;
         this.settings = settings;
         this.heights = heights;
         this.edge = edge;
         this.terrain = terrain;
         this.format = format;
      }
   }
}
