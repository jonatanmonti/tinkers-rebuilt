package slimeknights.mantle.platform.legacy;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** Recipe input with just one item */
public interface ISingleStackContainer extends RecipeInput {
  ItemStack getStack();

  @Override
  default ItemStack getItem(int index) {
    return index == 0 ? getStack() : ItemStack.EMPTY;
  }

  @Override
  default int size() {
    return 1;
  }

  @Override
  default boolean isEmpty() {
    return getStack().isEmpty();
  }
}
