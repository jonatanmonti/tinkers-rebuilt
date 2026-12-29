package slimeknights.mantle.mixin;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Decoder;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.recipe.helper.RecipeIdContext;

/** Tells our recipes their ID while they load from a datapack */
@Mixin(targets = "net.minecraft.resources.RegistryLoadTask$PendingRegistration")
public class RegistryLoadTaskMixin {
  @Inject(method = "loadFromResource", at = @At("HEAD"))
  private static <T> void mantle$startRecipe(Decoder<T> decoder, RegistryOps<JsonElement> ops, ResourceKey<T> key, Resource thunk, CallbackInfoReturnable<Either<T,Exception>> cir) {
    RecipeIdContext.set(key);
  }

  @Inject(method = "loadFromResource", at = @At("RETURN"))
  private static <T> void mantle$endRecipe(Decoder<T> decoder, RegistryOps<JsonElement> ops, ResourceKey<T> key, Resource thunk, CallbackInfoReturnable<Either<T,Exception>> cir) {
    RecipeIdContext.set(null);
  }
}
