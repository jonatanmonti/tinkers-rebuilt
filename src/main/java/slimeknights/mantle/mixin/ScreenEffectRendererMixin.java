package slimeknights.mantle.mixin;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;
import slimeknights.mantle.client.FluidOverlay;

/** Draws the overlay from our fluids and blocks */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
  @Inject(method = "submit", at = @At("HEAD"))
  private void mantle$overlay(CallbackInfo ci, @Local(argsOnly = true) SubmitNodeCollector collector) {
    FluidOverlay.submit(collector);
  }
}
