package slimeknights.mantle.platform.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import slimeknights.mantle.platform.network.BufferMenuType;

import java.util.function.Consumer;

/** Opens menus with extra data */
public class NetworkHooks {
  private NetworkHooks() {}

  public static void openScreen(ServerPlayer player, MenuProvider provider, BlockPos pos) {
    BufferMenuType.open(player, provider, pos);
  }

  public static void openScreen(ServerPlayer player, MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer) {
    BufferMenuType.open(player, provider, writer);
  }
}
