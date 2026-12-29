package slimeknights.mantle.mixin;

import net.minecraft.server.ReloadableServerResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.data.ContextReloadListener;

/** Runs our datapack listeners as soon as they can create item stacks and use tags */
@Mixin(ReloadableServerResources.class)
public class ReloadableServerResourcesMixin {
  @Inject(method = "updateComponentsAndStaticRegistryTags", at = @At("TAIL"))
  private void mantle$runListeners(CallbackInfo ci) {
    ContextReloadListener.runDeferred();
  }
}
