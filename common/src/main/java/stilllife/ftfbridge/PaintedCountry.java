package stilllife.ftfbridge;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

/**
 * Which rock provinces are painted country (rock_strata): Still Life's painted deserts, whose ground is sand and red sand.
 * Their rock is terracotta in coloured beds, as in badlands.
 *
 * <p>A province is painted when the climate and biome set at its centre are those of a biome in the tag
 * {@code stilllife_ftf_bridge:painted_country}, by the climate layout FreeTerraForged places biomes from. Whole provinces are
 * chosen, not columns, so the bands run on under a biome's edge and into the next province like any other rock.
 */
final class PaintedCountry {
   private static final TagKey<Biome> PAINTED = TagKey.create(
      Registries.BIOME, ResourceLocation.fromNamespaceAndPath(StillLifeFtfBridge.MOD_ID, "painted_country"));

   /** {temperature, humidity, erosion} ranges: a climate point inside one belongs to a painted biome. */
   private record Box(float t0, float t1, float h0, float h1, float e0, float e1) {
   }

   private static volatile List<Box> boxes = List.of();
   /** By world seed and province, worked out once. */
   private static final Map<Long, Boolean> KNOWN = new ConcurrentHashMap<>();

   private PaintedCountry() {
   }

   /** The climate layout FreeTerraForged places biomes from (BridgeHooks.biomeLayout). */
   static void layout(List<Pair<Climate.ParameterPoint, Holder<Biome>>> all) {
      List<Box> out = new ArrayList<>();
      for (Pair<Climate.ParameterPoint, Holder<Biome>> e : all) {
         Climate.ParameterPoint p = e.getFirst();
         if (e.getSecond().is(PAINTED) && p.depth().min() <= 0L && p.depth().max() >= 0L) {
            out.add(new Box(f(p.temperature().min()), f(p.temperature().max()), f(p.humidity().min()), f(p.humidity().max()),
               f(p.erosion().min()), f(p.erosion().max())));
         }
      }
      boxes = List.copyOf(out);
      KNOWN.clear();
   }

   private static float f(long quantized) {
      return Climate.unquantizeCoord(quantized);
   }

   /** True when this province is painted country (never in worlds older than format 21, which keep their rock). */
   static boolean at(Provinces.Province p, long seed) {
      if (boxes.isEmpty() || WorldLock.activeSettings().wetlands() == Settings.OLD_WETLANDS || !StillLifeClimateBridge.known()) {
         return false;
      }
      long key = seed * 0x9E3779B97F4A7C15L ^ p.id();
      Boolean known = KNOWN.get(key);
      if (known == null) {
         int x = (int)p.siteX();
         int z = (int)p.siteZ();
         float t = StillLifeClimateBridge.seaLevelTemperature(x, z);
         float h = StillLifeClimateBridge.humidity(x, 100, z);
         // the lowland and highland erosion of the biome set there
         float e = (float)StillLifeClimateBridge.lowlandErosion(x, z);
         known = false;
         for (Box b : boxes) {
            if (t >= b.t0 && t <= b.t1 && h >= b.h0 && h <= b.h1 && e >= b.e0 && e <= b.e1) {
               known = true;
               break;
            }
         }
         KNOWN.put(key, known);
      }
      return known;
   }
}
