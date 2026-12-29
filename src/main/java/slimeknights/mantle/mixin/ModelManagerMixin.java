package slimeknights.mantle.mixin;

import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.client.EarlyResources;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Loads the data needed by the models before the models themselves */
@Mixin(ModelManager.class)
public class ModelManagerMixin {
  @Inject(method = "reload", at = @At("HEAD"))
  private void mantle$loadEarly(PreparableReloadListener.SharedState state, Executor taskExecutor, PreparableReloadListener.PreparationBarrier barrier, Executor reloadExecutor, CallbackInfoReturnable<CompletableFuture<Void>> callback) {
    EarlyResources.load(state.resourceManager());
  }
}
