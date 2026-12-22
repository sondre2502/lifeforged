package stilllife.ftfbridge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import stilllife.ftfbridge.StillLifeFtfBridge;

/**
 * Nature's Spirit adds its own biomes and ground rules to the overworld through Lithostitched, with no setting to turn that
 * off. They would replace Still Life's biomes in places, and with Still Life Naturalized the world does not generate ("Feature
 * order cycle found"). Its blocks, trees and plants are not affected.
 */
@Pseudo
@Mixin(
   targets = {
      "net.hibiscus.natures_spirit.compat.lithostitched.LithostitchedSetup",
      "net.hibiscus.naturespirit.compat.lithostitched.LithostitchedSetup" // before 2.4
   },
   remap = false
)
abstract class NaturesSpiritBiomesMixin {
   @Inject(method = "registerLithostitchedBiomes", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private static void stilllife$keepBiomesOut(CallbackInfo ci) {
      if (StillLifeFtfBridge.enabled()) {
         ci.cancel();
      }
   }
}
