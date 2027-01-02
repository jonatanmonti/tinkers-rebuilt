package slimeknights.mantle.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets our items refuse enchanted books in the anvil */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends AbstractContainerMenu {
  @Shadow @Final
  private DataSlot cost;

  protected AnvilMenuMixin(MenuType<?> type, int id) {
    super(type, id);
  }

  @Inject(method = "createResult", at = @At("TAIL"))
  private void mantle$refuseBooks(CallbackInfo info) {
    ItemStack input = getSlot(AnvilMenu.INPUT_SLOT).getItem();
    ItemStack book = getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
    if (!input.isEmpty() && book.has(DataComponents.STORED_ENCHANTMENTS) && !input.getItem().isBookEnchantable(input, book)) {
      getSlot(AnvilMenu.RESULT_SLOT).set(ItemStack.EMPTY);
      cost.set(0);
    }
  }
}
