package slimeknights.mantle.recipe.cooking;

import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.ItemStackTemplate;
import lombok.Getter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.recipe.MantleRecipes;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.mantle.recipe.helper.LoadableRecipeSerializer;

/** Extension of {@link CampfireCookingRecipe} to support {@link ItemOutput} */
@Getter
public class CampfireResultRecipe extends CampfireCookingRecipe implements CookingResultRecipe {
  public static LoadableField<Integer, AbstractCookingRecipe> COOKING_TIME_FIELD = IntLoadable.FROM_ONE.defaultField("cooking_time", 600, true, AbstractCookingRecipe::cookingTime);
  public static final RecordLoadable<CampfireResultRecipe> LOADABLE = RecordLoadable.create(
    LoadableRecipeSerializer.RECIPE_GROUP, CookingResultRecipe.CATEGORY_FIELD,
    Loadables.ITEM_INGREDIENT_NONEMPTY.requiredField("ingredient", SingleItemRecipe::input),
    RESULT_FIELD, EXPERIENCE_FIELD, COOKING_TIME_FIELD,
    CampfireResultRecipe::new);

  private final ItemOutput result;
  public CampfireResultRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemOutput result, float experience, int cookingTime) {
    super(new CommonInfo(true), new CookingBookInfo(category, group), ingredient, CookingResultRecipe.PLACEHOLDER, experience, cookingTime);
    this.result = result;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})  // vanilla has the exact class in the generic
  @Override
  public RecipeSerializer getSerializer() {
    return MantleRecipes.CAMPFIRE.get();
  }

  @Override
  protected ItemStackTemplate result() {
    return ItemStackTemplate.fromNonEmptyStack(result.get());
  }

  @Override
  public ItemStack assemble(SingleRecipeInput input) {
    return result.copy();
  }
}
