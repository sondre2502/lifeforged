package stilllife.ftfbridge.slpatch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;

/**
 * Makes the original Still Life 0.3 (as downloaded from Modrinth) fit FreeTerraForged's terrain and Minecraft 1.21.1, in
 * memory. The edits are those of still-life-patch/*.py, which docs/still-life-ftf-edition.md explains; those scripts stay the
 * reference, and tools/CheckStillLifePatch.java compares the two file by file.
 */
public final class StillLifePatch {
   /** Only the original has this file (it needs Lithosphere's helper mod): the FTF edition made by the scripts does not. */
   public static final String ORIGINAL_ONLY = "still_life/worldgen/density_function/temperature.json";
   static final String NOISE_SETTINGS = "minecraft/worldgen/noise_settings/overworld.json";

   private StillLifePatch() {
   }

   /** Everything: the edits, then the older data format. */
   public static void apply(SlFiles files) {
      edit(files);
      convert(files);
   }

   /** What make_ftf_edition.py does to the data. */
   public static void edit(SlFiles files) {
      base(files);
      SurfaceEdits.apply(files);
      TerrainEdits.apply(files);
      TagEdits.apply(files);
   }

   /** Terrain shaping for Lithosphere, which FreeTerraForged replaces. */
   private static void base(SlFiles files) {
      files.under("minecraft/worldgen/density_function/").forEach(files::remove);
      files.under("still_life/worldgen/density_function/").forEach(files::remove);
      files.under("still_life/worldgen/configured_carver/").forEach(files::remove);
      files.remove("minecraft/worldgen/noise_settings/overworld_old.json");

      // the noise router entries that used those functions: Minecraft 1.21.1's own values
      JsonObject settings = files.need(NOISE_SETTINGS);
      JsonObject router = settings.getAsJsonObject("noise_router");
      for (Map.Entry<String, JsonElement> e : SlFiles.table("noise_router.json").entrySet()) {
         router.add(e.getKey(), e.getValue());
      }
      files.put(NOISE_SETTINGS, settings);

      // the Deep Dark entry Still Life gives depth 0 (the surface layer): kept below the surface
      String dimension = "minecraft/dimension/overworld.json";
      JsonObject dim = files.need(dimension);
      int moved = 0;
      for (JsonElement e : dim.getAsJsonObject("generator").getAsJsonObject("biome_source").getAsJsonArray("biomes")) {
         JsonObject entry = e.getAsJsonObject();
         JsonObject at = entry.getAsJsonObject("parameters");
         if (SlFiles.str(entry, "biome").equals("minecraft:deep_dark") && isZero(at.get("depth"))) {
            at.add("depth", SlFiles.arr(0.2, 1.0));
            moved++;
         }
      }
      StillLifePatchException.check(moved == 1, "its Deep Dark climate entries changed (" + moved + ")");
      files.put(dimension, dim);
   }

   private static boolean isZero(JsonElement depth) {
      if (depth instanceof JsonArray a) {
         return a.size() == 2 && a.get(0).getAsDouble() == 0.0 && a.get(1).getAsDouble() == 0.0;
      }
      return depth.getAsDouble() == 0.0;
   }

   /**
    * Still Life 0.3 is written for Minecraft 1.21.5-1.21.8. What 1.21.1 reads differently:
    * a biome's carvers are listed per carving step, its music is one track instead of a weighted list, and wolf variants name
    * their textures and biomes directly. (The newer blocks and features come from VanillaBackport.)
    */
   public static void convert(SlFiles files) {
      for (String path : files.in("worldgen/biome")) {
         JsonObject biome = files.object(path);
         if (biome == null) {
            continue;
         }
         boolean changed = false;
         if (biome.get("carvers") instanceof JsonArray carvers) {
            biome.add("carvers", carvers.isEmpty() ? new JsonObject() : SlFiles.obj("air", carvers));
            changed = true;
         }
         JsonObject effects = SlFiles.asObject(biome.get("effects"));
         if (effects != null && effects.get("music") instanceof JsonArray music) {
            JsonObject best = null;
            for (JsonElement e : music) {
               JsonObject track = e.getAsJsonObject();
               if (best == null || track.get("weight").getAsInt() > best.get("weight").getAsInt()) {
                  best = track;
               }
            }
            effects.remove("music");
            if (best != null) {
               effects.add("music", best.get("data"));
            }
            changed = true;
         }
         if (changed) {
            files.put(path, biome);
         }
      }
      for (String path : files.in("wolf_variant")) {
         JsonObject wolf = files.object(path);
         JsonObject assets = wolf == null ? null : SlFiles.asObject(wolf.get("assets"));
         if (assets == null) {
            continue;
         }
         JsonElement biomes = null;
         for (JsonElement e : wolf.getAsJsonArray("spawn_conditions")) {
            JsonObject condition = SlFiles.asObject(e.getAsJsonObject().get("condition"));
            if (SlFiles.type(condition).equals("biome")) {
               biomes = condition.get("biomes");
            }
         }
         if (biomes == null) {
            // the variant for everywhere else: 1.21.1 falls back to its own pale wolf
            files.remove(path);
         } else {
            files.put(path, SlFiles.obj("wild_texture", assets.get("wild"), "tame_texture", assets.get("tame"),
               "angry_texture", assets.get("angry"), "biomes", biomes));
         }
      }
   }
}
