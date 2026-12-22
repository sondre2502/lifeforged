package stilllife.ftfbridge.slpatch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Still Life's data files while they are patched, in memory: {@code <namespace>/<path>.json} -> parsed JSON. Remembers which
 * files were changed, added or removed; nothing is ever written to disk. No Minecraft classes, so the patch can be checked
 * without the game (tools/CheckStillLifePatch.java).
 */
public final class SlFiles {
   private final TreeMap<String, JsonElement> files = new TreeMap<>();
   private final Set<String> changed = new TreeSet<>();
   private final Set<String> removed = new TreeSet<>();

   public void load(String path, JsonElement json) {
      this.files.put(path, json);
   }

   /** Changed and added files, as the game will read them. */
   public Map<String, JsonElement> changed() {
      Map<String, JsonElement> out = new TreeMap<>();
      for (String path : this.changed) {
         out.put(path, this.files.get(path));
      }
      return out;
   }

   /** Files the game must not see. */
   public Set<String> removed() {
      return Collections.unmodifiableSet(this.removed);
   }

   boolean has(String path) {
      return this.files.containsKey(path);
   }

   /** The file's object, or null when it is missing or not an object. */
   JsonObject object(String path) {
      return this.files.get(path) instanceof JsonObject o ? o : null;
   }

   JsonObject need(String path) {
      JsonObject o = this.object(path);
      if (o == null) {
         throw new StillLifePatchException(path + " is missing");
      }
      return o;
   }

   /** Call after editing a file's JSON in place, or with a new file. */
   void put(String path, JsonElement json) {
      this.files.put(path, json);
      this.removed.remove(path);
      this.changed.add(path);
   }

   void remove(String path) {
      if (this.files.remove(path) != null) {
         this.changed.remove(path);
         this.removed.add(path);
      }
   }

   /** The paths matching {@code <any namespace>/<folder>/...} (a copy: files may be added while going through it). */
   List<String> in(String folder) {
      String part = "/" + folder + "/";
      List<String> out = new ArrayList<>();
      for (String path : this.files.keySet()) {
         if (path.indexOf(part) == path.indexOf('/')) {
            out.add(path);
         }
      }
      return out;
   }

   List<String> under(String prefix) {
      List<String> out = new ArrayList<>();
      for (String path : this.files.keySet()) {
         if (path.startsWith(prefix)) {
            out.add(path);
         }
      }
      return out;
   }

   /** {@code ns/<folder>/a/b.json} -> {@code ns:a/b}. */
   static String id(String path, String folder) {
      int slash = path.indexOf('/');
      return path.substring(0, slash) + ":" + path.substring(slash + folder.length() + 2, path.length() - 5);
   }

   /** {@code ns:a/b} -> {@code ns/<folder>/a/b.json}. */
   static String path(String id, String folder) {
      int colon = id.indexOf(':');
      return id.substring(0, colon) + "/" + folder + "/" + id.substring(colon + 1) + ".json";
   }

   /** A table that ships with the mod, next to the patch's other data. */
   static JsonObject table(String name) {
      String file = "/stilllife_ftf_bridge/still_life_patch/" + name;
      try (InputStream in = SlFiles.class.getResourceAsStream(file)) {
         if (in == null) {
            throw new IllegalStateException(file + " is missing from the Lifeforged jar");
         }
         return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (IOException e) {
         throw new IllegalStateException("cannot read " + file, e);
      }
   }

   // small helpers to read and build JSON

   static JsonObject obj(Object... keysAndValues) {
      JsonObject o = new JsonObject();
      for (int i = 0; i < keysAndValues.length; i += 2) {
         o.add((String)keysAndValues[i], json(keysAndValues[i + 1]));
      }
      return o;
   }

   static JsonArray arr(Object... values) {
      JsonArray a = new JsonArray();
      for (Object v : values) {
         a.add(json(v));
      }
      return a;
   }

   private static JsonElement json(Object v) {
      if (v instanceof JsonElement e) {
         return e;
      } else if (v instanceof String s) {
         return new JsonPrimitive(s);
      } else if (v instanceof Boolean b) {
         return new JsonPrimitive(b);
      }
      return new JsonPrimitive((Number)v);
   }

   static JsonObject asObject(JsonElement e) {
      return e instanceof JsonObject o ? o : null;
   }

   static JsonArray asArray(JsonElement e) {
      return e instanceof JsonArray a ? a : null;
   }

   /** The member as a string, "" when it is missing or something else. */
   static String str(JsonObject o, String key) {
      return o != null && o.get(key) instanceof JsonPrimitive p && p.isString() ? p.getAsString() : "";
   }

   /** The object's type without the minecraft: prefix. */
   static String type(JsonElement e) {
      return str(asObject(e), "type").replace("minecraft:", "");
   }

   static boolean num(JsonObject o, String key, double value) {
      return o != null && o.get(key) instanceof JsonPrimitive p && p.isNumber() && p.getAsDouble() == value;
   }

   static boolean contains(JsonArray a, String s) {
      return a != null && a.contains(new JsonPrimitive(s));
   }

   static JsonArray insert(JsonArray a, int index, JsonElement e) {
      a.add(e);
      for (int i = a.size() - 1; i > index; i--) {
         a.set(i, a.get(i - 1));
      }
      a.set(index, e);
      return a;
   }

   static int indexOf(JsonArray a, String s) {
      for (int i = 0; i < a.size(); i++) {
         if (a.get(i) instanceof JsonPrimitive p && p.isString() && p.getAsString().equals(s)) {
            return i;
         }
      }
      return -1;
   }
}
