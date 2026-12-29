package slimeknights.tconstruct.library.recipe.ingredient;

import slimeknights.mantle.network.codec.StreamableCodec;
import javax.annotation.Nullable;
import java.util.Arrays;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipe;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.json.predicate.material.MaterialPredicateField;
import slimeknights.tconstruct.library.json.predicate.material.MaterialPredicate;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.util.typed.TypedMap;
import slimeknights.mantle.data.loadable.Loadable;
import net.minecraft.util.GsonHelper;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import lombok.RequiredArgsConstructor;
import lombok.Getter;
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
/**
 * Ingredient matching material items with the given value. Typically, matches ingots or blocks
 */
@Getter
@RequiredArgsConstructor
public class MaterialValueIngredient extends AbstractIngredient {
  public static final Identifier ID = TConstruct.getResource("material_value");
  /** Range of values, either a number or an object with min and max */
  private record Range(float min, float max) {
    private static final Loadable<Range> LOADABLE = new Loadable<>() {
      @Override
      public Range convert(JsonElement element, String key, TypedMap context) {
        if (element.isJsonPrimitive()) {
          float value = GsonHelper.convertToFloat(element, key);
          return new Range(value, value);
        }
        JsonObject json = GsonHelper.convertToJsonObject(element, key);
        return new Range(GsonHelper.getAsFloat(json, "min", 0), GsonHelper.getAsFloat(json, "max", Float.POSITIVE_INFINITY));
      }

      @Override
      public JsonElement serialize(Range range, TypedMap context) {
        if (range.min == range.max) {
          return new JsonPrimitive(range.min);
        }
        JsonObject json = new JsonObject();
        if (range.min > 0) {
          json.addProperty("min", range.min);
        }
        if (Float.isFinite(range.max)) {
          json.addProperty("max", range.max);
        }
        return json;
      }

      @Override
      public Range decode(RegistryFriendlyByteBuf buffer, TypedMap context) {
        return new Range(buffer.readFloat(), buffer.readFloat());
      }

      @Override
      public void encode(RegistryFriendlyByteBuf buffer, Range range, TypedMap context) {
        buffer.writeFloat(range.min);
        buffer.writeFloat(range.max);
      }
    };
  }
  public static final RecordLoadable<MaterialValueIngredient> LOADER = RecordLoadable.create(
    new MaterialPredicateField<>("material", i -> i.material),
    Range.LOADABLE.requiredField("value", i -> new Range(i.minValue, i.maxValue)),
    (material, range) -> new MaterialValueIngredient(material, range.min, range.max));
  public static final IngredientType<MaterialValueIngredient> TYPE = new IngredientType<>(new LoadableMapCodec<>(LOADER), new StreamableCodec<>(LOADER));

  private final IJsonPredicate<MaterialVariantId> material;
  private final float minValue;
  private final float maxValue;

  /** Creates a new ingredient matching a range */
  public static Ingredient of(IJsonPredicate<MaterialVariantId> materials, float minValue, float maxValue) {
    return new MaterialValueIngredient(materials, minValue, maxValue).toVanilla();
  }

  /** Creates a new ingredient matching a single value */
  public static Ingredient of(IJsonPredicate<MaterialVariantId> materials, float value) {
    return of(materials, value, value);
  }

  /** Tests the material recipe, checking value and predicate */
  public boolean test(MaterialRecipe material) {
    float value = material.getValue() / (float) material.getNeeded();
    return minValue <= value && value <= maxValue && this.material.matches(material.getMaterial().getVariant());
  }

  @Override
  public boolean test(ItemStack stack) {
    MaterialRecipe recipe = MaterialRecipeCache.findRecipe(stack);
    return recipe != MaterialRecipe.EMPTY && test(recipe);
  }

  @Override
  protected Stream<ItemStack> findItems() {
    return MaterialRecipeCache.getSortedRecipes().stream().filter(this::test).flatMap(material -> Arrays.stream(material.getIngredient().getItems()));
  }

  @Override
  public boolean isSimple() {
    return true;
  }

  /* Helpers for ShapedMaterialRecipe */

  /** Checks if this ingredient fully contains the range of the other */
  private boolean contains(MaterialValueIngredient other) {
    return this.minValue <= other.minValue && other.maxValue <= this.maxValue;
  }

  /** Creates an ingredient that matches anything either of the two ingredients matches */
  public MaterialValueIngredient merge(MaterialValueIngredient other) {
    if (this == other) return this;

    // if we have the same predicate, we can possibly skip creating a new instance
    IJsonPredicate<MaterialVariantId> predicate = this.material;
    if (this.material.equals(other.material)) {
      if (this.contains(other)) {
        return this;
      }
      if (other.contains(this)) {
        return other;
      }
    } else {
      predicate = MaterialPredicate.or(this.material, other.material);
    }
    return new MaterialValueIngredient(predicate, Math.min(this.minValue, other.minValue), Math.max(this.maxValue, other.maxValue));
  }

  /** Gets the material matching this recipe */
  @Nullable
  public MaterialVariantId getMaterial(ItemStack stack) {
    MaterialRecipe recipe = MaterialRecipeCache.findRecipe(stack);
    return recipe != MaterialRecipe.EMPTY && test(recipe) ? recipe.getMaterial().getVariant() : null;
  }


  @Override
  public IngredientType<?> getType() {
    return TYPE;
  }
}
