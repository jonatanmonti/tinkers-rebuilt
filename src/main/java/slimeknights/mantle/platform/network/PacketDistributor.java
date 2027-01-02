package slimeknights.mantle.platform.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

import slimeknights.mantle.platform.legacy.WrittenPacket;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/** Helpers to send packets */
public class PacketDistributor {
  private PacketDistributor() {}

  /** Sends to the server, set by the client initializer */
  public static Consumer<CustomPacketPayload> clientSender = payload -> {
    throw new IllegalStateException("Cannot send packets to the server from the server");
  };

  private static void send(Collection<ServerPlayer> players, CustomPacketPayload payload, CustomPacketPayload... payloads) {
    if (players.isEmpty()) {
      return;
    }
    // same registries for everyone, so writing it once is enough
    RegistryAccess access = players.iterator().next().registryAccess();
    send(players, WrittenPacket.of(payload, access));
    for (CustomPacketPayload extra : payloads) {
      send(players, WrittenPacket.of(extra, access));
    }
  }

  private static void send(Collection<ServerPlayer> players, CustomPacketPayload payload) {
    for (ServerPlayer player : players) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  public static void sendToServer(CustomPacketPayload payload) {
    clientSender.accept(payload);
  }

  public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... payloads) {
    send(List.of(player), payload, payloads);
  }

  public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos pos, CustomPacketPayload payload, CustomPacketPayload... payloads) {
    send(PlayerLookup.tracking(level, pos), payload, payloads);
  }

  /** Fabric's lookup excludes the player itself when the entity is a player */
  public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload, CustomPacketPayload... payloads) {
    send(PlayerLookup.tracking(entity).stream().filter(player -> player != entity).toList(), payload, payloads);
  }

  public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload, CustomPacketPayload... payloads) {
    sendToPlayersTrackingEntity(entity, payload, payloads);
    if (entity instanceof ServerPlayer player) {
      sendToPlayer(player, payload, payloads);
    }
  }
}
