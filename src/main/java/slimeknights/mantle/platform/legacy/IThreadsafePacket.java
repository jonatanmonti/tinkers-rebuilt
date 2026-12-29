package slimeknights.mantle.platform.legacy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import slimeknights.mantle.platform.network.IPayloadContext;

/** Packet which writes itself, handled in the main thread */
public interface IThreadsafePacket extends CustomPacketPayload {
  void encode(RegistryFriendlyByteBuf buffer);

  void handleThreadsafe(IPayloadContext context);

  @Override
  default Type<? extends CustomPacketPayload> type() {
    return NetworkWrapper.getType(getClass());
  }
}
