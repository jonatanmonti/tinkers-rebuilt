package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import slimeknights.mantle.platform.fluids.FluidPhysics;
import slimeknights.mantle.platform.fluids.FluidPhysics.Contact;

/** Keeps track of our fluids touching the entity */
@Mixin(Entity.class)
public abstract class EntityFluidMixin implements FluidPhysics.Holder {
  @Unique
  private Contact mantle$fluidContact;

  @Shadow
  protected abstract void playEntityOnFireExtinguishedSound();

  @Override
  public Contact mantle$getFluidContact() {
    return mantle$fluidContact;
  }

  @ModifyReturnValue(method = "updateFluidInteraction", at = @At("RETURN"))
  private boolean mantle$updateFluids(boolean inFluid) {
    Entity self = (Entity)(Object)this;
    mantle$fluidContact = inFluid ? FluidPhysics.update(self, self.isPushedByFluid()) : null;
    if (mantle$fluidContact != null) {
      self.fallDistance *= 0.5;
      if (!self.level().isClientSide() && self.isOnFire() && mantle$fluidContact.type().isCanExtinguish()) {
        self.clearFire();
        playEntityOnFireExtinguishedSound();
      }
    }
    return inFluid;
  }

  @ModifyExpressionValue(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isInWater()Z"))
  private boolean mantle$keepSwimming(boolean inWater) {
    return inWater || FluidPhysics.canSwim((Entity)(Object)this);
  }

  @ModifyExpressionValue(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isUnderWater()Z"))
  private boolean mantle$startSwimming(boolean underWater) {
    return underWater || FluidPhysics.canStartSwimming((Entity)(Object)this);
  }

  @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
  private boolean mantle$swimmableFluid(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
    return original.call(state, tag) || FluidPhysics.canStartSwimming((Entity)(Object)this);
  }

  @ModifyExpressionValue(method = "isVisuallyCrawling", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isInWater()Z"))
  private boolean mantle$notCrawling(boolean inWater) {
    return inWater || FluidPhysics.canSwim((Entity)(Object)this);
  }
}
