package slimeknights.mantle.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.living.LivingDeathEvent;

/** Server players do not call super on death */
@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
  @Inject(method = "die", at = @At("HEAD"), cancellable = true)
  private void mantle$die(DamageSource source, CallbackInfo ci) {
    if (Platform.EVENT_BUS.post(new LivingDeathEvent((ServerPlayer)(Object)this, source)).isCanceled()) {
      ci.cancel();
    }
  }
}
