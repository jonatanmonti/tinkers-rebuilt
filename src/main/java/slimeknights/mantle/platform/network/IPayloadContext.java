package slimeknights.mantle.platform.network;

import net.minecraft.world.entity.player.Player;

/** Context a packet is handled in. Fabric already calls handlers on the main thread. */
public interface IPayloadContext {
  Player player();

  default void enqueueWork(Runnable task) {
    task.run();
  }
}
