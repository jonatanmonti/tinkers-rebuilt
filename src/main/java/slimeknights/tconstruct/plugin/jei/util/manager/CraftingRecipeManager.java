package slimeknights.tconstruct.plugin.jei.util.manager;

import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import slimeknights.tconstruct.library.recipe.tinkerstation.IDisplayCraftingTinkering;
import slimeknights.tconstruct.plugin.jei.JEIPlugin;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Recipe manager for tools changed in the crafting table, as JEI needs those recipes along with an ID */
public class CraftingRecipeManager implements ISimpleRecipeManagerPlugin<RecipeHolder<CraftingRecipe>> {
  private final SimpleItemRecipeManager<IDisplayCraftingTinkering> manager;
  private final Map<IDisplayCraftingTinkering,RecipeHolder<CraftingRecipe>> holders = new IdentityHashMap<>();

  public CraftingRecipeManager(IIngredientManager ingredientManager, List<IDisplayCraftingTinkering> recipes) {
    manager = new SimpleItemRecipeManager<>(ingredientManager, recipes);
    // start by a high number to not repeat the ID from those we always show
    int index = 10000;
    for (IDisplayCraftingTinkering recipe : recipes) {
      holders.put(recipe, JEIPlugin.holder(recipe, index++));
    }
  }

  private List<RecipeHolder<CraftingRecipe>> wrap(List<IDisplayCraftingTinkering> recipes) {
    return recipes.stream().map(holders::get).toList();
  }

  @Override
  public boolean isHandledInput(ITypedIngredient<?> input) {
    return manager.isHandledInput(input);
  }

  @Override
  public boolean isHandledOutput(ITypedIngredient<?> output) {
    return manager.isHandledOutput(output);
  }

  @Override
  public List<RecipeHolder<CraftingRecipe>> getRecipesForInput(ITypedIngredient<?> input) {
    return wrap(manager.getRecipesForInput(input));
  }

  @Override
  public List<RecipeHolder<CraftingRecipe>> getRecipesForOutput(ITypedIngredient<?> output) {
    return wrap(manager.getRecipesForOutput(output));
  }

  @Override
  public List<RecipeHolder<CraftingRecipe>> getAllRecipes() {
    return wrap(manager.getAllRecipes());
  }
}
