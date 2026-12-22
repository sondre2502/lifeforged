import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import stilllife.ftfbridge.slpatch.*;

/**
 * Checks the in-memory Still Life patch against still-life-patch/make_ftf_edition.py: both start from the same original
 * Still Life 0.3 jar, and every data file must come out with the same content (JSON compared by value).
 * usage: java -cp <compiled common classes and resources>:<gson> tools/CheckStillLifePatch.java <original jar> <jar the script made>
 */
public class CheckStillLifePatch {
   static Map<String, JsonElement> read(String jar) throws IOException {
      Map<String, JsonElement> out = new TreeMap<>();
      try (ZipFile z = new ZipFile(jar)) {
         for (ZipEntry e : Collections.list(z.entries())) {
            if (e.getName().startsWith("data/") && e.getName().endsWith(".json")) {
               try (Reader r = new InputStreamReader(z.getInputStream(e), StandardCharsets.UTF_8)) {
                  out.put(e.getName().substring(5), JsonParser.parseReader(r));
               }
            }
         }
      }
      return out;
   }

   /** Equal by value: 1 and 1.0 are the same number, and the order of an object's keys does not matter. */
   static boolean same(JsonElement a, JsonElement b) {
      if (a instanceof JsonPrimitive p && b instanceof JsonPrimitive q && p.isNumber() && q.isNumber()) {
         return p.getAsDouble() == q.getAsDouble();
      } else if (a instanceof JsonArray x && b instanceof JsonArray y) {
         boolean ok = x.size() == y.size();
         for (int i = 0; ok && i < x.size(); i++) {
            ok = same(x.get(i), y.get(i));
         }
         return ok;
      } else if (a instanceof JsonObject x && b instanceof JsonObject y) {
         return x.keySet().equals(y.keySet()) && x.keySet().stream().allMatch(k -> same(x.get(k), y.get(k)));
      }
      return Objects.equals(a, b);
   }

   public static void main(String[] args) throws IOException {
      Map<String, JsonElement> mine = read(args[0]);
      Map<String, JsonElement> script = read(args[1]);
      SlFiles files = new SlFiles();
      mine.forEach(files::load);
      long start = System.nanoTime();
      StillLifePatch.edit(files);
      long ms = (System.nanoTime() - start) / 1_000_000;
      mine.putAll(files.changed());
      files.removed().forEach(mine::remove);
      int bad = 0;
      Set<String> all = new TreeSet<>(mine.keySet());
      all.addAll(script.keySet());
      for (String path : all) {
         String what = !mine.containsKey(path) ? "only the script has " : !script.containsKey(path) ? "only the mod has "
            : !same(mine.get(path), script.get(path)) ? "different: " : null;
         if (what != null && bad++ < 20) {
            System.out.println(what + path);
         }
      }
      System.out.printf("%d files, %d changed or added, %d removed, %d ms: %s%n", all.size(), files.changed().size(), files.removed().size(), ms,
         bad == 0 ? "the same as the script's" : bad + " DIFFERENCES");
      System.exit(bad == 0 ? 0 : 1);
   }
}
