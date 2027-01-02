package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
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
    mantle$fluidContact = inFluid ? FluidPhysics.update(self, false) : null;
    if (mantle$fluidContact != null) {
      if (!self.level().isClientSide() && self.isOnFire() && mantle$fluidContact.type().isCanExtinguish()) {
        self.clearFire();
        playEntityOnFireExtinguishedSound();
      }
    }
    return inFluid;
  }
}
