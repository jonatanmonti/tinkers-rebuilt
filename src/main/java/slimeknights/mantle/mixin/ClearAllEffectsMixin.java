package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Milk keeps the effects which are not cured by it */
@Mixin(ClearAllStatusEffectsConsumeEffect.class)
public class ClearAllEffectsMixin {
  @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
  private boolean mantle$keepEffects(LivingEntity entity, Operation<Boolean> original) {
    ItemStack milk = new ItemStack(Items.MILK_BUCKET);
    if (entity.level().isClientSide() || entity.getActiveEffects().stream().allMatch(effect -> effect.isCurativeItem(milk))) {
      return original.call(entity);
    }
    return entity.curePotionEffects(milk);
  }
}
