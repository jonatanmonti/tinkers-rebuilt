package slimeknights.mantle.mixin;

import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.loot.LootDataManager;

import com.llamalad7.mixinextras.sugar.Local;

/** Reads our loot additions right before the loot tables load */
@Mixin(ReloadableServerRegistries.class)
public class ReloadableServerRegistriesMixin {
  @Inject(method = "reload", at = @At("HEAD"))
  private static void mantle$beforeLoot(CallbackInfoReturnable<?> cir, @Local(argsOnly = true) ResourceManager manager) {
    LootDataManager.beforeLoad(manager);
  }
}
