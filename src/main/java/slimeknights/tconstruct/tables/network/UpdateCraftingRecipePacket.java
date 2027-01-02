package slimeknights.tconstruct.tables.network;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.crafting.CraftingRecipe;
import slimeknights.mantle.network.codec.MantleStreamCodecs;
import slimeknights.mantle.platform.network.IPayloadContext;
import slimeknights.mantle.platform.legacy.BlockEntityPacket;
import slimeknights.tconstruct.tables.block.entity.table.CraftingStationBlockEntity;

/**
 * Packet to send the current crafting recipe to a player who opens the crafting station.
 * TODO 1.21: make record.
 */
public class UpdateCraftingRecipePacket implements BlockEntityPacket<CraftingStationBlockEntity> {
  private final BlockPos pos;
  private final RecipeHolder<?> recipe;
  public UpdateCraftingRecipePacket(BlockPos pos, RecipeHolder<CraftingRecipe> recipe) {
    this.pos = pos;
    this.recipe = recipe;
  }

  public UpdateCraftingRecipePacket(RegistryFriendlyByteBuf buffer) {
    this.pos = buffer.readBlockPos();
    this.recipe = MantleStreamCodecs.RECIPE.decode(buffer);
  }

  @Override
  public void encode(RegistryFriendlyByteBuf buffer) {
    buffer.writeBlockPos(pos);
    // the client does not know the vanilla recipes, so send everything
    MantleStreamCodecs.RECIPE.encode(buffer, recipe);
  }

  @Override
  public BlockPos pos() {
    return pos;
  }

  @Override
  public Class<CraftingStationBlockEntity> blockEntityType() {
    return CraftingStationBlockEntity.class;
  }

  @Override
  public void handleBlockEntity(IPayloadContext context, CraftingStationBlockEntity be) {
    if (recipe.value() instanceof CraftingRecipe crafting) {
      be.updateRecipe(new RecipeHolder<>(recipe.id(), crafting));
    }
  }
}
