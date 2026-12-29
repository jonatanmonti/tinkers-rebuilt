package slimeknights.mantle.platform.event;

import lombok.RequiredArgsConstructor;
import net.minecraft.world.entity.player.Player;

/** Events fired every tick, at the end of the tick */
public class TickEvent extends Event {
  /** Fired for each player on both sides */
  @RequiredArgsConstructor
  public static class PlayerTickEvent extends TickEvent {
    public final Player player;
  }
}
