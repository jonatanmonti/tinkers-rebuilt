package slimeknights.mantle.client.book;

import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import javax.annotation.Nullable;
import java.util.List;

/** Helpers to show recipes in books, using the displays from the game for the recipe book */
public class RecipeDisplayHelper {
  private RecipeDisplayHelper() {}

  /** Contents of a crafting recipe. Width and height are 0 if shapeless */
  public record Crafting(int width, int height, List<NonNullList<ItemStack>> ingredients, ItemStack result) {
    public boolean isShaped() {
      return width > 0;
    }

    /** Checks if the recipe can be made in a square of the given size */
    public boolean fits(int size) {
      return isShaped() ? width <= size && height <= size : ingredients.size() <= size * size;
    }
  }

  private static ContextMap context() {
    return SlotDisplayContext.fromLevel(Minecraft.getInstance().level);
  }

  /** Gets the stacks in a slot */
  public static NonNullList<ItemStack> stacks(SlotDisplay display) {
    return NonNullList.of(ItemStack.EMPTY, display.resolveForStacks(context()).toArray(ItemStack[]::new));
  }

  /** Gets the first stack in a slot */
  public static ItemStack stack(SlotDisplay display) {
    return display.resolveForFirstStack(context());
  }

  /** Gets the contents of a crafting recipe, null if it has nothing to show */
  @Nullable
  public static Crafting crafting(CraftingRecipe recipe) {
    for (RecipeDisplay display : recipe.display()) {
      if (display instanceof ShapedCraftingRecipeDisplay shaped) {
        return new Crafting(shaped.width(), shaped.height(), shaped.ingredients().stream().map(RecipeDisplayHelper::stacks).toList(), stack(shaped.result()));
      }
      if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
        return new Crafting(0, 0, shapeless.ingredients().stream().map(RecipeDisplayHelper::stacks).toList(), stack(shapeless.result()));
      }
    }
    return null;
  }

  /** Gets the contents of a furnace recipe, null if it has nothing to show */
  @Nullable
  public static FurnaceRecipeDisplay furnace(Recipe<?> recipe) {
    for (RecipeDisplay display : recipe.display()) {
      if (display instanceof FurnaceRecipeDisplay furnace) {
        return furnace;
      }
    }
    return null;
  }
}
