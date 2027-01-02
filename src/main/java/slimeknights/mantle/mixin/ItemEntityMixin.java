package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.fluids.FluidPhysics;

/** Items float in our fluids */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
  @Shadow
  private void setUnderwaterMovement() {}

  @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;applyGravity()V"))
  private void mantle$float(ItemEntity self, Operation<Void> original) {
    if (FluidPhysics.getHeight(self) > 0.1) {
      setUnderwaterMovement();
    } else {
      original.call(self);
    }
  }
}
