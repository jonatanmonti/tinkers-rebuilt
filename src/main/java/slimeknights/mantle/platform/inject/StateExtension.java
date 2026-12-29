package slimeknights.mantle.platform.inject;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import slimeknights.mantle.platform.common.ItemAbility;

import javax.annotation.Nullable;

/** Methods Forge used to add to block states */
public interface StateExtension {
  private BlockState self() {
    return (BlockState) (Object) this;
  }

  /** Clicks the block, trying the item and then the empty hand like vanilla */
  default InteractionResult use(Level level, Player player, InteractionHand hand, BlockHitResult hit) {
    InteractionResult result = self().useItemOn(player.getItemInHand(hand), level, player, hand, hit);
    if (result instanceof InteractionResult.TryEmptyHandInteraction && hand == InteractionHand.MAIN_HAND) {
      return self().useWithoutItem(level, player, hit);
    }
    return result;
  }

  default boolean canHarvestBlock(BlockGetter level, BlockPos pos, Player player) {
    return player.hasCorrectToolForDrops(self());
  }

  /** Removes the block, letting the block react to the player first */
  default boolean onDestroyedByPlayer(Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
    self().getBlock().playerWillDestroy(level, pos, self(), player);
    return level.setBlock(pos, fluid.createLegacyBlock(), level.isClientSide() ? 11 : 3);
  }

  @Nullable
  default BlockState getToolModifiedState(UseOnContext context, ItemAbility action, boolean simulate) {
    BlockState modified = self().getBlock().getToolModifiedState(self(), context, action, simulate);
    return modified != null ? modified : slimeknights.mantle.platform.common.ToolStates.getModified(self(), context, action);
  }

  default boolean isSlimeBlock() {
    return self().is(net.minecraft.world.level.block.Blocks.SLIME_BLOCK) || self().getBlock().isSlimeBlock(self());
  }
}
