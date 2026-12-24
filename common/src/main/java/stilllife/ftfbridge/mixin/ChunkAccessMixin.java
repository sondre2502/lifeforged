package stilllife.ftfbridge.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.Supplier;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import stilllife.ftfbridge.StillLifeClimateBridge;

/**
 * The biome that decides which caves start in a chunk, asked for every chunk within 8 of a new one (see withoutErosion), and
 * the biomes of the chunk itself, the only ones that need exact heights (see exactly).
 */
@Mixin(ChunkAccess.class)
abstract class ChunkAccessMixin {
   @WrapMethod(method = "carverBiome")
   private BiomeGenerationSettings stilllife$quickCarverBiome(Supplier<BiomeGenerationSettings> biome, Operation<BiomeGenerationSettings> original) {
      return StillLifeClimateBridge.withoutErosion(() -> original.call(biome));
   }

   @WrapMethod(method = "fillBiomesFromNoise")
   private void stilllife$exactBiomes(BiomeResolver resolver, Climate.Sampler sampler, Operation<Void> original) {
      StillLifeClimateBridge.exactly(() -> original.call(resolver, sampler));
   }
}
