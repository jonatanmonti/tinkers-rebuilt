package slimeknights.mantle.platform.legacy;

import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.Comparator;
import slimeknights.mantle.Mantle;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import java.util.List;
import java.util.Optional;

/** Helpers to find recipes */
public class RecipeHelper {
  private RecipeHelper() {}

  /** Gets a recipe by ID, empty if missing or the wrong class */
  public static <C> Optional<C> getRecipe(RecipeLookup recipes, Identifier name, Class<C> clazz) {
    return recipes.byKey(name).filter(clazz::isInstance).map(clazz::cast);
  }

  /** Gets all recipes of the given type which are an instance of the class */
  public static <I extends RecipeInput, T extends Recipe<I>, C> List<C> getRecipes(RecipeLookup recipes, RecipeType<T> type, Class<C> clazz) {
    return recipes.getAllRecipesFor(type).stream().filter(clazz::isInstance).map(clazz::cast).collect(Collectors.toCollection(ArrayList::new));
  }

  /** Gets all recipes of the given type to show them, replacing those which stand for several. Sorted by ID with the multiple ones last */
  public static <I extends RecipeInput, T extends Recipe<I>, C> List<C> getJEIRecipes(HolderLookup.Provider access, RecipeLookup recipes, RecipeType<T> type, Class<C> clazz) {
    return recipes.holders(type).stream()
      .sorted(Comparator.<RecipeHolder<T>,Boolean>comparing(holder -> holder.value() instanceof IMultiRecipe<?>).thenComparing(holder -> holder.id().identifier()))
      .<Object>flatMap(holder -> {
        if (holder.value() instanceof IMultiRecipe<?> multi) {
          try {
            return multi.getRecipes(access).stream();
          } catch (Exception e) {
            Mantle.logger.error("Failed to get the recipes to show for {}", holder.id().identifier(), e);
            return Stream.empty();
          }
        }
        return Stream.of(holder.value());
      })
      .filter(clazz::isInstance).map(clazz::cast).collect(Collectors.toCollection(ArrayList::new));
  }
}
