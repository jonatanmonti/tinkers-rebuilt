package slimeknights.mantle.client;

import slimeknights.mantle.platform.Platform;
import net.minecraft.server.MinecraftServer;
import lombok.Setter;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import slimeknights.mantle.util.RegistryHelper;

import javax.annotation.Nullable;

/** Client data which is safe to query from common code. The client initializer sets the real implementation. */
public class SafeClientAccess {
  @Setter
  public static Access access = new Access() {};

  private SafeClientAccess() {}

  public static TooltipKey getTooltipKey() {
    return access.getTooltipKey();
  }

  @Nullable
  public static Player getPlayer() {
    return access.getPlayer();
  }

  @Nullable
  public static Level getLevel() {
    return access.getLevel();
  }

  public static RegistryAccess getRegistryAccess() {
    Level level = getLevel();
    if (level != null) {
      return level.registryAccess();
    }
    MinecraftServer server = Platform.getServer();
    return server != null ? server.registryAccess() : RegistryHelper.BUILTIN_REGISTRY_ACCESS;
  }

  public static boolean isAdvancedTooltip() {
    return access.isAdvancedTooltip();
  }

  /** Defaults for a dedicated server */
  public interface Access {
    default TooltipKey getTooltipKey() {
      return TooltipKey.UNKNOWN;
    }

    @Nullable
    default Player getPlayer() {
      return null;
    }

    @Nullable
    default Level getLevel() {
      return null;
    }

    default boolean isAdvancedTooltip() {
      return false;
    }
  }
}
