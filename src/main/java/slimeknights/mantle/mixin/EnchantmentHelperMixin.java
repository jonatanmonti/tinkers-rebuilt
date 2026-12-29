package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import java.util.Map;

/** Lets items add enchantments that are not in the component */
@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {
  @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
  private static void mantle$level(Holder<Enchantment> enchantment, ItemInstance piece, CallbackInfoReturnable<Integer> cir) {
    if (piece instanceof ItemStack stack && !stack.isEmpty() && stack.getItem().hasStackBehavior()) {
      cir.setReturnValue(stack.getItem().getEnchantmentLevel(stack, enchantment));
    }
  }

  @WrapOperation(method = {"runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V", "hasTag", "getRandomItemWith"},
                 at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
  private static Object mantle$enchantments(ItemStack stack, DataComponentType<?> type, Object defaultValue, Operation<Object> original) {
    ItemEnchantments custom = mantle$custom(stack);
    return custom != null ? custom : original.call(stack, type, defaultValue);
  }

  @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
                 at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
  private static Object mantle$enchantmentsInSlot(ItemStack stack, DataComponentType<?> type, Operation<Object> original) {
    ItemEnchantments custom = mantle$custom(stack);
    return custom != null ? custom : original.call(stack, type);
  }

  private static ItemEnchantments mantle$custom(ItemStack stack) {
    if (!stack.isEmpty() && stack.getItem().hasStackBehavior()) {
      Map<Holder<Enchantment>,Integer> all = stack.getItem().getAllEnchantments(stack);
      if (all != null) {
        ItemEnchantments.Mutable builder = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        all.forEach(builder::set);
        return builder.toImmutable();
      }
    }
    return null;
  }
}
