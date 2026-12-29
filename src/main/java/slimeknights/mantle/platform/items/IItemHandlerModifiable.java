package slimeknights.mantle.platform.items;

import net.minecraft.world.item.ItemStack;

/** Inventory where slots can be directly replaced */
public interface IItemHandlerModifiable extends IItemHandler {
  void setStackInSlot(int slot, ItemStack stack);
}
