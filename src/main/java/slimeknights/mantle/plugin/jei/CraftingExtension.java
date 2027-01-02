package slimeknights.mantle.plugin.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.IExtendableCraftingRecipeCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Way to show a single crafting recipe. JEI has a single extension for all recipes of a class, while ours compute a few things once per recipe */
public interface CraftingExtension {
  /** Width of the recipe, 0 for shapeless */
  default int getWidth() {
    return 0;
  }

  /** Height of the recipe, 0 for shapeless */
  default int getHeight() {
    return 0;
  }

  /** Adds the slots */
  void setRecipe(IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses);

  /** Called when the items shown in the slots change */
  default void onDisplayedIngredientsUpdate(List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {}

  /** Adds anything apart from the slots */
  default void createRecipeExtras(IRecipeExtrasBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {}

  /** Creates the way to show a recipe */
  @FunctionalInterface
  interface Factory<R> {
    /** Creates the extension, or null if the recipe cannot be shown */
    @Nullable
    CraftingExtension create(R recipe);
  }

  /** Registers a factory for all recipes of the given class */
  static <R extends CraftingRecipe> void register(IExtendableCraftingRecipeCategory category, Class<R> clazz, Factory<R> factory) {
    category.addExtension(clazz, new PerRecipe<>(factory));
  }

  /** Extension creating another for each recipe */
  class PerRecipe<R extends CraftingRecipe> implements ICraftingCategoryExtension<R> {
    private static final CraftingExtension INVALID = (builder, helper, focuses) -> {};
    private final Factory<R> factory;
    private final Map<R,CraftingExtension> extensions = new WeakHashMap<>();

    private PerRecipe(Factory<R> factory) {
      this.factory = factory;
    }

    private synchronized CraftingExtension get(RecipeHolder<R> holder) {
      CraftingExtension extension = extensions.get(holder.value());
      if (extension == null) {
        extension = factory.create(holder.value());
        if (extension == null) {
          extension = INVALID;
        }
        extensions.put(holder.value(), extension);
      }
      return extension;
    }

    @Override
    public boolean isHandled(RecipeHolder<R> holder) {
      return get(holder) != INVALID;
    }

    @Override
    public List<SlotDisplay> getIngredients(RecipeHolder<R> holder) {
      for (RecipeDisplay display : holder.value().display()) {
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
          return shaped.ingredients();
        }
        if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
          return shapeless.ingredients();
        }
      }
      return List.of();
    }

    @Override
    public int getWidth(RecipeHolder<R> holder) {
      return get(holder).getWidth();
    }

    @Override
    public int getHeight(RecipeHolder<R> holder) {
      return get(holder).getHeight();
    }

    @Override
    public void setRecipe(RecipeHolder<R> holder, IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {
      get(holder).setRecipe(builder, craftingGridHelper, focuses);
    }

    @Override
    public void onDisplayedIngredientsUpdate(RecipeHolder<R> holder, List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {
      get(holder).onDisplayedIngredientsUpdate(recipeSlots, focuses);
    }

    @Override
    public void createRecipeExtras(RecipeHolder<R> holder, IRecipeExtrasBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {
      get(holder).createRecipeExtras(builder, craftingGridHelper, focuses);
    }
  }
}
