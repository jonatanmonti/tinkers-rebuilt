package slimeknights.mantle.plugin.jei;

import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.screen.MultiModuleScreen;
import slimeknights.mantle.inventory.MultiModuleContainerMenu;
import slimeknights.mantle.platform.legacy.RecipeLookup;
import slimeknights.mantle.plugin.jei.entity.EntityIngredientHelper;
import slimeknights.mantle.plugin.jei.entity.EntityIngredientRenderer;
import slimeknights.mantle.recipe.crafting.retextured.ShapedRetexturedRecipe;
import slimeknights.mantle.recipe.ingredient.EntityIngredient.EntityInput;
import slimeknights.tconstruct.TConstruct;

import java.util.List;

/** Shows in JEI the recipes from Mantle */
@JeiPlugin
public class JEIPlugin implements IModPlugin {
  @Override
  public Identifier getPluginUid() {
    return Mantle.getResource("jei");
  }

  @Override
  public void registerIngredients(IModIngredientRegistration registration) {
    registration.register(MantleJEIConstants.ENTITY_TYPE, List.of(), new EntityIngredientHelper(), new EntityIngredientRenderer(16), EntityInput.CODEC);
  }

  /** Checks that every ingredient has items, some depend on materials from other mods */
  private static boolean canCraft(Recipe<?> recipe) {
    if (recipe instanceof ShapedRecipe shaped) {
      return shaped.getIngredients().stream().allMatch(ingredient -> ingredient.isEmpty() || ingredient.get().getItems().length > 0);
    }
    if (recipe instanceof ShapelessRecipe shapeless) {
      return shapeless.ingredients.stream().allMatch(ingredient -> ingredient.getItems().length > 0);
    }
    return true;
  }

  /** JEI only receives the recipes using a vanilla serializer, so add those using ours */
  private static <I extends RecipeInput, T extends Recipe<I>> void addOurRecipes(IRecipeRegistration registration, RecipeLookup recipes, RecipeType<T> type, IRecipeHolderType<T> jeiType) {
    List<RecipeHolder<T>> ours = recipes.holders(type).stream().filter(holder -> {
      String namespace = BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()).getNamespace();
      return (namespace.equals(Mantle.modId) || namespace.equals(TConstruct.MOD_ID)) && canCraft(holder.value());
    }).toList();
    if (!ours.isEmpty()) {
      registration.addRecipes(jeiType, ours);
    }
  }

  @Override
  public void registerRecipes(IRecipeRegistration registration) {
    Level level = Minecraft.getInstance().level;
    assert level != null;
    RecipeLookup recipes = RecipeLookup.of(level);
    addOurRecipes(registration, recipes, RecipeType.CRAFTING, RecipeTypes.CRAFTING);
    addOurRecipes(registration, recipes, RecipeType.SMELTING, RecipeTypes.SMELTING);
    addOurRecipes(registration, recipes, RecipeType.SMOKING, RecipeTypes.SMOKING);
    addOurRecipes(registration, recipes, RecipeType.BLASTING, RecipeTypes.BLASTING);
    addOurRecipes(registration, recipes, RecipeType.CAMPFIRE_COOKING, RecipeTypes.CAMPFIRE_COOKING);
    addOurRecipes(registration, recipes, RecipeType.STONECUTTING, RecipeTypes.STONECUTTING);
    addOurRecipes(registration, recipes, RecipeType.SMITHING, RecipeTypes.SMITHING);
  }

  @Override
  public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registry) {
    CraftingExtension.register(registry.getCraftingCategory(), ShapedRetexturedRecipe.class, RetexturableRecipeExtension::new);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  @Override
  public void registerGuiHandlers(IGuiHandlerRegistration registration) {
    registration.addGuiContainerHandler(MultiModuleScreen.class, new MultiModuleContainerHandler());
  }

  /** Keeps the ingredient list out of the side panels of our screens */
  private static class MultiModuleContainerHandler<C extends MultiModuleContainerMenu<?>> implements IGuiContainerHandler<MultiModuleScreen<C>> {
    @Override
    public List<Rect2i> getGuiExtraAreas(MultiModuleScreen<C> guiContainer) {
      return guiContainer.getModuleAreas();
    }
  }
}
