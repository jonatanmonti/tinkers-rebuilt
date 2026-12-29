package slimeknights.mantle.mixin;

import net.minecraft.core.Registry;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import slimeknights.mantle.recipe.helper.RecipeIdContext;
import io.netty.buffer.ByteBuf;

/** Tells our recipes their ID while they are read from the network */
@Mixin(RecipeHolder.class)
public class RecipeHolderMixin {
  @Redirect(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/ResourceKey;streamCodec(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/network/codec/StreamCodec;"))
  private static <T> StreamCodec<ByteBuf,ResourceKey<T>> mantle$readId(ResourceKey<? extends Registry<T>> registry) {
    return ResourceKey.streamCodec(registry).map(key -> {
      RecipeIdContext.set(key);
      return key;
    }, key -> key);
  }
}
