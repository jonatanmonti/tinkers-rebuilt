package slimeknights.mantle.platform.items;

import net.minecraft.world.item.ItemStack;

/** Inventory accessed by slot */
public interface IItemHandler {
  int getSlots();
  ItemStack getStackInSlot(int slot);
  /** Returns the remainder */
  ItemStack insertItem(int slot, ItemStack stack, boolean simulate);
  ItemStack extractItem(int slot, int amount, boolean simulate);
  int getSlotLimit(int slot);
  boolean isItemValid(int slot, ItemStack stack);
}
