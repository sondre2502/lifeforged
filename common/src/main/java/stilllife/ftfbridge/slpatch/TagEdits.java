package stilllife.ftfbridge.slpatch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Biome tags for the Still Life biomes that ship without them (patch_tags.py): each takes the tags of the tagged biome closest
 * to it, plus a few of its own (biome_tags.json). Nothing is removed.
 */
final class TagEdits {
   private static final String TAGS = "tags/worldgen/biome";

   private TagEdits() {
   }

   static void apply(SlFiles files) {
      JsonObject table = SlFiles.table("biome_tags.json");
      JsonArray notCopied = table.getAsJsonArray("not_copied");
      JsonObject extra = table.getAsJsonObject("extra");
      Map<String, String> tags = new TreeMap<>();
      Map<String, Set<String>> members = new TreeMap<>();
      for (String path : files.in(TAGS)) {
         String tag = SlFiles.id(path, TAGS);
         tags.put(tag, path);
         Set<String> ids = new HashSet<>();
         for (JsonElement v : values(files.need(path))) {
            ids.add(v instanceof JsonObject o ? SlFiles.str(o, "id") : v.getAsString());
         }
         members.put(tag, ids);
      }
      for (Map.Entry<String, JsonElement> e : new TreeMap<>(table.getAsJsonObject("analog").asMap()).entrySet()) {
         String biome = "still_life:" + e.getKey();
         String like = "still_life:" + e.getValue().getAsString();
         StillLifePatchException.check(files.has(SlFiles.path(biome, "worldgen/biome")), "the biome " + biome + " is missing");
         StillLifePatchException.check(files.has(SlFiles.path(like, "worldgen/biome")), "the biome " + like + " is missing");
         List<String> want = new ArrayList<>();
         for (String tag : tags.keySet()) {
            if (members.get(tag).contains(like) && !SlFiles.contains(notCopied, tag)) {
               want.add(tag);
            }
         }
         if (extra.has(e.getKey())) {
            for (JsonElement tag : extra.getAsJsonArray(e.getKey())) {
               StillLifePatchException.check(tags.containsKey(tag.getAsString()), "the tag " + tag.getAsString() + " is missing");
               want.add(tag.getAsString());
            }
         }
         for (String tag : want) {
            if (members.get(tag).add(biome)) {
               JsonObject json = files.need(tags.get(tag));
               values(json).add(biome);
               files.put(tags.get(tag), json);
            }
         }
      }
   }

   private static JsonArray values(JsonObject tag) {
      if (!tag.has("values")) {
         tag.add("values", new JsonArray());
      }
      return tag.getAsJsonArray("values");
   }
}
