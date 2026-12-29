package slimeknights.tconstruct.common.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import slimeknights.tconstruct.shared.TinkerAttributes;

/** Applies the swim speed attribute */
@Mixin(LivingEntity.class)
public class SwimSpeedMixin {
  @ModifyArg(method = "travelInWater", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"), index = 0)
  private float tconstruct$swimSpeed(float speed) {
    LivingEntity self = (LivingEntity)(Object)this;
    if (self.getAttributes().hasAttribute(TinkerAttributes.SWIM_SPEED.holder())) {
      return speed * (float)self.getAttributeValue(TinkerAttributes.SWIM_SPEED.holder());
    }
    return speed;
  }
}
