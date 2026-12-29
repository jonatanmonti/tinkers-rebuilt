package slimeknights.mantle.platform.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.HolderSetCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.FluidType;

import java.util.stream.Stream;

/** Ingredient matching a set or tag of fluids */
@EqualsAndHashCode(callSuper = false)
@RequiredArgsConstructor
public class SimpleFluidIngredient extends FluidIngredient {
  static final SimpleFluidIngredient EMPTY = new SimpleFluidIngredient(HolderSet.empty());
  static final Codec<SimpleFluidIngredient> SET_CODEC = HolderSetCodec.create(Registries.FLUID, BuiltInRegistries.FLUID.holderByNameCodec(), false).xmap(SimpleFluidIngredient::new, i -> i.fluids);
  public static final MapCodec<SimpleFluidIngredient> CODEC = SET_CODEC.fieldOf("fluids");
  public static final StreamCodec<RegistryFriendlyByteBuf,SimpleFluidIngredient> STREAM_CODEC = ByteBufCodecs.holderSet(Registries.FLUID).map(SimpleFluidIngredient::new, i -> i.fluids);
  public static final FluidIngredientType<SimpleFluidIngredient> TYPE = new FluidIngredientType<>(CODEC, STREAM_CODEC);

  private final HolderSet<Fluid> fluids;

  @Override
  public FluidIngredientType<?> getType() {
    return TYPE;
  }

  public HolderSet<Fluid> fluidSet() {
    return fluids;
  }

  @Override
  public boolean test(FluidStack stack) {
    return stack.isEmpty() ? isEmpty() : fluids.contains(stack.getFluidHolder());
  }

  @Override
  protected Stream<FluidStack> generateStacks() {
    return fluids.stream().map(fluid -> new FluidStack(fluid, FluidType.BUCKET_VOLUME));
  }

  @Override
  public boolean isSimple() {
    return true;
  }

  @Override
  public boolean isEmpty() {
    return this == EMPTY || fluids.unwrap().right().filter(java.util.List::isEmpty).isPresent();
  }
}
