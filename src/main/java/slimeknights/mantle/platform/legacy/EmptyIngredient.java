package slimeknights.mantle.platform.legacy;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.platform.crafting.ICustomIngredient;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.recipe.MantleRecipes;
import java.util.stream.Stream;

/** Ingredient matching just empty stacks, vanilla no longer has one */
public final class EmptyIngredient implements ICustomIngredient {
  public static final EmptyIngredient INSTANCE = new EmptyIngredient();
  public static final MapCodec<EmptyIngredient> CODEC = MapCodec.unit(INSTANCE);
  public static final StreamCodec<RegistryFriendlyByteBuf,EmptyIngredient> STREAM_CODEC = StreamCodec.unit(INSTANCE);
  /** Vanilla type for the ingredient */
  public static final Ingredient INGREDIENT = INSTANCE.toVanilla();

  private EmptyIngredient() {}

  /** Checks if the ingredient only matches empty stacks */
  public static boolean isEmpty(Ingredient ingredient) {
    return ingredient == INGREDIENT || ingredient.getCustomIngredient() == INSTANCE;
  }

  @Override
  public boolean test(ItemStack stack) {
    return stack.isEmpty();
  }

  @Override
  public Stream<ItemStack> getItems() {
    return Stream.empty();
  }

  @Override
  public boolean isSimple() {
    return false;
  }

  @Override
  public IngredientType<?> getType() {
    return MantleRecipes.EMPTY_INGREDIENT.get();
  }
}
