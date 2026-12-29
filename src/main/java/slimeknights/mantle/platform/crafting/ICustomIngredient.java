package slimeknights.mantle.platform.crafting;

import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.stream.Stream;

/** Ingredient with custom matching logic, built on top of the Fabric API one */
public interface ICustomIngredient extends CustomIngredient {
  /** Stacks to display for this ingredient */
  Stream<ItemStack> getItems();

  /** If true, this ingredient only checks the item */
  boolean isSimple();

  IngredientType<?> getType();

  @Override
  default boolean requiresTesting() {
    return !isSimple();
  }

  @Override
  default Stream<Holder<Item>> items() {
    return getItems().map(ItemStack::typeHolder).distinct();
  }

  @Override
  default CustomIngredientSerializer<?> getSerializer() {
    return getType();
  }
}
