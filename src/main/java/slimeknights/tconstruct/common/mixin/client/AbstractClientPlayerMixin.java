package slimeknights.tconstruct.common.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.tools.client.ToolClientEvents;

/** Zoom from modifiers */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
  @ModifyReturnValue(method = "getFieldOfViewModifier", at = @At("TAIL"))
  private float tconstruct$fov(float fov, @Local(argsOnly = true) float effectScale) {
    return ToolClientEvents.modifyFov((AbstractClientPlayer)(Object)this, fov, effectScale);
  }
}
