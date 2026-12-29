package slimeknights.mantle.mixin.inject;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.inject.ArrowExtension;

/** Lets arrows have knockback without an enchanted weapon */
@Mixin(AbstractArrow.class)
public abstract class ArrowExtensionMixin implements ArrowExtension {
  @Unique
  private int mantle$knockback = 0;

  @Override
  public int getKnockback() {
    return mantle$knockback;
  }

  @Override
  public void setKnockback(int knockback) {
    this.mantle$knockback = knockback;
  }

  @Inject(method = "doKnockback", at = @At("TAIL"))
  private void mantle$knockback(LivingEntity target, DamageSource source, CallbackInfo info) {
    if (mantle$knockback > 0) {
      double resistance = Math.max(0, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
      Vec3 movement = ((AbstractArrow) (Object) this).getDeltaMovement().multiply(1, 0, 1).normalize().scale(mantle$knockback * 0.6 * resistance);
      if (movement.lengthSqr() > 0) {
        target.push(movement.x, 0.1, movement.z);
      }
    }
  }
}
