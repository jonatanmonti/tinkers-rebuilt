package slimeknights.mantle.platform.inject;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Lets each effect instance choose the items which cure it. Implemented by a mixin */
public interface EffectExtension {
  default void setCurativeItems(List<ItemStack> items) {
    throw new AssertionError("Implemented by mixin");
  }

  default boolean isCurativeItem(ItemStack stack) {
    throw new AssertionError("Implemented by mixin");
  }

  /** Gets a copy of the items curing this effect */
  default List<ItemStack> getCurativeItems() {
    throw new AssertionError("Implemented by mixin");
  }
}
