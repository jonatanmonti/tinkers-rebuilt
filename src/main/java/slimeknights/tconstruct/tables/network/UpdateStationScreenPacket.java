package slimeknights.tconstruct.tables.network;

import slimeknights.tconstruct.library.client.ClientHooks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import slimeknights.mantle.platform.network.IPayloadContext;
import slimeknights.mantle.platform.legacy.IThreadsafePacket;

public class UpdateStationScreenPacket implements IThreadsafePacket {
  public static final UpdateStationScreenPacket INSTANCE = new UpdateStationScreenPacket();

  private UpdateStationScreenPacket() {}

  @Override
  public void encode(RegistryFriendlyByteBuf packetBuffer) {}

  @Override
  public void handleThreadsafe(IPayloadContext context) {
    ClientHooks.updateStationScreen.run();
  }

}
