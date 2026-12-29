package slimeknights.mantle.platform.legacy;

import slimeknights.mantle.recipe.ingredient.IngredientHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.platform.crafting.ICustomIngredient;

import javax.annotation.Nullable;

/** Helpers to create and inspect ingredients */
public class Ingredients {
  private Ingredients() {}

  /** Creates an ingredient from a tag, which may be loaded later */
  public static Ingredient of(TagKey<Item> tag) {
    return Ingredient.of(IngredientHelper.itemSet(tag));
  }

  /** Gets the custom ingredient of the given type, or null if its something else */
  @Nullable
  public static <T extends ICustomIngredient> T getCustom(Ingredient ingredient, Class<T> clazz) {
    Object custom = ingredient.getCustomIngredient();
    return clazz.isInstance(custom) ? clazz.cast(custom) : null;
  }
}
