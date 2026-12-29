package slimeknights.mantle.platform.items;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Wraps a vanilla container */
@Getter
@RequiredArgsConstructor
public class InvWrapper implements IItemHandlerModifiable {
  private final Container inv;

  @Override
  public int getSlots() {
    return inv.getContainerSize();
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    return inv.getItem(slot);
  }

  @Override
  public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
    if (stack.isEmpty()) {
      return ItemStack.EMPTY;
    }
    ItemStack current = inv.getItem(slot);
    int limit = Math.min(stack.getMaxStackSize(), getSlotLimit(slot)) - current.getCount();
    if (limit <= 0 || !current.isEmpty() && !ItemStack.isSameItemSameComponents(stack, current) || !inv.canPlaceItem(slot, stack)) {
      return stack;
    }
    int inserted = Math.min(limit, stack.getCount());
    if (!simulate) {
      setStackInSlot(slot, stack.copyWithCount(current.getCount() + inserted));
    }
    return stack.copyWithCount(stack.getCount() - inserted);
  }

  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    ItemStack current = inv.getItem(slot);
    if (amount <= 0 || current.isEmpty()) {
      return ItemStack.EMPTY;
    }
    if (simulate) {
      return current.copyWithCount(Math.min(current.getCount(), amount));
    }
    ItemStack removed = inv.removeItem(slot, Math.min(current.getCount(), amount));
    inv.setChanged();
    return removed;
  }

  @Override
  public void setStackInSlot(int slot, ItemStack stack) {
    inv.setItem(slot, stack);
    inv.setChanged();
  }

  @Override
  public int getSlotLimit(int slot) {
    return inv.getMaxStackSize();
  }

  @Override
  public boolean isItemValid(int slot, ItemStack stack) {
    return inv.canPlaceItem(slot, stack);
  }
}
