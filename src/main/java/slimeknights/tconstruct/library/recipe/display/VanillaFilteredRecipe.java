package slimeknights.tconstruct.library.recipe.display;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.Recipe;
import slimeknights.mantle.platform.legacy.RecipeLookup;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Interface for vanilla recipes to allow them to expose filtered recipes. Used since JEI will not filter the list to remove filtered recipes from the recipe manager. */
public interface VanillaFilteredRecipe<T extends FilteredRecipe> {
  /**
   * Gets a list of filtered recipes for adding to a recipe manager plugin.
   * @return  List of recipes
   * @param access  Registry access instance
   */
  List<T> getFilteredRecipes(HolderLookup.Provider access);


  /** Gets a  modifiable list of filtered recipes matching the given recipe type. */
  static <T extends FilteredRecipe, C extends net.minecraft.world.item.crafting.RecipeInput, R extends Recipe<C>> List<T> getRecipes(HolderLookup.Provider access, RecipeLookup manager, RecipeType<R> type, Class<T> recipeClass) {
    return manager.getAllRecipesFor(type).stream()
      .flatMap(recipe -> recipe instanceof VanillaFilteredRecipe<?> filtered ? filtered.getFilteredRecipes(access).stream() : Stream.empty())
      .filter(recipeClass::isInstance).map(recipeClass::cast).collect(Collectors.toList());
  }
}
