package stilllife.ftfbridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import etcodehome.freeterraforged.world.worldgen.biome.DeterministicParameterIndex;
import etcodehome.freeterraforged.world.worldgen.cell.heightmap.Heightmap;
import etcodehome.freeterraforged.world.worldgen.cell.heightmap.Levels;
import etcodehome.freeterraforged.world.worldgen.cell.heightmap.WorldLookup;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import stilllife.ftfbridge.BridgeHooks;

/**
 * FreeTerraForged re-picks some biomes after the climate lookup (TerrainBiomeRoleSelection.resolve). Two of these need Still
 * Life's view; both hooks are optional (skipped if FTF changes this code).
 *
 * <p>Wetland water (1.0.0027+) keeps the biome chosen there only if it counts as a wetland ({@code WetlandBiomeTags.isWetland}:
 * swamp/wetland tags or a name with swamp, marsh, bog, fen...). Still Life's other wetland-climate biomes (muskegs, floodplain,
 * flooded prairie, salt lake...; tag stilllife_ftf_bridge:wetland_biomes) count too.
 *
 * <p>Lakes: FTF turns the biome of all lake water into a river biome, salt lakes included; those stay salt lakes.
 *
 * <p>Shorelines (1.0.0046+): where an ocean biome would reach dry land, FTF looks up the land biome of the nearest dry block, but
 * from its own climate numbers, not through the sampler Lifeforged translates. Along every coast that gave a few blocks of a
 * biome from another climate (latitude and biome set ignored). The lookup now gets the translated climate of that block.
 */
@Mixin(targets = "etcodehome.freeterraforged.world.worldgen.runtime.TerrainBiomeRoleSelection", remap = false)
abstract class TerrainBiomeRoleSelectionMixin {
   @WrapOperation(
      method = "resolve",
      at = @At(
         value = "INVOKE",
         target = "Letcodehome/freeterraforged/world/worldgen/biome/WetlandBiomeTags;isWetland(Ljava/lang/Object;)Z"
      ),
      require = 0
   )
   private boolean stilllife$keepWetlandBiome(Object selected, Operation<Boolean> original) {
      return original.call(selected) || BridgeHooks.keepsWetlandBiome(selected);
   }

   @WrapOperation(
      method = "resolve",
      at = @At(
         value = "INVOKE",
         target = "Letcodehome/freeterraforged/world/worldgen/runtime/TerrainBiomeRoleSelection;resolveCoastalOceanQuart"
      ),
      require = 0
   )
   private Holder<Biome> stilllife$shoreSampler(
      WorldLookup lookup, Heightmap heightmap, Levels levels, int quartX, int quartZ, DeterministicParameterIndex<Holder<Biome>> candidates,
      Operation<Holder<Biome>> original, @Local(argsOnly = true) Sampler sampler
   ) {
      BridgeHooks.enterShore(sampler);
      try {
         return original.call(lookup, heightmap, levels, quartX, quartZ, candidates);
      } finally {
         BridgeHooks.leaveShore();
      }
   }

   /** FTF gives every lake a river biome; a lake in a salt lake climate stays a salt lake. */
   @ModifyReturnValue(method = "resolve", at = @At("RETURN"), require = 0)
   private Holder<Biome> stilllife$keepSaltLake(Holder<Biome> picked, @Local(argsOnly = true) Holder<Biome> selected) {
      return picked != selected && BridgeHooks.saltLake(selected) ? selected : picked;
   }

   @WrapOperation(
      method = "resolveCoastalOceanQuart",
      at = @At(value = "INVOKE", target = "Letcodehome/freeterraforged/world/worldgen/biome/DeterministicParameterIndex;findValue"),
      require = 0
   )
   private static Object stilllife$translateShore(
      DeterministicParameterIndex<?> candidates, TargetPoint target, Operation<Object> original,
      @Local(name = "bestX") int bestX, @Local(name = "bestZ") int bestZ
   ) {
      return original.call(candidates, BridgeHooks.shoreClimate(target, bestX, bestZ));
   }
}
