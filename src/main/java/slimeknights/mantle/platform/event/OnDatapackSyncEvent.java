package slimeknights.mantle.platform.event;

import lombok.Getter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import slimeknights.mantle.platform.event.Event;

import javax.annotation.Nullable;

/** Fired when datapacks are sent to one player, or to all if the player is null */
@Getter
public class OnDatapackSyncEvent extends Event {
  private final PlayerList playerList;
  @Nullable
  private final ServerPlayer player;

  public OnDatapackSyncEvent(PlayerList playerList, @Nullable ServerPlayer player) {
    this.playerList = playerList;
    this.player = player;
  }
}
