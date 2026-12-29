package slimeknights.mantle.platform.legacy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.data.loadable.Loadable;
import slimeknights.mantle.data.loadable.common.CodecLoadable;
import slimeknights.mantle.util.typed.TypedMap;

/** Loadable for ingredients, optionally allowing ones matching nothing */
public enum IngredientLoadable implements Loadable<Ingredient> {
  ALLOW_EMPTY,
  DISALLOW_EMPTY;

  private static final CodecLoadable<Ingredient> CODEC = new CodecLoadable.Registry<>(Ingredient.CODEC);

  @Override
  public Ingredient convert(JsonElement element, String key, TypedMap context) {
    if (this == ALLOW_EMPTY && (element.isJsonNull() || element.isJsonArray() && element.getAsJsonArray().isEmpty())) {
      return EmptyIngredient.INGREDIENT;
    }
    return CODEC.convert(element, key, context);
  }

  @Override
  public JsonElement serialize(Ingredient object, TypedMap context) {
    if (EmptyIngredient.isEmpty(object)) {
      if (this == DISALLOW_EMPTY) {
        throw new IllegalArgumentException("Ingredient cannot be empty");
      }
      return new JsonArray();
    }
    return CODEC.serialize(object, context);
  }

  @Override
  public Ingredient decode(RegistryFriendlyByteBuf buffer, TypedMap context) {
    return Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
  }

  @Override
  public void encode(RegistryFriendlyByteBuf buffer, Ingredient object, TypedMap context) {
    Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, object);
  }
}
