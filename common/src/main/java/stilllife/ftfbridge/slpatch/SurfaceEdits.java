package stilllife.ftfbridge.slpatch;

import static stilllife.ftfbridge.slpatch.SlFiles.arr;
import static stilllife.ftfbridge.slpatch.SlFiles.obj;
import static stilllife.ftfbridge.slpatch.StillLifePatchException.check;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Still Life's surface rules and ground patches on FreeTerraForged's terrain (patch_sl.py; the numbers match its sections). */
final class SurfaceEdits {
   private static final String[] SNOW_ON_ROCK = {"stone", "granite", "diorite", "andesite", "tuff", "calcite", "deepslate", "smooth_basalt"};

   private SurfaceEdits() {
   }

   static void apply(SlFiles files) {
      JsonObject settings = files.need(StillLifePatch.NOISE_SETTINGS);
      JsonObject rule = settings.getAsJsonObject("surface_rule");
      check(SlFiles.type(rule).equals("sequence"), "its surface rule is not a sequence");
      graniteBelowTheSurface(rule);
      dappledForest(rule);
      wetlandsAtAnyHeight(rule);
      riverBedsByDepth(rule);
      riverBedsAtAnyHeight(rule);
      files.put(StillLifePatch.NOISE_SETTINGS, settings);
      groundPatches(files);
   }

   private static JsonObject when(JsonElement condition, JsonElement then) {
      return obj("type", "minecraft:condition", "if_true", condition, "then_run", then);
   }

   private static JsonObject block(String name) {
      return obj("type", "minecraft:block", "result_state", obj("Name", "minecraft:" + name));
   }

   private static JsonObject noise(String name, double from, double to) {
      return obj("type", "minecraft:noise_threshold", "noise", name, "min_threshold", from, "max_threshold", to);
   }

   private static JsonObject sequence(Object... rules) {
      return obj("type", "minecraft:sequence", "sequence", arr(rules));
   }

   private static JsonObject biome(String name) {
      return obj("type", "minecraft:biome", "biome_is", arr(name));
   }

   private static JsonObject floor(int offset) {
      return obj("type", "minecraft:stone_depth", "offset", offset, "add_surface_depth", false, "secondary_depth_range", 0,
         "surface_type", "floor");
   }

   private static JsonObject water(int offset, JsonElement depthMultiplier) {
      return obj("type", "minecraft:water", "offset", offset, "surface_depth_multiplier", depthMultiplier, "add_stone_depth", false);
   }

   private static JsonObject water(int offset) {
      return water(offset, new com.google.gson.JsonPrimitive(0));
   }

   /** 1a: granite and diorite three blocks down, so they show only where erosion cuts into the rock; half the diorite. */
   private static void graniteBelowTheSurface(JsonObject rule) {
      List<JsonObject> found = new ArrayList<>();
      findIgneous(rule, found);
      check(found.size() == 1, "its granite and diorite rule changed (" + found.size() + ")");
      JsonObject then = found.get(0).getAsJsonObject("then_run");
      JsonArray old = then.getAsJsonArray("sequence");
      check(old.size() == 3 && places(old.get(0), "minecraft:granite") && places(old.get(1), "minecraft:diorite")
         && places(old.get(2), "minecraft:smooth_basalt")
         && SlFiles.num(old.get(0).getAsJsonObject().getAsJsonObject("if_true"), "min_threshold", 0.2)
         && SlFiles.num(old.get(1).getAsJsonObject().getAsJsonObject("if_true"), "min_threshold", -0.4),
         "its granite and diorite bands changed");
      then.add("sequence", arr(
         when(noise("still_life:pluton", 0.2, 10.0), sequence(when(floor(2), block("stone")), block("granite"))),
         when(noise("still_life:pluton", -0.4, -0.1), sequence(when(floor(2), block("stone")), block("diorite"))),
         when(noise("still_life:pluton", -0.1, 0.2), block("stone")),
         old.get(2)));
   }

   private static void findIgneous(JsonObject rule, List<JsonObject> found) {
      String type = SlFiles.type(rule);
      if (type.equals("sequence")) {
         for (JsonElement e : rule.getAsJsonArray("sequence")) {
            findIgneous(e.getAsJsonObject(), found);
         }
      } else if (type.equals("condition")) {
         JsonObject condition = rule.getAsJsonObject("if_true");
         if (!SlFiles.str(condition, "noise").equals("still_life:intrusion")) {
            findIgneous(rule.getAsJsonObject("then_run"), found);
         } else if (SlFiles.num(condition, "min_threshold", 0.3)) {
            found.add(rule);
         }
      }
   }

   private static boolean places(JsonElement rule, String block) {
      JsonObject then = SlFiles.asObject(rule.getAsJsonObject().get("then_run"));
      return then != null && SlFiles.str(SlFiles.asObject(then.get("result_state")), "Name").equals(block);
   }

   /** 1b: VanillaBackport's Dappled Forest ground, right after the bedrock floor. */
   private static void dappledForest(JsonObject rule) {
      JsonArray rules = rule.getAsJsonArray("sequence");
      check(rules.get(0).toString().contains("bedrock"), "its surface rule no longer starts with bedrock");
      SlFiles.insert(rules, 1, when(biome("minecraft:dappled_forest"), when(floor(0), when(water(0),
         when(noise("minecraft:small_patch", 1.2, 1000.0), block("coarse_dirt"))))));
   }

   /** 1c: the salt lakes' crust and bed, and mud in aspen swamps, at any height instead of only around sea level. */
   private static void wetlandsAtAnyHeight(JsonObject rule) {
      JsonArray ground = null;
      for (JsonElement e : rule.getAsJsonArray("sequence")) {
         JsonObject condition = SlFiles.asObject(e.getAsJsonObject().get("if_true"));
         if (SlFiles.type(condition).equals("stone_depth") && SlFiles.str(condition, "surface_type").equals("floor")
            && SlFiles.num(condition, "offset", 1)) {
            ground = e.getAsJsonObject().getAsJsonObject("then_run").getAsJsonArray("sequence");
         }
      }
      check(ground != null, "its ground rules are missing");
      int salt = -1;
      int count = 0;
      for (int i = 0; i < ground.size(); i++) {
         JsonObject condition = SlFiles.asObject(ground.get(i).getAsJsonObject().get("if_true"));
         if (condition != null && arr("still_life:salt_lake").equals(condition.get("biome_is"))) {
            salt = i;
            count++;
         }
      }
      check(count == 1, "its salt lake rule changed (" + count + ")");
      JsonObject crust = sequence(
         when(noise("minecraft:surface_dithered", 0.1, 10.0), block("calcite")),
         when(noise("minecraft:surface_dithered", -0.1, 0.1), block("clay")),
         when(noise("minecraft:surface_dithered", -10.0, -0.1), block("calcite")));
      ground.get(salt).getAsJsonObject().add("then_run", sequence(when(water(0), crust), block("clay")));
      SlFiles.insert(ground, salt + 1, when(biome("still_life:aspen_swamp"), when(water(0),
         when(noise("minecraft:surface_dithered", 0.8, 10.0), block("mud")))));
   }

   /** 1d: river beds by water depth instead of one material for hundreds of blocks. */
   private static void riverBedsByDepth(JsonObject rule) {
      int beds = riverBeds(rule);
      check(beds == 2, "its river bed rules changed (" + beds + ")");
   }

   private static JsonObject bed(String biome) {
      if (biome.equals("still_life:temperate_river")) {
         return byDepth(mix(-0.2, "mud", "packed_mud"), mix(0.25, "mud", -0.25, "packed_mud", "gravel"), mix(-0.55, "gravel", "clay"));
      }
      return byDepth(mix(-0.2, "coarse_dirt", "packed_mud"), mix(0.25, "coarse_dirt", -0.25, "packed_mud", "clay"),
         mix(-0.55, "packed_mud", "clay"));
   }

   private static JsonObject byDepth(JsonObject shallow, JsonObject mid, JsonObject deep) {
      return sequence(when(water(-2), shallow), when(water(-3), mid), deep);
   }

   /** threshold, block, threshold, block, ..., the block for the rest. */
   private static JsonObject mix(Object... parts) {
      JsonArray rules = new JsonArray();
      for (int i = 0; i + 1 < parts.length; i += 2) {
         rules.add(when(noise("minecraft:surface", (Double)parts[i], 10.0), block((String)parts[i + 1])));
      }
      rules.add(block((String)parts[parts.length - 1]));
      return obj("type", "minecraft:sequence", "sequence", rules);
   }

   private static int riverBeds(JsonElement e) {
      int beds = 0;
      if (e instanceof JsonArray a) {
         for (JsonElement v : a) {
            beds += riverBeds(v);
         }
      } else if (e instanceof JsonObject o) {
         JsonObject condition = SlFiles.asObject(o.get("if_true"));
         if (SlFiles.type(o).equals("condition") && SlFiles.type(condition).equals("biome")) {
            JsonArray biomes = SlFiles.asArray(condition.get("biome_is"));
            for (String river : List.of("still_life:temperate_river", "still_life:desert_river")) {
               if (SlFiles.contains(biomes, river)) {
                  if (o.get("then_run").toString().contains("river_sediments")) {
                     JsonObject inner = o.getAsJsonObject("then_run").getAsJsonObject("then_run").getAsJsonArray("sequence").get(0).getAsJsonObject();
                     check(SlFiles.type(inner.get("if_true")).equals("not") && inner.get("then_run").toString().contains("river_sediments"),
                        "its " + river + " bed rule changed");
                     inner.add("then_run", bed(river));
                     return 1;
                  }
                  break;
               }
            }
         }
         for (Map.Entry<String, JsonElement> v : o.entrySet()) {
            beds += riverBeds(v.getValue());
         }
      }
      return beds;
   }

   /** 1e: the river bed band (Y 52-63) measured from the water above the floor, for rivers at any height. */
   private static void riverBedsAtAnyHeight(JsonObject rule) {
      int[] band = new int[2];
      band(rule, band);
      check(band[0] >= 1 && band[1] >= band[0], "its river bed heights changed");
   }

   private static boolean above(JsonElement condition, int y) {
      return SlFiles.type(condition).equals("y_above")
         && condition.getAsJsonObject().get("anchor") instanceof JsonObject anchor && anchor.size() == 1 && SlFiles.num(anchor, "absolute", y);
   }

   private static JsonElement depthMultiplier(JsonElement condition) {
      JsonElement m = condition.getAsJsonObject().get("surface_depth_multiplier");
      return m == null ? new com.google.gson.JsonPrimitive(0) : m;
   }

   private static void band(JsonElement e, int[] band) {
      if (e instanceof JsonArray a) {
         a.forEach(v -> band(v, band));
         return;
      }
      if (!(e instanceof JsonObject o)) {
         return;
      }
      JsonElement condition = o.get("if_true");
      if (SlFiles.type(o).equals("condition") && above(condition, 52)) {
         JsonObject run = o.getAsJsonObject("then_run");
         JsonArray children = run.has("sequence") ? run.getAsJsonArray("sequence") : arr(run);
         boolean all = !children.isEmpty();
         for (JsonElement c : children) {
            JsonElement top = c.getAsJsonObject().get("if_true");
            all &= SlFiles.type(top).equals("not") && above(top.getAsJsonObject().get("invert"), 63);
         }
         if (all) {
            o.add("if_true", water(-11, depthMultiplier(condition)));
            band[0]++;
            for (JsonElement c : children) {
               JsonElement top = c.getAsJsonObject().getAsJsonObject("if_true").get("invert");
               c.getAsJsonObject().add("if_true", obj("type", "minecraft:not", "invert", water(0, depthMultiplier(top))));
               band[1]++;
            }
         }
      }
      o.entrySet().forEach(v -> band(v.getValue(), band));
   }

   /** 2 and 2b: big snow patches also on rock; the salt lakes' calcite rings at any height. */
   private static void groundPatches(SlFiles files) {
      String snow = "still_life/worldgen/configured_feature/cf_terrain/disk_snow_mountains.json";
      JsonObject disk = files.need(snow);
      JsonArray target = disk.getAsJsonObject("config").getAsJsonObject("feature").getAsJsonObject("feature").getAsJsonObject("config")
         .getAsJsonObject("target").getAsJsonArray("blocks");
      for (String b : SNOW_ON_ROCK) {
         if (!SlFiles.contains(target, "minecraft:" + b)) {
            target.add("minecraft:" + b);
         }
      }
      files.put(snow, disk);

      String rings = "still_life/worldgen/placed_feature/pf_terrain/disk_calcite_salt_lake.json";
      JsonObject placed = files.need(rings);
      JsonArray kept = new JsonArray();
      for (JsonElement m : placed.getAsJsonArray("placement")) {
         if (!SlFiles.type(m).equals("height_range")) {
            kept.add(m);
         }
      }
      check(kept.size() == placed.getAsJsonArray("placement").size() - 1, "its salt lake calcite placement changed");
      placed.add("placement", kept);
      files.put(rings, placed);
   }
}
