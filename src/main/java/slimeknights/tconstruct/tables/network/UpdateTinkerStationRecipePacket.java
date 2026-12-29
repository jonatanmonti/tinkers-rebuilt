package slimeknights.tconstruct.tables.network;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import slimeknights.mantle.platform.legacy.RecipeLookup;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.tconstruct.library.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.platform.network.IPayloadContext;
import slimeknights.mantle.platform.legacy.IThreadsafePacket;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationRecipe;

/**
 * Packet to send the current crafting recipe to a player who opens the tinker station.
 * TODO 1.21: make record.
 */
public class UpdateTinkerStationRecipePacket implements IThreadsafePacket {
  private final BlockPos pos;
  private final Identifier recipe;
  public UpdateTinkerStationRecipePacket(BlockPos pos, Identifier recipe) {
    this.pos = pos;
    this.recipe = recipe;
  }

  public UpdateTinkerStationRecipePacket(RegistryFriendlyByteBuf buffer) {
    this.pos = buffer.readBlockPos();
    this.recipe = buffer.readIdentifier();
  }

  @Override
  public void encode(RegistryFriendlyByteBuf buffer) {
    buffer.writeBlockPos(pos);
    buffer.writeIdentifier(recipe);
  }

  @Override
  public void handleThreadsafe(IPayloadContext context) {
    ITinkerStationRecipe recipe = RecipeLookup.of(SafeClientAccess.getLevel()).holder(ResourceKey.create(Registries.RECIPE, this.recipe))
      .map(holder -> holder.value() instanceof ITinkerStationRecipe station ? station : null).orElse(null);
    if (recipe == null) {
      TConstruct.LOG.error("Failed to update Tinker Station Recipe at {}: unknown recipe {}", pos, this.recipe);
    } else {
      ClientHooks.updateStationRecipe.accept(pos, recipe);
    }
  }

}
