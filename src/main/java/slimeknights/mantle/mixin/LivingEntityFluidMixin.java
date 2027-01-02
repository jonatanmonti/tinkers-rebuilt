package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.fluids.FluidPhysics;

/** Movement and breathing inside our fluids, which works like water */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFluidMixin {
  @ModifyExpressionValue(method = "travelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"))
  private boolean mantle$moveLikeWater(boolean inWater) {
    return inWater || FluidPhysics.isInside((LivingEntity)(Object)this);
  }

  @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
  private boolean mantle$drown(boolean inWater) {
    return inWater || FluidPhysics.isDrowning((LivingEntity)(Object)this);
  }

  /** Breathing water does not help with other fluids */
  @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBreatheUnderwater()Z"))
  private boolean mantle$breathe(boolean canBreathe) {
    return canBreathe && !FluidPhysics.isDrowning((LivingEntity)(Object)this);
  }
}
