package slimeknights.mantle.platform.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.server.MinecraftServer;

/** Fired when the server is stopping */
@Getter
@RequiredArgsConstructor
public class ServerStoppingEvent extends Event {
  private final MinecraftServer server;
}
