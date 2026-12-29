package slimeknights.mantle.mixin;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.conditions.PendingTagContents;

/** Keeps the values of the tags being loaded so our recipe conditions can check them */
@Mixin(MappedRegistry.class)
public abstract class MappedRegistryMixin<T> {
  @Inject(method = "prepareTagReload", at = @At("HEAD"))
  private void mantle$saveTags(TagLoader.LoadResult<T> tags, CallbackInfoReturnable<Registry.PendingTags<T>> cir) {
    PendingTagContents.set(((Registry<?>)(Object)this).key(), tags.tags());
  }
}
