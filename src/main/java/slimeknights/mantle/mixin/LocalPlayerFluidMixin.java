package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.fluids.FluidPhysics;

/** Lets the player sprint to swim inside our fluids */
@Mixin(LocalPlayer.class)
public class LocalPlayerFluidMixin {
  @ModifyExpressionValue(method = "canStartSprinting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUnderWater()Z"))
  private boolean mantle$swim(boolean underWater) {
    return underWater || FluidPhysics.canStartSwimming((LocalPlayer)(Object)this);
  }

  @ModifyExpressionValue(method = "shouldStopSwimSprinting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWater()Z"))
  private boolean mantle$keepSwimming(boolean inWater) {
    return inWater || FluidPhysics.canSwim((LocalPlayer)(Object)this);
  }

  /** Sneaking goes down */
  @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWater()Z"))
  private boolean mantle$goDown(boolean inWater) {
    return inWater || FluidPhysics.canSwim((LocalPlayer)(Object)this);
  }
}
