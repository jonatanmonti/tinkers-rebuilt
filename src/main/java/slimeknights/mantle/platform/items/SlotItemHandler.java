package slimeknights.mantle.platform.items;

import lombok.Getter;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Menu slot backed by an item handler */
public class SlotItemHandler extends Slot {
  private static final Container EMPTY = new SimpleContainer(0);
  @Getter
  private final IItemHandler itemHandler;
  protected final int index;

  public SlotItemHandler(IItemHandler itemHandler, int index, int x, int y) {
    this(itemHandler, index, x, y, Section.INPUT);
  }

  public SlotItemHandler(IItemHandler itemHandler, int index, int x, int y, Section section) {
    super(EMPTY, index, x, y, section);
    this.itemHandler = itemHandler;
    this.index = index;
  }

  @Override
  public boolean mayPlace(ItemStack stack) {
    return !stack.isEmpty() && itemHandler.isItemValid(index, stack);
  }

  @Override
  public ItemStack getItem() {
    return itemHandler.getStackInSlot(index);
  }

  @Override
  public void set(ItemStack stack) {
    ((IItemHandlerModifiable) itemHandler).setStackInSlot(index, stack);
    setChanged();
  }

  @Override
  public void onQuickCraft(ItemStack oldStack, ItemStack newStack) {}

  @Override
  public int getMaxStackSize() {
    return itemHandler.getSlotLimit(index);
  }

  @Override
  public int getMaxStackSize(ItemStack stack) {
    return Math.min(stack.getMaxStackSize(), getMaxStackSize());
  }

  @Override
  public boolean mayPickup(Player player) {
    return !itemHandler.extractItem(index, 1, true).isEmpty();
  }

  @Override
  public ItemStack remove(int amount) {
    return itemHandler.extractItem(index, amount, false);
  }
}
