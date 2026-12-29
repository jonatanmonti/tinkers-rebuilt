package slimeknights.mantle.platform.crafting;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Serializer for a fluid ingredient */
public record FluidIngredientType<T extends FluidIngredient>(MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf,T> streamCodec) {
  public FluidIngredientType(MapCodec<T> codec) {
    this(codec, ByteBufCodecs.fromCodecWithRegistries(codec.codec()));
  }
}
