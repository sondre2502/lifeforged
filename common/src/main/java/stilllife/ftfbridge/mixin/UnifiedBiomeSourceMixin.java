package stilllife.ftfbridge.mixin;

import etcodehome.freeterraforged.world.worldgen.runtime.UnifiedBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import stilllife.ftfbridge.StillLifeClimateBridge;

/**
 * The biome search that places strongholds when a world loads: 128 areas far from each other. With exact terrain heights
 * every area is eroded for it, which kept new worlds at 0% for a minute or more. Optional: without it that wait is back.
 */
@Mixin(value = UnifiedBiomeSource.class, remap = false)
abstract class UnifiedBiomeSourceMixin {
   /** The body of resolveHorizontal's parallel loop, whatever number the compiler gave it. */
   private static final String SEARCH = "name=/^lambda\\$resolveHorizontal\\$\\d+$/";

   @Inject(method = SEARCH, at = @At("HEAD"), remap = false, require = 0)
   private static void stilllife$quickSearch(CallbackInfo ci) {
      StillLifeClimateBridge.quickSearch(true);
   }

   @Inject(method = SEARCH, at = @At("RETURN"), remap = false, require = 0)
   private static void stilllife$exactAgain(CallbackInfo ci) {
      StillLifeClimateBridge.quickSearch(false);
   }
}
