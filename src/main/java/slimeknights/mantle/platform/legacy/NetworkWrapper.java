package slimeknights.mantle.platform.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.network.PacketHelper;
import slimeknights.mantle.platform.network.PacketDistributor;
import slimeknights.mantle.platform.network.PayloadRegistrar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Registers packets which write themselves to the buffer */
public class NetworkWrapper {
  private static final Map<Class<?>,CustomPacketPayload.Type<?>> TYPES = new HashMap<>();
  private final Identifier id;
  private final PayloadRegistrar registrar = new PayloadRegistrar();

  public NetworkWrapper(Identifier id) {
    this.id = id;
  }

  public enum NetworkDirection { PLAY_TO_CLIENT, PLAY_TO_SERVER }

  /** Gets the type for the given packet */
  static CustomPacketPayload.Type<?> getType(Class<?> clazz) {
    return Objects.requireNonNull(TYPES.get(clazz), () -> "Unregistered packet " + clazz);
  }

  public <T extends IThreadsafePacket> void registerPacket(Class<T> clazz, Function<RegistryFriendlyByteBuf,T> decoder, NetworkDirection direction) {
    CustomPacketPayload.Type<T> type = new CustomPacketPayload.Type<>(id.withSuffix("/" + clazz.getSimpleName().toLowerCase(Locale.ROOT)));
    TYPES.put(clazz, type);
    StreamCodec<RegistryFriendlyByteBuf,T> codec = StreamCodec.of((buffer, packet) -> packet.encode(buffer), decoder::apply);
    if (direction == NetworkDirection.PLAY_TO_CLIENT) {
      registrar.playToClient(type, codec, IThreadsafePacket::handleThreadsafe);
    } else {
      registrar.playToServer(type, codec, IThreadsafePacket::handleThreadsafe);
    }
  }

  public void sendToServer(CustomPacketPayload packet) {
    PacketDistributor.sendToServer(packet);
  }

  public void sendTo(CustomPacketPayload packet, Player player) {
    PacketHelper.sendToPlayer(player, packet);
  }

  public void sendToClientsAround(CustomPacketPayload packet, ServerLevel level, BlockPos pos) {
    PacketHelper.sendToPlayersTrackingPosition(level, pos, packet);
  }

  public void sendToTrackingAndSelf(CustomPacketPayload packet, Entity entity) {
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, packet);
  }

  public void sendToTracking(CustomPacketPayload packet, Entity entity) {
    PacketDistributor.sendToPlayersTrackingEntity(entity, packet);
  }
}
