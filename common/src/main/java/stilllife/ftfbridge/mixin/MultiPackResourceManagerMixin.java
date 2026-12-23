package stilllife.ftfbridge.mixin;

import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import stilllife.ftfbridge.slpatch.PatchedStillLife;

/** Where the game puts its data packs together: the original Still Life 0.3 is adapted here, in memory. */
@Mixin(MultiPackResourceManager.class)
abstract class MultiPackResourceManagerMixin {
   @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
   private static List<PackResources> stilllife$adaptStillLife(List<PackResources> packs, PackType type) {
      // also with enabled=false: the original jar is in the data format of a newer Minecraft and cannot load without this
      return PatchedStillLife.patch(type, packs);
   }
}
