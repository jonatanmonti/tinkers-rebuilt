package slimeknights.mantle.platform;

import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import lombok.Setter;
import lombok.Getter;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import slimeknights.mantle.platform.event.EventBus;
import slimeknights.mantle.platform.event.IEventBus;

/** Entry point to the pieces Mantle expects from the mod loader */
public class Platform {
  private Platform() {}

  /** Bus for all events */
  public static final IEventBus EVENT_BUS = new EventBus();
  /** Bus for events fired once during startup */
  public static final IEventBus MOD_BUS = new EventBus();

  /** Server running in this game, null if none (such as while connected to a remote server) */
  @Getter
  @Setter
  @Nullable
  private static MinecraftServer server;

  public static boolean isLoaded(String modId) {
    return FabricLoader.getInstance().isModLoaded(modId);
  }

  public static boolean isClient() {
    return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
  }

  public static boolean isProduction() {
    return !FabricLoader.getInstance().isDevelopmentEnvironment();
  }
}
