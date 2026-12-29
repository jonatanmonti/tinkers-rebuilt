package slimeknights.tconstruct.library.recipe.ingredient;

import java.util.stream.Stream;
import java.util.Arrays;
import slimeknights.mantle.platform.legacy.AbstractIngredient;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ItemStack;
import lombok.RequiredArgsConstructor;
import lombok.AccessLevel;
/** Ingredient that contains another ingredient nested inside */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class NestedIngredient extends AbstractIngredient {
  protected final Ingredient nested;

  @Override
  public boolean test(ItemStack stack) {
    return nested.test(stack);
  }

  @Override
  protected Stream<ItemStack> findItems() {
    return Arrays.stream(nested.getItems());
  }

  @Override
  public boolean isSimple() {
    return nested.isSimple();
  }
}
