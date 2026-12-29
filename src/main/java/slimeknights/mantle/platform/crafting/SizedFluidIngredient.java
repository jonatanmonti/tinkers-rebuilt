package slimeknights.mantle.platform.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;

import java.util.Arrays;

/** Fluid ingredient with a required amount */
public record SizedFluidIngredient(FluidIngredient ingredient, int amount) {
  public static final Codec<SizedFluidIngredient> NESTED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
    FluidIngredient.CODEC_NON_EMPTY.fieldOf("ingredient").forGetter(SizedFluidIngredient::ingredient),
    ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(SizedFluidIngredient::amount)
  ).apply(instance, SizedFluidIngredient::new));
  public static final StreamCodec<RegistryFriendlyByteBuf,SizedFluidIngredient> STREAM_CODEC = StreamCodec.composite(
    FluidIngredient.STREAM_CODEC, SizedFluidIngredient::ingredient,
    ByteBufCodecs.VAR_INT, SizedFluidIngredient::amount,
    SizedFluidIngredient::new);

  public static SizedFluidIngredient of(Fluid fluid, int amount) {
    return new SizedFluidIngredient(FluidIngredient.of(fluid), amount);
  }

  public static SizedFluidIngredient of(TagKey<Fluid> tag, int amount) {
    return new SizedFluidIngredient(FluidIngredient.tag(tag), amount);
  }

  public static SizedFluidIngredient of(FluidStack stack) {
    return new SizedFluidIngredient(FluidIngredient.single(stack), stack.getAmount());
  }

  public boolean test(FluidStack stack) {
    return ingredient.test(stack) && stack.getAmount() >= amount;
  }

  public FluidStack[] getFluids() {
    return Arrays.stream(ingredient.getStacks()).map(stack -> stack.copyWithAmount(amount)).toArray(FluidStack[]::new);
  }
}
