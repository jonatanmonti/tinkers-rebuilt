package slimeknights.mantle.platform.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import java.util.function.BiConsumer;
import slimeknights.mantle.platform.network.IPayloadContext;
import slimeknights.mantle.platform.network.PayloadRegistrar;
import slimeknights.mantle.platform.network.PacketDistributor;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.mantle.client.model.FluidContainerItemModel;
import slimeknights.mantle.client.model.NbtKeyItemModel;
import slimeknights.mantle.client.model.OverridesItemModel;
import slimeknights.mantle.client.model.SpriteItemModel;
import slimeknights.mantle.command.client.MantleClientCommand;
import slimeknights.mantle.fluid.texture.FluidTextureManager;
import slimeknights.tconstruct.shared.TinkerClient;

/** Client entry point */
public class ClientEntry implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    SafeClientAccess.access = new ClientAccess();
    Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Mantle.getResource("overrides"), OverridesItemModel.Unbaked.MAP_CODEC);
    Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Mantle.getResource("sprites"), SpriteItemModel.Unbaked.MAP_CODEC);
    Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Mantle.getResource("fluid_container"), FluidContainerItemModel.Unbaked.MAP_CODEC);
    Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Mantle.getResource("nbt_key"), NbtKeyItemModel.Unbaked.MAP_CODEC);
    EarlyResources.register(FluidTextureManager.INSTANCE::onReloadSafe);
    TinkerClient.init();
    MantleClientCommand.init();
    PacketDistributor.clientSender = ClientPlayNetworking::send;
    PayloadRegistrar.CLIENT_HANDLERS.forEach(ClientEntry::registerHandler);
  }

  @SuppressWarnings("unchecked")
  private static void registerHandler(CustomPacketPayload.Type<?> type, BiConsumer<CustomPacketPayload,IPayloadContext> handler) {
    ClientPlayNetworking.registerGlobalReceiver((CustomPacketPayload.Type<CustomPacketPayload>)type, (payload, context) -> handler.accept(payload, context::player));
  }

  private static class ClientAccess implements SafeClientAccess.Access {
    @Override
    public TooltipKey getTooltipKey() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.hasShiftDown()) {
        return TooltipKey.SHIFT;
      }
      if (minecraft.hasControlDown()) {
        return TooltipKey.CONTROL;
      }
      return minecraft.hasAltDown() ? TooltipKey.ALT : TooltipKey.NORMAL;
    }

    @Nullable
    @Override
    public Player getPlayer() {
      return Minecraft.getInstance().player;
    }

    @Nullable
    @Override
    public Level getLevel() {
      return Minecraft.getInstance().level;
    }

    @Override
    public boolean isAdvancedTooltip() {
      return Minecraft.getInstance().options.advancedItemTooltips;
    }
  }
}
