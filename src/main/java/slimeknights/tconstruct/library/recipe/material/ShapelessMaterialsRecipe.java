package slimeknights.tconstruct.library.recipe.material;

import slimeknights.mantle.data.codec.LoadableCodec;
import net.minecraft.world.item.crafting.ShapedRecipe;
import slimeknights.mantle.platform.legacy.Ingredients;
import java.util.Optional;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Codec;
import lombok.Getter;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.tables.TinkerTables;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Shapeless recipe with a number of {@link slimeknights.tconstruct.library.recipe.ingredient.MaterialIngredient} and
 * {@link slimeknights.tconstruct.library.recipe.ingredient.MaterialValueIngredient} to set the materials of the result.
 */
public class ShapelessMaterialsRecipe extends ShapelessRecipe implements MaterialsCraftingTableRecipe {
  /** Number of parts to match */
  @Getter
  private final int partCount;
  /** List of additional materials to add beyond the parts */
  @Getter
  private final List<MaterialVariantId> extraMaterials;

  public ShapelessMaterialsRecipe(ShapelessRecipe recipe, int partCount, List<MaterialVariantId> extraMaterials) {
    super(recipe.commonInfo, recipe.bookInfo, recipe.result, recipe.ingredients);
    this.partCount = partCount;
    this.extraMaterials = extraMaterials;
  }

  @Override
  public List<Ingredient> getParts() {
    return ingredients;
  }

  /** Sets the material for the given stack */
  @Override
  public void setMaterial(ItemStack stack, MaterialVariantId material) {
    ShapedMaterialsRecipe.setMaterial(stack, material, extraMaterials);
  }

  @Override
  public ItemStack assemble(CraftingInput inventory) {
    return ShapedMaterialsRecipe.assemble(super.assemble(inventory), inventory, ingredients, partCount, false, extraMaterials);
  }

  @Override
  public RecipeSerializer getSerializer() {
    return TinkerTables.shapelessMaterialsRecipeSerializer.get();
  }

  public static final MapCodec<ShapelessMaterialsRecipe> CODEC = RecordCodecBuilder.<ShapelessMaterialsRecipe>mapCodec(instance -> instance.group(
    ShapelessRecipe.MAP_CODEC.forGetter(r -> r),
    Codec.intRange(1, 9).fieldOf("parts").forGetter(r -> r.partCount),
    ShapedMaterialsRecipe.EXTRA_MATERIALS.optionalFieldOf("extra_materials", List.of()).forGetter(r -> r.extraMaterials)
  ).apply(instance, ShapelessMaterialsRecipe::new)).validate(recipe -> recipe.partCount > recipe.ingredients.size() ? DataResult.error(() -> "Parts must be at most the number of ingredients " + recipe.ingredients.size()) : DataResult.success(recipe));
  public static final RecipeSerializer<ShapelessMaterialsRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, StreamCodec.composite(
    ShapelessRecipe.STREAM_CODEC, r -> r,
    ByteBufCodecs.VAR_INT, r -> r.partCount,
    ShapedMaterialsRecipe.EXTRA_MATERIALS_STREAM, r -> r.extraMaterials,
    ShapelessMaterialsRecipe::new));
}
