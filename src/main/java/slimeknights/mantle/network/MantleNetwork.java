package slimeknights.mantle.network;

import slimeknights.mantle.network.packet.OpenLecternBookPacket;
import slimeknights.mantle.network.packet.UpdateLecternPagePacket;
import slimeknights.mantle.network.packet.UpdateInventoryPagePacket;
import slimeknights.mantle.network.packet.UpdateHeldPagePacket;
import slimeknights.mantle.platform.network.PayloadRegistrar;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.fluid.transfer.FluidContainerTransferPacket;
import slimeknights.mantle.network.packet.DropLecternBookPacket;
import slimeknights.mantle.network.packet.SwingArmPacket;

/** Handles registering all packets used by Mantle */
public class MantleNetwork {
  /**
   * Network instance
   * 21.0: Initial 1.21.1 release
   */

  /**
   * Registers packets into this network
   */
  @Internal
  public static void registerPackets() {
    PayloadRegistrar registrar = new PayloadRegistrar();

    // to server
    registrar.playToServer(DropLecternBookPacket.TYPE, DropLecternBookPacket.CODEC, ISimplePacket.handle());

    registrar.playToServer(UpdateHeldPagePacket.TYPE, UpdateHeldPagePacket.CODEC, ISimplePacket.handle());
    registrar.playToServer(UpdateInventoryPagePacket.TYPE, UpdateInventoryPagePacket.CODEC, ISimplePacket.handle());
    registrar.playToServer(UpdateLecternPagePacket.TYPE, UpdateLecternPagePacket.CODEC, ISimplePacket.handle());
    // to client
    registrar.playToClient(OpenLecternBookPacket.TYPE, OpenLecternBookPacket.CODEC, ISimplePacket.handle());
    registrar.playToClient(SwingArmPacket.TYPE, SwingArmPacket.CODEC, ISimplePacket.handle());
    registrar.playToClient(FluidContainerTransferPacket.TYPE, FluidContainerTransferPacket.CODEC, ISimplePacket.handle());
  }
}
