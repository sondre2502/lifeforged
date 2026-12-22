package stilllife.ftfbridge.slpatch;

import static stilllife.ftfbridge.slpatch.SlFiles.arr;
import static stilllife.ftfbridge.slpatch.SlFiles.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Still Life's trees, plants and ground patches follow FreeTerraForged's terrain (patch_terrain.py, which explains each choice):
 * its placed features get this mod's stilllife_ftf_bridge:terrain filter.
 */
final class TerrainEdits {
   private static final String FILTER = "stilllife_ftf_bridge:terrain";
   private static final String PLACED = "worldgen/placed_feature";
   private static final String CONFIGURED = "worldgen/configured_feature";
   private static final String BIOME = "worldgen/biome";

   private static final double TREE_MAX_SLOPE = 0.65;
   private static final double STEEP_MIN_SLOPE = 0.45;
   private static final double CLIFF_MIN_SLOPE = 0.6;

   private static final String[] CONIFERS = {"spruce", "fir", "pine", "larch", "cedar", "redwood", "juniper", "hemlock", "snowy", "taiga",
      "boreal", "conifer"};
   private static final String[] FLOWERS = {"allium", "azure_bluet", "cornflower", "dandelion", "lilac", "oxeye_daisy", "peonies", "poppies",
      "rose_bush", "sunflower", "tulip", "wildflower", "desert_bloom", "blue_orchid", "flower", "lily_of_the_valley"};
   private static final String[] SHADE = {"fern", "moss"};
   private static final String[] GRASS = {"grass_normal", "grass_common", "grass_normal_tall", "grass_common_tall", "dry_grass"};
   private static final String[] SHRUBS = {"leaves_bush", "bushes_", "berry_bushes"};
   private static final Set<String> PICKS_A_COLUMN = Set.of("heightmap", "surface_relative_threshold_filter", "in_square", "count",
      "count_on_every_layer", "noise_based_count", "noise_threshold_count", "rarity_filter");

   private static final String SNOWY_TREES = "still_life:pf_foliage/trees/snowy/";
   private static final String SNOWY_BUSH = "still_life:pf_foliage/bushes/snowy_bush";
   private static final String PLAIN_BUSH = "still_life:cf_foliage/bushes/spruce_bush";

   private static final String[] CLIFF_ROCKS = {"granite", "diorite", "andesite", "deepslate", "tuff", "basalt", "smooth_basalt", "stone",
      "calcite", "dripstone_block", "cobblestone", "mossy_cobblestone", "cobbled_deepslate", "gravel"};
   private static final int[][] NEIGHBOURS = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, -2, 0}};

   private final SlFiles files;

   private TerrainEdits(SlFiles files) {
      this.files = files;
   }

   static void apply(SlFiles files) {
      TerrainEdits edits = new TerrainEdits(files);
      edits.removeMonoliths();
      edits.stoneCliff();
      edits.snowyTwins();
      edits.filters();
   }

   private static boolean any(String s, String[] parts) {
      for (String part : parts) {
         if (s.contains(part)) {
            return true;
         }
      }
      return false;
   }

   private static String base(String path) {
      return path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
   }

   private static String withSuffix(String path, String suffix) {
      return path.substring(0, path.length() - 5) + suffix + ".json";
   }

   /** Adds a feature right after another one in every biome that has that one. */
   private void addToBiomes(Map<String, String> after) {
      for (String path : this.files.in(BIOME)) {
         JsonObject biome = this.files.object(path);
         JsonArray steps = biome == null ? null : SlFiles.asArray(biome.get("features"));
         if (steps == null) {
            continue;
         }
         boolean changed = false;
         for (JsonElement s : steps) {
            if (s instanceof JsonArray step) {
               for (Map.Entry<String, String> twin : after.entrySet()) {
                  int i = SlFiles.indexOf(step, twin.getKey());
                  if (i >= 0 && !SlFiles.contains(step, twin.getValue())) {
                     SlFiles.insert(step, i + 1, new JsonPrimitive(twin.getValue()));
                     changed = true;
                  }
               }
            }
         }
         if (changed) {
            this.files.put(path, biome);
         }
      }
   }

   /** Still Life's hidden obsidian monoliths, no part of a natural landscape: the features and every biome's reference to them. */
   private void removeMonoliths() {
      Set<String> refs = Set.of("still_life:pf_other/ground/monolith", "still_life:pf_other/ground/monolith_small");
      for (String name : List.of("monolith", "monolith_small")) {
         this.files.remove("still_life/" + PLACED + "/pf_other/ground/" + name + ".json");
         this.files.remove("still_life/" + CONFIGURED + "/cf_other/ground/" + name + ".json");
      }
      for (String path : this.files.in("tags/block")) {
         if (base(path).equals("monolith_cannot_replace") || base(path).equals("monolith_invalid_blocks")) {
            this.files.remove(path);
         }
      }
      for (String path : this.files.in(BIOME)) {
         JsonObject biome = this.files.object(path);
         JsonArray steps = biome == null ? null : SlFiles.asArray(biome.get("features"));
         if (steps == null) {
            continue;
         }
         boolean changed = false;
         for (JsonElement s : steps) {
            if (s instanceof JsonArray step) {
               for (String ref : refs) {
                  while (step.remove(new JsonPrimitive(ref))) {
                     changed = true;
                  }
               }
            }
         }
         if (changed) {
            this.files.put(path, biome);
         }
      }
   }

   private static JsonObject state(String block) {
      return obj("type", "minecraft:simple_state_provider", "state", obj("Name", block));
   }

   private static JsonObject rule(String block, int[] offset) {
      return obj("if_true", obj("type", "minecraft:matching_blocks", "blocks", block, "offset", arr(offset[0], offset[1], offset[2])),
         "then", state(block));
   }

   /**
    * stone_cliff copies the rock next to a block and leaves it alone when there is none (it placed packed mud there), and gets a
    * twin that spares snow, for worlds with the snow-line curve.
    */
   private void stoneCliff() {
      String path = "still_life/" + CONFIGURED + "/stone_cliff.json";
      JsonObject cliff = this.files.need(path);
      JsonObject disk = cliffDisk(cliff);
      JsonArray target = SlFiles.asArray(disk.getAsJsonObject("target").get("blocks"));
      if (target == null) {
         target = arr(disk.getAsJsonObject("target").get("blocks"));
      }
      List<String> rocks = new ArrayList<>();
      JsonArray here = arr(0, 0, 0);
      for (JsonElement r : disk.getAsJsonObject("state_provider").getAsJsonArray("rules")) {
         JsonObject condition = SlFiles.asObject(r.getAsJsonObject().get("if_true"));
         String b = SlFiles.str(condition, "blocks");
         boolean itself = !condition.has("offset") || condition.get("offset").equals(here);
         if (!b.isEmpty() && !itself && !rocks.contains(b) && !b.contains("packed_mud")) {
            rocks.add(b);
         }
      }
      for (String rock : CLIFF_ROCKS) {
         if (!rocks.contains("minecraft:" + rock)) {
            rocks.add("minecraft:" + rock);
         }
      }
      JsonArray rules = new JsonArray();
      for (String b : rocks) {
         for (int[] offset : NEIGHBOURS) {
            rules.add(rule(b, offset));
         }
      }
      for (JsonElement t : target) {
         rules.add(rule(t.getAsString(), new int[3]));
      }
      disk.add("state_provider", obj("fallback", state("minecraft:stone"), "rules", rules));
      disk.getAsJsonObject("target").add("blocks", target);
      this.files.put(path, cliff);

      Set<String> snow = Set.of("minecraft:snow_block", "minecraft:powder_snow");
      JsonObject twin = cliff.deepCopy();
      JsonObject twinDisk = cliffDisk(twin);
      JsonArray blocks = new JsonArray();
      target.forEach(t -> {
         if (!snow.contains(t.getAsString())) {
            blocks.add(t);
         }
      });
      JsonArray twinRules = new JsonArray();
      rules.forEach(r -> {
         if (!snow.contains(SlFiles.str(r.getAsJsonObject().getAsJsonObject("if_true"), "blocks"))) {
            twinRules.add(r);
         }
      });
      twinDisk.getAsJsonObject("target").add("blocks", blocks);
      twinDisk.getAsJsonObject("state_provider").add("rules", twinRules);
      this.files.put(withSuffix(path, "_snowsafe"), twin);
      String placedPath = "still_life/" + PLACED + "/stone_cliff.json";
      JsonObject placed = this.files.need(placedPath).deepCopy();
      placed.addProperty("feature", SlFiles.str(placed, "feature") + "_snowsafe");
      this.files.put(withSuffix(placedPath, "_snowsafe"), placed);
      this.addToBiomes(Map.of("still_life:stone_cliff", "still_life:stone_cliff_snowsafe"));
   }

   private static JsonObject cliffDisk(JsonObject cliff) {
      return cliff.getAsJsonObject("config").getAsJsonObject("feature").getAsJsonObject("feature").getAsJsonObject("config");
   }

   private final Set<String> snowyGroups = new HashSet<>();
   private final Set<String> plainGroups = new HashSet<>();

   /** Tree groups that pick snowy spruces get a twin with plain ones: snowy only in snowfields, plain elsewhere. */
   private void snowyTwins() {
      Map<String, String> configured = new HashMap<>();
      for (String path : this.files.in(CONFIGURED)) {
         JsonObject feature = this.files.object(path);
         if (path.endsWith("_plain.json") || !picksSnowyTrees(feature)) {
            continue;
         }
         JsonObject config = feature.getAsJsonObject("config");
         JsonArray choices = new JsonArray();
         if (config.has("features")) {
            for (JsonElement e : config.getAsJsonArray("features")) {
               JsonObject choice = e.getAsJsonObject().deepCopy();
               choice.add("feature", this.plain(choice.get("feature")));
               choices.add(choice);
            }
         }
         this.files.put(withSuffix(path, "_plain"),
            obj("type", feature.get("type"), "config", obj("features", choices, "default", this.plain(config.get("default")))));
         String id = SlFiles.id(path, CONFIGURED);
         configured.put(id, id + "_plain");
      }
      Map<String, String> twins = new HashMap<>();
      for (String path : this.files.in(PLACED)) {
         JsonObject placed = this.files.object(path);
         String twin = configured.get(SlFiles.str(placed, "feature"));
         if (path.endsWith("_plain.json") || twin == null) {
            continue;
         }
         JsonObject copy = placed.deepCopy();
         copy.addProperty("feature", twin);
         this.files.put(withSuffix(path, "_plain"), copy);
         String id = SlFiles.id(path, PLACED);
         twins.put(id, id + "_plain");
      }
      this.snowyGroups.addAll(twins.keySet());
      this.plainGroups.addAll(twins.values());
      this.addToBiomes(twins);
   }

   private static boolean picksSnowyTrees(JsonObject feature) {
      JsonObject config = feature == null ? null : SlFiles.asObject(feature.get("config"));
      if (config == null || !SlFiles.type(feature).equals("random_selector")) {
         return false;
      }
      boolean snowy = isSnowy(SlFiles.str(config, "default"));
      if (config.get("features") instanceof JsonArray choices) {
         for (JsonElement e : choices) {
            snowy |= isSnowy(SlFiles.str(SlFiles.asObject(e), "feature"));
         }
      }
      return snowy;
   }

   private static boolean isSnowy(String feature) {
      return feature.startsWith(SNOWY_TREES) || feature.startsWith(SNOWY_BUSH);
   }

   private JsonElement plain(JsonElement feature) {
      if (!(feature instanceof JsonPrimitive p) || !p.isString()) {
         return feature;
      }
      String id = p.getAsString();
      if (id.startsWith(SNOWY_TREES)) {
         return new JsonPrimitive("still_life:pf_foliage/trees/" + id.substring(SNOWY_TREES.length()));
      }
      if (id.startsWith(SNOWY_BUSH)) {
         // the snowy bush's own placement (its ground check), with Still Life's plain spruce bush
         JsonObject placed = this.files.object(SlFiles.path(id, PLACED));
         JsonArray placement = new JsonArray();
         if (placed != null) {
            for (JsonElement m : placed.getAsJsonArray("placement")) {
               if (!SlFiles.type(m).equals("rarity_filter") || id.endsWith("snowy_bush")) {
                  placement.add(m.deepCopy());
               }
            }
         }
         return obj("feature", PLAIN_BUSH, "placement", placement);
      }
      return feature;
   }

   private static JsonObject terrain(Object... keysAndValues) {
      JsonObject filter = obj("type", FILTER);
      obj(keysAndValues).entrySet().forEach(e -> filter.add(e.getKey(), e.getValue()));
      return filter;
   }

   private void filters() {
      for (String path : this.files.in(PLACED)) {
         JsonObject feature = this.files.object(path);
         JsonArray placement = feature == null ? null : SlFiles.asArray(feature.get("placement"));
         if (placement == null) {
            continue;
         }
         boolean top = false;
         boolean scans = false;
         int filter = -1;
         for (int i = 0; i < placement.size(); i++) {
            String type = SlFiles.type(placement.get(i));
            top |= PICKS_A_COLUMN.contains(type);
            scans |= type.equals("environment_scan");
            if (filter < 0 && type.equals(FILTER)) {
               filter = i;
            }
         }
         String base = base(path);
         boolean ground = path.contains("/pf_foliage/ground/");
         JsonObject want;
         if (base.startsWith("steep_slope_")) {
            want = terrain("min_slope", STEEP_MIN_SLOPE);
         } else if (base.equals("snow_layers") || base.equals("snow_layers_no_freeze")) {
            want = terrain("skip_with_natural_snow", true);
         } else if (base.equals("calcite_mountains")) {
            want = terrain("requires_option", "!mountain_snow");
         } else if (base.equals("stone_cliff")) {
            want = terrain("min_slope", CLIFF_MIN_SLOPE, "requires_option", "no_snow_curve");
         } else if (base.equals("stone_cliff_snowsafe")) {
            want = terrain("min_slope", CLIFF_MIN_SLOPE, "requires_option", "!no_snow_curve");
         } else if (base.equals("disk_snow_tundra") || base.equals("disk_snow_mountains")) {
            want = terrain("requires_option", "own_surface");
         } else if (this.isTree(path, feature.get("feature"))) {
            // no filter on trees a group places (the group's decides) and on what finishes a standing tree (palm crowns)
            want = scans || !top ? null : this.treeFilter(path, base.replace("_plain", ""));
         } else if (!top) {
            continue;
         } else if (ground && any(base, FLOWERS)) {
            want = terrain("prefer_facing", "south", "facing_bias", 0.4, "wind_thinning", 0.3);
         } else if (ground && any(base, SHADE)) {
            want = terrain("prefer_facing", "north", "facing_bias", 0.4, "wind_thinning", 0.3);
         } else if (ground && List.of(GRASS).stream().anyMatch(base::startsWith)) {
            want = terrain("wind_thinning", 0.35, "ridge_thinning", 0.25);
         } else if (ground && any(base, SHRUBS) || path.contains("/pf_foliage/groups/") && base.contains("shrubs")) {
            want = terrain("max_slope", 0.8, "avoid_talus", arr("fresh", "rock"), "faces", arr("open", "ledge"), "treeline", arr(-10.0, 4.0),
               "treeline_ragged", 10.0, "treeline_shelter", 15.0);
         } else {
            continue;
         }
         if (want == null) {
            if (filter < 0) {
               continue;
            }
            placement.remove(filter);
         } else if (filter >= 0) {
            placement.set(filter, want);
         } else {
            insert(placement, want);
         }
         this.files.put(path, feature);
      }
   }

   /** After the step that picks the column height, else before the biome check, else last. */
   private static void insert(JsonArray placement, JsonObject filter) {
      int biome = placement.size();
      for (int i = placement.size() - 1; i >= 0; i--) {
         if (SlFiles.type(placement.get(i)).equals("biome")) {
            biome = i;
         }
      }
      for (int i = 0; i < placement.size(); i++) {
         String type = SlFiles.type(placement.get(i));
         if (type.equals("heightmap") || type.equals("surface_relative_threshold_filter")) {
            SlFiles.insert(placement, i + 1, filter);
            return;
         }
      }
      SlFiles.insert(placement, biome, filter);
   }

   private boolean isTree(String path, JsonElement feature) {
      if (path.contains("/pf_foliage/trees/")) {
         return true;
      }
      if (!path.contains("/pf_foliage/groups/")) {
         return false;
      }
      JsonElement configured = feature;
      if (feature instanceof JsonPrimitive p && p.isString()) {
         configured = p.getAsString().contains(":") ? this.files.object(SlFiles.path(p.getAsString(), CONFIGURED)) : null;
      }
      String text = configured == null ? "" : configured.toString();
      return text.contains("\"minecraft:tree\"") || text.contains("trees/") || text.contains("_tree");
   }

   private JsonObject treeFilter(String path, String base) {
      boolean conifer = any(base, CONIFERS);
      JsonObject want = terrain("max_slope", TREE_MAX_SLOPE, "avoid_chutes", true, "ridge_thinning", 0.4, "wind_thinning", 0.25,
         "treeline", conifer ? arr(-110.0, -50.0) : arr(-145.0, -80.0), "avoid_talus", arr("fresh", "rock"), "faces", arr("open", "ledge"),
         "treeline_shelter", 25.0, "treeline_sun", 30.0, "treeline_wind", 15.0, "treeline_ragged", 12.0, "treeline_ragged_size", 28.0);
      if (conifer) {
         want.addProperty("prefer_facing", "north");
         want.addProperty("facing_bias", 0.3);
         want.addProperty("facing_max_snow_line", -125.0);
      }
      want.addProperty("clearings", 0.1);
      if (path.contains("/pf_foliage/groups/")) {
         int salt = 0;
         for (int i = 0; i < base.length(); i++) {
            salt += base.charAt(i) * (i + 1);
         }
         want.addProperty("regional_mix", 0.4);
         want.addProperty("mix_salt", salt % 997);
      }
      String id = SlFiles.id(path, PLACED);
      if (this.snowyGroups.contains(id)) {
         want.addProperty("snow", true);
      } else if (this.plainGroups.contains(id)) {
         want.addProperty("snow", false);
         want.addProperty("requires_option", "mountain_snow");
      }
      return want;
   }
}
