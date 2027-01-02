package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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

  @Shadow
  protected boolean jumping;

  @Shadow
  protected abstract void jumpInLiquid(TagKey<Fluid> type);

  @Shadow
  protected abstract boolean isAffectedByFluids();

  @ModifyExpressionValue(method = "shouldTravelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInLiquid()Z"))
  private boolean mantle$inFluid(boolean inLiquid) {
    return inLiquid || FluidPhysics.isInside((LivingEntity)(Object)this);
  }

  /** Checks if jumping should swim up */
  private boolean mantle$jumpsInFluid() {
    LivingEntity self = (LivingEntity)(Object)this;
    return jumping && isAffectedByFluids() && !self.isInWater() && !self.isInLava()
      && FluidPhysics.getHeight(self) > (self.onGround() ? self.getFluidJumpThreshold() : 0);
  }

  @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFluidJumpThreshold()D"))
  private void mantle$swimUp(CallbackInfo ci) {
    if (mantle$jumpsInFluid()) {
      jumpInLiquid(FluidTags.WATER);
    }
  }

  @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;jumpFromGround()V"))
  private void mantle$noGroundJump(LivingEntity self, Operation<Void> original) {
    if (!mantle$jumpsInFluid()) {
      original.call(self);
    }
  }
}
