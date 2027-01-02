package slimeknights.mantle.mixin;

import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents merging two tools with different parts, they are repaired in their own table */
@Mixin(GrindstoneMenu.class)
public class GrindstoneMenuMixin {
  @Inject(method = "mergeItems", at = @At("HEAD"), cancellable = true)
  private void mantle$notRepairable(ItemStack input, ItemStack additional, CallbackInfoReturnable<ItemStack> info) {
    if (input.isDamageableItem() && !input.getItem().isRepairable(input)) {
      info.setReturnValue(ItemStack.EMPTY);
    }
  }
}
