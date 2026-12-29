package slimeknights.mantle.platform.legacy;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.items.IItemHandler;

/** Helpers to move items */
public class ItemHandlerHelper {
  private ItemHandlerHelper() {}

  public static ItemStack copyStackWithSize(ItemStack stack, int size) {
    return size <= 0 ? ItemStack.EMPTY : stack.copyWithCount(size);
  }

  public static boolean canItemStacksStack(ItemStack a, ItemStack b) {
    return !a.isEmpty() && ItemStack.isSameItemSameComponents(a, b);
  }

  /** Inserts the stack into the first slots possible, returns what does not fit */
  public static ItemStack insertItem(IItemHandler handler, ItemStack stack, boolean simulate) {
    for (int i = 0; i < handler.getSlots() && !stack.isEmpty(); i++) {
      stack = handler.insertItem(i, stack, simulate);
    }
    return stack;
  }

  public static void giveItemToPlayer(Player player, ItemStack stack) {
    giveItemToPlayer(player, stack, -1);
  }

  /** Gives the item to the player, dropping it if it does not fit */
  public static void giveItemToPlayer(Player player, ItemStack stack, int preferredSlot) {
    if (stack.isEmpty() || player.level().isClientSide()) {
      return;
    }
    ItemStack remainder = stack.copy();
    if (preferredSlot >= 0 && player.getInventory().getItem(preferredSlot).isEmpty()) {
      player.getInventory().setItem(preferredSlot, remainder);
      return;
    }
    if (!player.getInventory().add(remainder) && !remainder.isEmpty()) {
      ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), remainder);
      entity.setPickUpDelay(40);
      entity.setDeltaMovement(entity.getDeltaMovement().multiply(0, 1, 0));
      player.level().addFreshEntity(entity);
    }
  }
}
