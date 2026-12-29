package slimeknights.mantle.platform.crafting;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.platform.registries.PlatformRegistries;

import java.util.Objects;

/** Serializer for a custom ingredient. Registered to our registry, then passed along to Fabric in {@link #registerSerializers()} */
public class IngredientType<T extends ICustomIngredient> implements CustomIngredientSerializer<T> {
  private final MapCodec<T> codec;
  private final StreamCodec<? super RegistryFriendlyByteBuf,T> streamCodec;

  public IngredientType(MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf,T> streamCodec) {
    this.codec = codec;
    this.streamCodec = streamCodec;
  }

  public IngredientType(MapCodec<T> codec) {
    this(codec, ByteBufCodecs.fromCodecWithRegistries(codec.codec()));
  }

  @Override
  public Identifier getIdentifier() {
    return Objects.requireNonNull(PlatformRegistries.INGREDIENT_TYPES.getKey(this), "Unregistered ingredient type");
  }

  @Override
  public MapCodec<T> getCodec() {
    return codec;
  }

  @SuppressWarnings("unchecked")
  @Override
  public StreamCodec<RegistryFriendlyByteBuf,T> getStreamCodec() {
    return (StreamCodec<RegistryFriendlyByteBuf,T>) streamCodec;
  }

  /** Passes all registered types to Fabric API */
  public static void registerSerializers() {
    PlatformRegistries.INGREDIENT_TYPES.forEach(CustomIngredientSerializer::register);
  }
}
