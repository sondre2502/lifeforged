package stilllife.ftfbridge.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import stilllife.ftfbridge.StillLifeClimateBridge;

/** Whether a structure may start at a place, asked far around new land (see withoutErosion). */
@Mixin(Structure.class)
abstract class StructureMixin {
   @WrapMethod(method = "findValidGenerationPoint")
   private Optional<Structure.GenerationStub> stilllife$quickBiomes(
      Structure.GenerationContext context, Operation<Optional<Structure.GenerationStub>> original
   ) {
      return StillLifeClimateBridge.quickStructures() ? StillLifeClimateBridge.withoutErosion(() -> original.call(context)) : StillLifeClimateBridge.exactly(() -> original.call(context));
   }
}
