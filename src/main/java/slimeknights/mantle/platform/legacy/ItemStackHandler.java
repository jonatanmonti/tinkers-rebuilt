package slimeknights.mantle.platform.legacy;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.platform.common.StackNbt;
import slimeknights.mantle.platform.items.IItemHandlerModifiable;

/** Item handler over a list of stacks */
public class ItemStackHandler implements IItemHandlerModifiable, INBTSerializable<CompoundTag> {
  protected NonNullList<ItemStack> stacks;

  public ItemStackHandler() {
    this(1);
  }

  public ItemStackHandler(int size) {
    this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  public void setSize(int size) {
    this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
  }

  @Override
  public void setStackInSlot(int slot, ItemStack stack) {
    stacks.set(slot, stack);
    onContentsChanged(slot);
  }

  @Override
  public int getSlots() {
    return stacks.size();
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    return stacks.get(slot);
  }

  @Override
  public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
    if (stack.isEmpty()) {
      return ItemStack.EMPTY;
    }
    if (!isItemValid(slot, stack)) {
      return stack;
    }
    ItemStack existing = stacks.get(slot);
    int limit = getStackLimit(slot, stack);
    if (!existing.isEmpty()) {
      if (!ItemStack.isSameItemSameComponents(stack, existing)) {
        return stack;
      }
      limit -= existing.getCount();
    }
    if (limit <= 0) {
      return stack;
    }
    boolean reached = stack.getCount() > limit;
    if (!simulate) {
      if (existing.isEmpty()) {
        stacks.set(slot, reached ? stack.copyWithCount(limit) : stack.copy());
      } else {
        existing.grow(reached ? limit : stack.getCount());
      }
      onContentsChanged(slot);
    }
    return reached ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
  }

  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    ItemStack existing = stacks.get(slot);
    if (amount <= 0 || existing.isEmpty()) {
      return ItemStack.EMPTY;
    }
    int extract = Math.min(amount, existing.getMaxStackSize());
    if (existing.getCount() <= extract) {
      if (simulate) {
        return existing.copy();
      }
      stacks.set(slot, ItemStack.EMPTY);
      onContentsChanged(slot);
      return existing;
    }
    if (!simulate) {
      stacks.set(slot, existing.copyWithCount(existing.getCount() - extract));
      onContentsChanged(slot);
    }
    return existing.copyWithCount(extract);
  }

  @Override
  public int getSlotLimit(int slot) {
    return 64;
  }

  protected int getStackLimit(int slot, ItemStack stack) {
    return Math.min(getSlotLimit(slot), stack.getMaxStackSize());
  }

  @Override
  public boolean isItemValid(int slot, ItemStack stack) {
    return true;
  }

  @Override
  public CompoundTag serializeNBT() {
    Provider registries = SafeClientAccess.getRegistryAccess();
    ListTag list = new ListTag();
    for (int i = 0; i < stacks.size(); i++) {
      if (!stacks.get(i).isEmpty()) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Slot", i);
        list.add(StackNbt.save(stacks.get(i), registries, tag));
      }
    }
    CompoundTag nbt = new CompoundTag();
    nbt.put("Items", list);
    nbt.putInt("Size", stacks.size());
    return nbt;
  }

  @Override
  public void deserializeNBT(CompoundTag nbt) {
    Provider registries = SafeClientAccess.getRegistryAccess();
    setSize(nbt.getIntOr("Size", stacks.size()));
    ListTag list = nbt.getListOrEmpty("Items");
    for (int i = 0; i < list.size(); i++) {
      CompoundTag tag = list.getCompoundOrEmpty(i);
      int slot = tag.getIntOr("Slot", -1);
      if (slot >= 0 && slot < stacks.size()) {
        stacks.set(slot, StackNbt.parse(registries, tag));
      }
    }
    onLoad();
  }

  protected void onLoad() {}

  protected void onContentsChanged(int slot) {}
}
