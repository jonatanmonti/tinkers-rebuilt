package slimeknights.mantle.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.recipe.helper.RecipeIdContext;

/** Notifies right before recipes load, so caches filled by the recipes can be cleared */
@Mixin(ResourceManagerRegistryLoadTask.class)
public abstract class ResourceManagerRegistryLoadTaskMixin {
  @Shadow @Final
  private ResourceManager resourceManager;

  @Inject(method = "load", at = @At("HEAD"))
  private void mantle$beforeRecipes(CallbackInfoReturnable<?> cir) {
    // other mods may load just the vanilla recipes, JEI does it in the client when the server lacks it, and that must not clear what the server sent
    if (((RegistryLoadTask<?>)(Object)this).registryKey().equals(Registries.RECIPE) && resourceManager.getNamespaces().contains(Mantle.modId)) {
      RecipeIdContext.startLoad();
    }
  }
}
