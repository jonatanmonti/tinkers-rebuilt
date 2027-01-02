package slimeknights.mantle.recipe;

import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.PlacementInfo;
import slimeknights.mantle.client.SafeClientAccess;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * Extension of {@link Recipe} to set some methods that always set.
 * @param <I>  Input type
 */
public interface ICommonRecipe<I extends RecipeInput> extends Recipe<I> {
  /** Gets the ingredients which are known without a table, used to search the recipes by input */
  default NonNullList<Ingredient> getIngredients() {
    return NonNullList.create();
  }

  /** Gets the result of the recipe for display */
  ItemStack getResultItem(HolderLookup.Provider provider);

  /** Gets the result of the recipe for the given input */
  default ItemStack assemble(I input, HolderLookup.Provider provider) {
    return getResultItem(provider).copy();
  }

  @Override
  default ItemStack assemble(I input) {
    return assemble(input, SafeClientAccess.getRegistryAccess());
  }

  @Override
  default String group() {
    return "";
  }

  @Override
  default boolean showNotification() {
    return false;
  }

  @Override
  default PlacementInfo placementInfo() {
    return PlacementInfo.NOT_PLACEABLE;
  }

  @Override
  default RecipeBookCategory recipeBookCategory() {
    return RecipeBookCategories.CRAFTING_MISC;
  }

  /** @deprecated Means nothing outside crafting tables */
  /**
   * Returns true to hide this recipe from the recipe book. Needed until Forge has proper recipe book support.
   * @return  True
   */
  @Override
  default boolean isSpecial() {
    return true;
  }
}
