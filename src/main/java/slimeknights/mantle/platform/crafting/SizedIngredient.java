package slimeknights.mantle.platform.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.recipe.ingredient.IngredientHelper;

/** Ingredient with a required count */
public record SizedIngredient(Ingredient ingredient, int count) {
  public static final Codec<SizedIngredient> NESTED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
    Ingredient.CODEC.fieldOf("ingredient").forGetter(SizedIngredient::ingredient),
    ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(SizedIngredient::count)
  ).apply(instance, SizedIngredient::new));
  public static final StreamCodec<RegistryFriendlyByteBuf,SizedIngredient> STREAM_CODEC = StreamCodec.composite(
    Ingredient.CONTENTS_STREAM_CODEC, SizedIngredient::ingredient,
    ByteBufCodecs.VAR_INT, SizedIngredient::count,
    SizedIngredient::new);

  public static SizedIngredient of(ItemLike item, int count) {
    return new SizedIngredient(Ingredient.of(item), count);
  }

  public static SizedIngredient of(TagKey<Item> tag, int count) {
    return new SizedIngredient(Ingredient.of(IngredientHelper.itemSet(tag)), count);
  }

  public boolean test(ItemStack stack) {
    return ingredient.test(stack) && stack.getCount() >= count;
  }

  /** Gets the stacks to display */
  public ItemStack[] getItems() {
    return IngredientHelper.getItems(ingredient).map(stack -> stack.copyWithCount(count)).toArray(ItemStack[]::new);
  }
}
