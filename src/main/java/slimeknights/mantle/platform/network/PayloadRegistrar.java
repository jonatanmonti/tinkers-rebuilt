package slimeknights.mantle.platform.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** Registers packets with their handlers */
public class PayloadRegistrar {
  /** Handlers for packets to the client, the client initializer registers them as the server lacks the needed classes */
  public static final Map<CustomPacketPayload.Type<?>,BiConsumer<CustomPacketPayload,IPayloadContext>> CLIENT_HANDLERS = new LinkedHashMap<>();

  public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf,T> codec, BiConsumer<T,IPayloadContext> handler) {
    PayloadTypeRegistry.serverboundPlay().register(type, codec);
    ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload, context::player));
  }

  @SuppressWarnings("unchecked")
  public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf,T> codec, BiConsumer<T,IPayloadContext> handler) {
    // material and modifier syncing goes past the vanilla packet limit
    PayloadTypeRegistry.clientboundPlay().registerLarge(type, codec, 64 * 1024 * 1024);
    CLIENT_HANDLERS.put(type, (BiConsumer<CustomPacketPayload,IPayloadContext>) (BiConsumer<?,?>) handler);
  }
}
