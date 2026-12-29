package slimeknights.tconstruct.library.recipe.ingredient;

import slimeknights.mantle.network.codec.StreamableCodec;
import slimeknights.mantle.platform.legacy.Ingredients;
import slimeknights.mantle.data.loadable.Loadables;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.util.RegistryHelper;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.platform.legacy.IngredientLoadable;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.TConstruct;
import slimeknights.mantle.platform.legacy.AbstractIngredient;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.codec.LoadableMapCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.mojang.serialization.MapCodec;
/** Ingredient matching an item with no container item, used to ensure NBT fluid items are empty */
public class NoContainerIngredient extends NestedIngredient {
  public static final Identifier ID = TConstruct.getResource("no_container");
  public static final RecordLoadable<NoContainerIngredient> LOADER = RecordLoadable.create(IngredientLoadable.DISALLOW_EMPTY.requiredField("match", i -> i.nested), NoContainerIngredient::new);
  public static final IngredientType<NoContainerIngredient> TYPE = new IngredientType<>(new LoadableMapCodec<>(LOADER), new StreamableCodec<>(LOADER));

  protected NoContainerIngredient(Ingredient nested) {
    super(nested);
  }

  @Override
  public boolean test(ItemStack stack) {
    return super.test(stack) && !stack.hasCraftingRemainingItem();
  }

  @Override
  public boolean isSimple() {
    return false;
  }

  @Override
  public IngredientType<?> getType() {
    return TYPE;
  }

  /* Static constructors */

  /** Creates an instance from the given ingredient */
  public static Ingredient of(Ingredient ingredient) {
    return new NoContainerIngredient(ingredient).toVanilla();
  }

  /** Creates an instance from the given items */
  public static Ingredient of(ItemLike... items) {
    return of(Ingredient.of(items));
  }

  /** Creates an instance from the given tag */
  public static Ingredient of(TagKey<Item> tag) {
    return of(Ingredients.of(tag));
  }
}
