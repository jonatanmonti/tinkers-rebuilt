package slimeknights.mantle.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.player.PlayerEvent;

/** Fires after the client knows about an entity, so our packets can find it */
@Mixin(ServerEntity.class)
public class ServerEntityMixin {
  @Shadow @Final
  private Entity entity;

  @Inject(method = "addPairing", at = @At("TAIL"))
  private void mantle$startTracking(ServerPlayer player, CallbackInfo ci) {
    Platform.EVENT_BUS.post(new PlayerEvent.StartTracking(player, entity));
  }
}
