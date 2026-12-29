package slimeknights.mantle.platform.crafting;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.FluidType;
import slimeknights.mantle.platform.registries.PlatformRegistries;
import slimeknights.mantle.recipe.ingredient.IngredientHelper;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Matches fluids ignoring their amount, the fluid counterpart of {@link net.minecraft.world.item.crafting.Ingredient} */
public abstract class FluidIngredient implements Predicate<FluidStack> {
  private static final Codec<FluidIngredient> TYPED_CODEC = Codec.lazyInitialized(() -> PlatformRegistries.FLUID_INGREDIENT_TYPES.byNameCodec().dispatch("type", FluidIngredient::getType, FluidIngredientType::codec));
  /** Simple form is a fluid, a tag with # or a list of fluids. Object form with type is for custom ingredients. */
  public static final Codec<FluidIngredient> CODEC = Codec.lazyInitialized(() -> Codec.either(TYPED_CODEC, SimpleFluidIngredient.SET_CODEC).xmap(
    either -> either.map(Function.identity(), Function.identity()),
    ingredient -> ingredient instanceof SimpleFluidIngredient simple ? Either.right(simple) : Either.left(ingredient)));
  public static final Codec<FluidIngredient> CODEC_NON_EMPTY = CODEC.validate(ingredient -> ingredient.isEmpty() ? DataResult.error(() -> "Fluid ingredient may not be empty") : DataResult.success(ingredient));
  public static final StreamCodec<RegistryFriendlyByteBuf,FluidIngredient> STREAM_CODEC = StreamCodec.recursive(self ->
    ByteBufCodecs.registry(PlatformRegistries.Keys.FLUID_INGREDIENT_TYPES).dispatch(FluidIngredient::getType, FluidIngredientType::streamCodec));

  private FluidStack[] stacks;

  public abstract FluidIngredientType<?> getType();

  @Override
  public abstract boolean test(FluidStack stack);

  protected abstract Stream<FluidStack> generateStacks();

  public abstract boolean isSimple();

  @Override
  public abstract int hashCode();

  @Override
  public abstract boolean equals(Object other);

  /** Gets the stacks to display */
  public final FluidStack[] getStacks() {
    if (stacks == null) {
      stacks = generateStacks().toArray(FluidStack[]::new);
    }
    return stacks;
  }

  public boolean isEmpty() {
    return false;
  }

  public final boolean hasNoFluids() {
    return getStacks().length == 0;
  }

  public static FluidIngredient empty() {
    return SimpleFluidIngredient.EMPTY;
  }

  public static FluidIngredient of(HolderSet<Fluid> fluids) {
    return new SimpleFluidIngredient(fluids);
  }

  public static FluidIngredient of(Fluid... fluids) {
    return of(IngredientHelper.fluidSet(List.of(fluids)));
  }

  public static FluidIngredient of(FluidStack... fluids) {
    return of(Arrays.stream(fluids).map(FluidStack::getFluid).toArray(Fluid[]::new));
  }

  public static FluidIngredient single(Fluid fluid) {
    return of(fluid);
  }

  public static FluidIngredient single(FluidStack stack) {
    return single(stack.getFluid());
  }

  public static FluidIngredient tag(TagKey<Fluid> tag) {
    return of(IngredientHelper.fluidSet(tag));
  }
}
