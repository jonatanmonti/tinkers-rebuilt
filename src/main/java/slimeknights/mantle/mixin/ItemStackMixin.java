package slimeknights.mantle.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Copies the tag along with the stack, as our items change it in place */
@Mixin(ItemStack.class)
public class ItemStackMixin {
  @Inject(method = "copy", at = @At("RETURN"))
  private void mantle$copyTag(CallbackInfoReturnable<ItemStack> info) {
    ItemStack copy = info.getReturnValue();
    if (!copy.isEmpty()) {
      CustomData data = copy.get(DataComponents.CUSTOM_DATA);
      if (data != null && data != CustomData.EMPTY) {
        copy.set(DataComponents.CUSTOM_DATA, new CustomData(data.tag.copy()));
      }
    }
  }
}
