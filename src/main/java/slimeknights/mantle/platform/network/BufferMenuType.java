package slimeknights.mantle.platform.network;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.Consumer;

/** Menu type passing a raw buffer to the client */
public class BufferMenuType<T extends AbstractContainerMenu> extends ExtendedMenuType<T,byte[]> {
  private static final StreamCodec<RegistryFriendlyByteBuf,byte[]> CODEC = ByteBufCodecs.BYTE_ARRAY.cast();

  public BufferMenuType(IContainerFactory<T> factory) {
    super((id, inventory, data) -> factory.create(id, inventory, new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), inventory.player.registryAccess())), CODEC);
  }

  /** Opens a menu writing extra data for the client */
  public static void open(ServerPlayer player, MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer) {
    player.openMenu(new ExtendedMenuProvider<byte[]>() {
      @Override
      public byte[] getScreenOpeningData(ServerPlayer target) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), target.registryAccess());
        writer.accept(buffer);
        byte[] data = new byte[buffer.readableBytes()];
        buffer.readBytes(data);
        return data;
      }

      @Override
      public Component getDisplayName() {
        return provider.getDisplayName();
      }

      @Override
      public AbstractContainerMenu createMenu(int id, Inventory inventory, Player target) {
        return provider.createMenu(id, inventory, target);
      }
    });
  }

  /** Opens a menu for a block */
  public static void open(ServerPlayer player, MenuProvider provider, BlockPos pos) {
    open(player, provider, buffer -> buffer.writeBlockPos(pos));
  }
}
