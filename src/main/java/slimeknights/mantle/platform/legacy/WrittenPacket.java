package slimeknights.mantle.platform.legacy;

import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import slimeknights.mantle.platform.network.IPayloadContext;

/**
 * Packet that was written when it was sent. The game writes them later in the network thread, and by then the fluid or
 * items inside may have changed, even in the middle of writing it, which disconnects the player.
 */
public record WrittenPacket(Type<? extends CustomPacketPayload> type, byte[] data) implements IThreadsafePacket {
  /** Writes the packet if it is one of those that write themselves */
  public static CustomPacketPayload of(CustomPacketPayload payload, RegistryAccess access) {
    if (!(payload instanceof IThreadsafePacket packet) || payload instanceof WrittenPacket) {
      return payload;
    }
    RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
    try {
      packet.encode(buffer);
      return new WrittenPacket(packet.type(), ByteBufUtil.getBytes(buffer));
    } finally {
      buffer.release();
    }
  }

  @Override
  public void encode(RegistryFriendlyByteBuf buffer) {
    buffer.writeBytes(data);
  }

  @Override
  public void handleThreadsafe(IPayloadContext context) {
    throw new UnsupportedOperationException("The receiver reads the original packet");
  }
}
