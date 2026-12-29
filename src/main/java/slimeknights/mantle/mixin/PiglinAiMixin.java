package slimeknights.mantle.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Item hook to be safe from piglins */
@Mixin(PiglinAi.class)
public class PiglinAiMixin {
  @Inject(method = "isWearingSafeArmor", at = @At("RETURN"), cancellable = true)
  private static void mantle$safeArmor(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
    if (!cir.getReturnValueZ()) {
      for (EquipmentSlot slot : EquipmentSlotGroup.ARMOR) {
        ItemStack stack = entity.getItemBySlot(slot);
        if (!stack.isEmpty() && stack.getItem().makesPiglinsNeutral(stack, entity)) {
          cir.setReturnValue(true);
          return;
        }
      }
    }
  }
}
