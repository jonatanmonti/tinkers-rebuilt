package slimeknights.tconstruct.plugin.jei.material;

import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.recipe.material.ShapelessMaterialsRecipe;

/** Shows shapeless recipes that set the materials of the result */
public class ShapelessMaterialsExtension extends MaterialsCraftingExtension<ShapelessMaterialsRecipe> {
  private ShapelessMaterialsExtension(ShapelessMaterialsRecipe recipe) {
    super(recipe);
  }

  /** Creates a new extension, or null if any part has no items */
  @Nullable
  public static ShapelessMaterialsExtension create(ShapelessMaterialsRecipe recipe) {
    for (Ingredient part : recipe.getParts()) {
      if (part.getItems().length == 0) {
        return null;
      }
    }
    return new ShapelessMaterialsExtension(recipe);
  }

  @Override
  protected int[] getMaterialSlots(ShapelessMaterialsRecipe recipe, Ingredient part) {
    // map the given part to the index it will show in the real grid
    return new int[] { getIngredients(recipe).indexOf(part) };
  }
}
