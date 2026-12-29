package slimeknights.mantle.platform.legacy;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.items.IItemHandlerModifiable;

/** Item handler over a side of a container */
public class SidedInvWrapper implements IItemHandlerModifiable {
  private final WorldlyContainer container;
  private final Direction side;

  public SidedInvWrapper(WorldlyContainer container, Direction side) {
    this.container = container;
    this.side = side;
  }

  @Override
  public int getSlots() {
    return container.getSlotsForFace(side).length;
  }

  /** Gets the slot in the container, or -1 if invalid */
  private int slot(int slot) {
    int[] slots = container.getSlotsForFace(side);
    return slot >= 0 && slot < slots.length ? slots[slot] : -1;
  }

  @Override
  public ItemStack getStackInSlot(int index) {
    int slot = slot(index);
    return slot == -1 ? ItemStack.EMPTY : container.getItem(slot);
  }

  @Override
  public void setStackInSlot(int index, ItemStack stack) {
    int slot = slot(index);
    if (slot != -1) {
      container.setItem(slot, stack);
    }
  }

  @Override
  public ItemStack insertItem(int index, ItemStack stack, boolean simulate) {
    int slot = slot(index);
    if (stack.isEmpty() || slot == -1 || !container.canPlaceItemThroughFace(slot, stack, side) || !container.canPlaceItem(slot, stack)) {
      return stack;
    }
    ItemStack existing = container.getItem(slot);
    if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) {
      return stack;
    }
    int inserted = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), container.getMaxStackSize()) - existing.getCount());
    if (inserted <= 0) {
      return stack;
    }
    if (!simulate) {
      container.setItem(slot, stack.copyWithCount(existing.getCount() + inserted));
      container.setChanged();
    }
    return stack.getCount() == inserted ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
  }

  @Override
  public ItemStack extractItem(int index, int amount, boolean simulate) {
    int slot = slot(index);
    if (amount <= 0 || slot == -1) {
      return ItemStack.EMPTY;
    }
    ItemStack existing = container.getItem(slot);
    if (existing.isEmpty() || !container.canTakeItemThroughFace(slot, existing, side)) {
      return ItemStack.EMPTY;
    }
    int extracted = Math.min(amount, existing.getCount());
    if (simulate) {
      return existing.copyWithCount(extracted);
    }
    ItemStack result = container.removeItem(slot, extracted);
    container.setChanged();
    return result;
  }

  @Override
  public int getSlotLimit(int slot) {
    return container.getMaxStackSize();
  }

  @Override
  public boolean isItemValid(int index, ItemStack stack) {
    int slot = slot(index);
    return slot != -1 && container.canPlaceItem(slot, stack);
  }
}
