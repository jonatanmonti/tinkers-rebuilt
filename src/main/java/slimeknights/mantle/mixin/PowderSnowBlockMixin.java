package slimeknights.mantle.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Item hook to walk on powder snow */
@Mixin(PowderSnowBlock.class)
public class PowderSnowBlockMixin {
  @Inject(method = "canEntityWalkOnPowderSnow", at = @At("RETURN"), cancellable = true)
  private static void mantle$walk(Entity entity, CallbackInfoReturnable<Boolean> cir) {
    if (!cir.getReturnValueZ() && entity instanceof LivingEntity living) {
      ItemStack boots = living.getItemBySlot(EquipmentSlot.FEET);
      if (!boots.isEmpty() && boots.getItem().canWalkOnPowderedSnow(boots, living)) {
        cir.setReturnValue(true);
      }
    }
  }
}
