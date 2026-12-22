package stilllife.ftfbridge;

import etcodehome.freeterraforged.world.worldgen.cell.Cell;
import etcodehome.freeterraforged.world.worldgen.cell.heightmap.Levels;
import etcodehome.freeterraforged.world.worldgen.feature.ScreeFeature;

/** Entry points for the bridge's mixins into FreeTerraForged (mixin classes cannot share code directly). */
public final class BridgeHooks {

   private BridgeHooks() {
   }

   // ---------------------------------------------------------------- snow layers and ground cover

   /** True when the world uses natural_snow_layers (FTF's own smoothing is then skipped). */
   public static boolean naturalSnowLayers() {
      return NaturalSnow.active(WorldLock.activeSettings());
   }

   /** The bridge's snow layer pass, after FTF's snow decorator on one chunk. */
   public static void naturalSnow(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos origin, boolean coverPlants, ScreeFeature.Config config) {
      if (!naturalSnowLayers()) {
         return;
      }
      if (MountainSnow.active(WorldLock.activeSettings()) && !StillLifeClimateBridge.screeDecorator()) {
         // presets with FreeTerraForged's erosion decorator off: mountain_snow's pass (normally at the end of that
         // decorator) runs here instead, before the layers; without the decorator there is no scree under bared snow
         GroundCover.begin(level);
         try {
            MountainSnow.chunk(level, level.getChunk(origin.getX() >> 4, origin.getZ() >> 4));
         } catch (RuntimeException | LinkageError e) {
            logOnce("mountain snow", e);
         } finally {
            GroundCover.end();
         }
      }
      try {
         NaturalSnow.decorate(level, origin, coverPlants, config);
      } catch (RuntimeException | LinkageError e) {
         logOnce("natural snow layers", e);
      }
   }

   /** rock_strata=deep: the regional rock through the chunk's body, at the start of its LIGHT step. */
   public static void deepRock(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.chunk.ChunkAccess chunk) {
      if (!BridgeConfig.enabled()) {
         return;
      }
      try {
         DeepRock.lightStep(level, chunk);
      } catch (RuntimeException | LinkageError e) {
         logOnce("deep rock", e);
      }
   }

   /** Start / end of FTF's erosion decorator on one chunk (ground_cover reads neighbouring terrain through the level). */
   public static void groundCoverBegin(net.minecraft.world.level.WorldGenLevel level) {
      GroundCover.begin(level);
   }

   public static void groundCoverEnd() {
      GroundCover.end();
   }

   /** Painted country's terracotta bands over one chunk, at the end of FTF's erosion decorator. */
   public static void paintedChunk(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos origin) {
      if (!BridgeConfig.enabled()) {
         return;
      }
      try {
         DeepRock.paint(level, level.getChunk(origin.getX() >> 4, origin.getZ() >> 4));
      } catch (RuntimeException | LinkageError e) {
         logOnce("painted country", e);
      }
   }

   /** shores' pass over one chunk, at the end of FTF's erosion decorator. */
   public static void shoresChunk(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos origin) {
      if (!Shores.active(WorldLock.activeSettings())) {
         return;
      }
      try {
         Shores.chunk(level, level.getChunk(origin.getX() >> 4, origin.getZ() >> 4));
      } catch (RuntimeException | LinkageError e) {
         logOnce("shores", e);
      }
   }

   /** mountain_snow's pass over one chunk, at the end of FTF's erosion decorator. */
   public static void mountainSnowChunk(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos origin) {
      if (!MountainSnow.active(WorldLock.activeSettings())) {
         return;
      }
      try {
         MountainSnow.chunk(level, level.getChunk(origin.getX() >> 4, origin.getZ() >> 4));
      } catch (RuntimeException | LinkageError e) {
         logOnce("mountain snow", e);
      }
   }

   /** The erosion decorator's settings and noise for the column it is about to do (kept for the snow pass after it). */
   public static void erosionPass(ScreeFeature.Config config, Levels levels, etcodehome.freeterraforged.world.worldgen.noise.module.Noise rand) {
      GroundCover.pass(config, levels, rand);
   }

   /** True when ground_cover took over this column of FTF's erosion decorator. */
   public static boolean groundCover(
      ScreeFeature.Config config, Levels levels, etcodehome.freeterraforged.world.worldgen.noise.module.Noise rand,
      net.minecraft.world.level.chunk.ChunkAccess chunk, Cell cell, net.minecraft.core.BlockPos.MutableBlockPos pos, int surfaceY
   ) {
      if (!GroundCover.active(WorldLock.activeSettings())) {
         return false;
      }
      try {
         GroundCover.erodeColumn(config, levels, rand, chunk, cell, pos, surfaceY);
         return true;
      } catch (RuntimeException | LinkageError e) {
         logOnce("ground cover", e);
         return false;
      }
   }

   private static final java.util.Set<String> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

   private static void logOnce(String what, Throwable t) {
      if (LOGGED.add(what)) {
         StillLifeFtfBridge.LOG.error("[{}] {} failed (FreeTerraForged changed?); FreeTerraForged's own behaviour is used where it fails", StillLifeFtfBridge.MOD_ID, what, t);
      }
   }

   // ---------------------------------------------------------------- snow

   /**
    * True when FTF's erosion decorator should leave this column alone: a snow top that is not on a cliff. With
    * mountain_snow off the lowest part of a snowy peaks cap is bared in patches here.
    */
   public static boolean keepSnow(ScreeFeature.Config config, net.minecraft.world.level.chunk.ChunkAccess chunk, int x, int y, int z, float steepness) {
      if (!BridgeConfig.enabled()) {
         return false;
      }
      float cliff = config.rockSteepness();
      boolean snow = SnowCaps.isSnow(chunk.getBlockState(new net.minecraft.core.BlockPos(x, y, z))) && steepness <= cliff;
      if (SnowCaps.fadeBare(chunk, x, y, z, cliff > 0.0F ? steepness / cliff : 0.0F) && snow) {
         SnowCaps.bareRock(chunk, x, y, z);
      }
      return snow;
   }

   /** Replacement answer for FTF's snow-layer erosion test, or null to keep FTF's own. */
   public static Boolean snowLayerErosion(ScreeFeature.Config config, float x, float z, float steepness) {
      if (!BridgeConfig.enabled()) {
         return null;
      }
      return steepness > config.rockSteepness() || SnowCaps.bared((int)Math.floor(x), (int)Math.floor(z));
   }

   // ---------------------------------------------------------------- biomes

   /** Reads the biome layout FreeTerraForged places biomes from (it is not changed). */
   public static void biomeLayout(
      etcodehome.freeterraforged.world.worldgen.runtime.BiomeCandidateRoot root, net.minecraft.core.HolderLookup.Provider lookups
   ) {
      if (root != null && BridgeConfig.enabled()) {
         try {
            CaveFloorGuard.layout(root.entries());
         } catch (Throwable t) {
            StillLifeFtfBridge.LOG.error("[{}] could not read the biome layout for the cave floor guard", StillLifeFtfBridge.MOD_ID, t);
         }
         try {
            AlpineCooling.layout(root.entries(), lookups);
         } catch (Throwable t) {
            StillLifeFtfBridge.LOG.error("[{}] could not read the biome layout for mountain cooling; mountain_cooling does nothing", StillLifeFtfBridge.MOD_ID, t);
         }
         try {
            PaintedCountry.layout(root.entries());
         } catch (Throwable t) {
            StillLifeFtfBridge.LOG.error("[{}] could not read the biome layout for painted country; its rock is ordinary stone", StillLifeFtfBridge.MOD_ID, t);
         }
         try {
            CoastalBiomes.layout(root.entries());
         } catch (Throwable t) {
            StillLifeFtfBridge.LOG.error("[{}] could not read the biome layout for coastal biomes; coastal_biomes does nothing", StillLifeFtfBridge.MOD_ID, t);
         }
      }

   }

   // ---------------------------------------------------------------- cave floors

   /** FreeTerraForged's surface rule, with Still Life's ground kept off cave floors when the world has cave_floor_guard on. */
   public static net.minecraft.world.level.levelgen.SurfaceRules.RuleSource caveFloorGuard(net.minecraft.world.level.levelgen.SurfaceRules.RuleSource root) {
      return CaveFloorGuard.apply(root);
   }

   // ---------------------------------------------------------------- shorelines

   /** The sampler of the biome lookup FreeTerraForged's shoreline step runs in (null outside it). */
   private static final ThreadLocal<net.minecraft.world.level.biome.Climate.Sampler> SHORE_SAMPLER = new ThreadLocal<>();

   public static void enterShore(net.minecraft.world.level.biome.Climate.Sampler sampler) {
      SHORE_SAMPLER.set(sampler);
   }

   public static void leaveShore() {
      SHORE_SAMPLER.remove();
   }

   /** Still Life's climate for the dry shore block FreeTerraForged picks a land biome for. */
   public static net.minecraft.world.level.biome.Climate.TargetPoint shoreClimate(
      net.minecraft.world.level.biome.Climate.TargetPoint target, int x, int z
   ) {
      net.minecraft.world.level.biome.Climate.Sampler sampler = SHORE_SAMPLER.get();
      return sampler == null ? target : StillLifeClimateBridge.apply(sampler, target, x >> 2, 0, z >> 2);
   }

   // ---------------------------------------------------------------- wetland biomes

   private static final net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> KEEPS_WETLAND_BIOME = net.minecraft.tags.TagKey.create(
      net.minecraft.core.registries.Registries.BIOME,
      net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(StillLifeFtfBridge.MOD_ID, "wetland_biomes")
   );

   private static final net.minecraft.resources.ResourceLocation SALT_LAKE = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("still_life", "salt_lake");

   /** True for Still Life's salt lake, chosen for one of FTF's lakes. */
   public static boolean saltLake(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
      return BridgeConfig.enabled() && biome != null && biome.is(SALT_LAKE);
   }

   /** Wetland water keeps a Still Life wetland biome FTF's own wetland test does not recognise. */
   @SuppressWarnings("unchecked")
   public static boolean keepsWetlandBiome(Object biome) {
      return BridgeConfig.enabled()
         && biome instanceof net.minecraft.core.Holder<?> h
         && ((net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>)h).is(KEEPS_WETLAND_BIOME);
   }
}
