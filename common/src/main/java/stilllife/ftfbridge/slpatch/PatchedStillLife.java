package stilllife.ftfbridge.slpatch;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The original Still Life pack as the game should see it: its own files, except those {@link StillLifePatch} changes, adds or
 * hides. The patched files exist only in memory. The jar on disk is never touched, and Lifeforged contains none of its files.
 */
public final class PatchedStillLife implements PackResources {
   private static final Logger LOG = LoggerFactory.getLogger("stilllife_ftf_bridge");
   private static final String[] FOLDERS = {"dimension", "tags", "wolf_variant", "worldgen"};
   private static final ResourceLocation ORIGINAL_ONLY = location(StillLifePatch.ORIGINAL_ONLY);

   private final PackResources original;
   private final Map<ResourceLocation, byte[]> changed;
   private final Set<ResourceLocation> removed;

   private PatchedStillLife(PackResources original, Map<ResourceLocation, byte[]> changed, Set<ResourceLocation> removed) {
      this.original = original;
      this.changed = changed;
      this.removed = removed;
   }

   /** The packs with the original Still Life (if it is among them) patched. */
   public static List<PackResources> patch(PackType type, List<PackResources> packs) {
      if (type != PackType.SERVER_DATA) {
         return packs;
      }
      List<PackResources> out = null;
      for (int i = 0; i < packs.size(); i++) {
         PackResources pack = packs.get(i);
         if (!(pack instanceof PatchedStillLife) && pack.getResource(type, ORIGINAL_ONLY) != null) {
            if (out == null) {
               out = new ArrayList<>(packs);
            }
            out.set(i, of(pack));
         }
      }
      return out == null ? packs : out;
   }

   private static PatchedStillLife of(PackResources pack) {
      long start = System.nanoTime();
      SlFiles files = new SlFiles();
      for (String namespace : pack.getNamespaces(PackType.SERVER_DATA)) {
         for (String folder : FOLDERS) {
            pack.listResources(PackType.SERVER_DATA, namespace, folder, (id, data) -> {
               if (id.getPath().endsWith(".json")) {
                  files.load(id.getNamespace() + "/" + id.getPath(), read(id, data));
               }
            });
         }
      }
      try {
         StillLifePatch.apply(files);
      } catch (StillLifePatchException | IllegalStateException | ClassCastException | NullPointerException | IndexOutOfBoundsException
         | UnsupportedOperationException | NumberFormatException e) {
         String message = "Lifeforged cannot adapt this version of Still Life (" + pack.packId() + "). It needs the original Still Life 0.3 from "
            + "https://modrinth.com/datapack/still-life. Details: " + e.getMessage();
         LOG.error("[stilllife_ftf_bridge] {}", message);
         throw new IllegalStateException(message, e);
      }
      Map<ResourceLocation, byte[]> changed = new HashMap<>();
      files.changed().forEach((path, json) -> changed.put(location(path), json.toString().getBytes(StandardCharsets.UTF_8)));
      Set<ResourceLocation> removed = new java.util.HashSet<>();
      files.removed().forEach(path -> removed.add(location(path)));
      LOG.info("[stilllife_ftf_bridge] adapted the original Still Life in memory ({}): {} files changed or added, {} hidden, {} ms",
         pack.packId(), changed.size(), removed.size(), (System.nanoTime() - start) / 1_000_000);
      return new PatchedStillLife(pack, changed, removed);
   }

   private static JsonElement read(ResourceLocation id, IoSupplier<InputStream> data) {
      try (InputStreamReader in = new InputStreamReader(data.get(), StandardCharsets.UTF_8)) {
         return JsonParser.parseReader(in);
      } catch (IOException | JsonParseException e) {
         throw new IllegalStateException("cannot read " + id + " from Still Life", e);
      }
   }

   private static ResourceLocation location(String path) {
      int slash = path.indexOf('/');
      return ResourceLocation.fromNamespaceAndPath(path.substring(0, slash), path.substring(slash + 1));
   }

   @Override
   public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
      if (type == PackType.SERVER_DATA) {
         byte[] data = this.changed.get(id);
         if (data != null) {
            return () -> new ByteArrayInputStream(data);
         }
         if (this.removed.contains(id)) {
            return null;
         }
      }
      return this.original.getResource(type, id);
   }

   @Override
   public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
      if (type != PackType.SERVER_DATA) {
         this.original.listResources(type, namespace, path, output);
         return;
      }
      this.original.listResources(type, namespace, path, (id, data) -> {
         if (!this.removed.contains(id) && !this.changed.containsKey(id)) {
            output.accept(id, data);
         }
      });
      this.changed.forEach((id, data) -> {
         if (id.getNamespace().equals(namespace) && id.getPath().startsWith(path + "/")) {
            output.accept(id, () -> new ByteArrayInputStream(data));
         }
      });
   }

   @Override
   public IoSupplier<InputStream> getRootResource(String... elements) {
      return this.original.getRootResource(elements);
   }

   @Override
   public Set<String> getNamespaces(PackType type) {
      return this.original.getNamespaces(type);
   }

   @Override
   public <T> T getMetadataSection(MetadataSectionSerializer<T> section) throws IOException {
      return this.original.getMetadataSection(section);
   }

   @Override
   public PackLocationInfo location() {
      return this.original.location();
   }

   @Override
   public void close() {
      this.original.close();
   }
}
