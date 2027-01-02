package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps our tools in the hotbar when picking a block, like enchanted ones */
@Mixin(Inventory.class)
public class InventoryMixin {
  @Shadow @Final
  public Player player;

  @WrapOperation(method = "getSuitableHotbarSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEnchanted()Z"))
  private boolean mantle$keepTools(ItemStack stack, Operation<Boolean> original, @Local(ordinal = 1) int index) {
    return original.call(stack) || !stack.isEmpty() && stack.getItem().isNotReplaceableByPickAction(stack, player, index);
  }
}
