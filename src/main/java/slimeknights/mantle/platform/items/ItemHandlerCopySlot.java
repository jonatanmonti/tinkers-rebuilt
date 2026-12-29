package slimeknights.mantle.platform.items;

import net.minecraft.world.item.ItemStack;

/** Slot which hands out copies of the stack in the handler, for handlers which do not support changing the stack in place */
public class ItemHandlerCopySlot extends SlotItemHandler {
  private ItemStack cached = ItemStack.EMPTY;

  public ItemHandlerCopySlot(IItemHandler itemHandler, int index, int x, int y) {
    super(itemHandler, index, x, y);
  }

  @Override
  public ItemStack getItem() {
    cached = super.getItem().copy();
    return cached;
  }

  @Override
  public void set(ItemStack stack) {
    super.set(stack.copy());
    cached = stack;
  }

  @Override
  public void setChanged() {
    // the returned copy may have been modified in place
    if (!ItemStack.matches(cached, getItemHandler().getStackInSlot(index))) {
      ((IItemHandlerModifiable) getItemHandler()).setStackInSlot(index, cached.copy());
    }
    super.setChanged();
  }
}
