package slimeknights.mantle.platform.inject;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.platform.crafting.ICustomIngredient;

/** Lists the stacks of an ingredient */
public interface IngredientExtension {
  default ItemStack[] getItems() {
    Ingredient self = (Ingredient) (Object) this;
    if (self.getCustomIngredient() instanceof ICustomIngredient custom) {
      return custom.getItems().toArray(ItemStack[]::new);
    }
    return self.items().map(ItemStack::new).toArray(ItemStack[]::new);
  }

  /** If true, this ingredient has no custom logic */
  default boolean isVanilla() {
    return ((Ingredient) (Object) this).getCustomIngredient() == null;
  }

  /** If true, this ingredient only depends on the item */
  default boolean isSimple() {
    return !((Ingredient) (Object) this).requiresTesting();
  }
}
