package slimeknights.test.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The client never goes over 20 ticks per second, and tests wait for it. Follow the tick rate command, the same ticks run */
@Mixin(Minecraft.class)
abstract class FastTicksMixin {
  @Shadow @Nullable public ClientLevel level;

  @Inject(method = "getTickTargetMillis", at = @At("HEAD"), cancellable = true)
  private void tconstructtest$fast(float defaultMillis, CallbackInfoReturnable<Float> info) {
    if (level != null && level.tickRateManager().runsNormally() && level.tickRateManager().millisecondsPerTick() < defaultMillis) {
      info.setReturnValue(level.tickRateManager().millisecondsPerTick());
    }
  }
}
