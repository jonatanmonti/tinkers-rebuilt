package slimeknights.mantle.platform.inject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import slimeknights.mantle.platform.common.ItemAbility;

import javax.annotation.Nullable;

/** Block behavior which vanilla has no hook for, or splits in several hooks. The mixins call these. */
public interface BlockExtension {
  /** Called when a block is clicked, before the vanilla methods. Return null to continue with the vanilla methods. */
  @Nullable
  default InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    return null;
  }

  /** Called when the block or its state changes, before the block entity is removed. Return value of {@link #hasRemoveHook()} must be true to be called. */
  default void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {}

  /** Gets the path type of this block for mobs, null for the vanilla logic */
  @Nullable
  default PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
    return null;
  }

  /** Gets the piston reaction of this block, null for the one in the properties */
  @Nullable
  default PushReaction getPistonPushReaction(BlockState state) {
    return null;
  }

  default boolean isSlimeBlock(BlockState state) {
    return false;
  }

  /** If true, pistons move this block along with the other. Return null for vanilla logic */
  @Nullable
  default Boolean canStickTo(BlockState state, BlockState other) {
    return null;
  }

  default void onMinecartPass(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {}

  @Nullable
  default BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility action, boolean simulate) {
    return null;
  }

  /** Beacon color for this block, null if it does not change the beam */
  @Nullable
  default float[] getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beaconPos) {
    return null;
  }

  /** Called to pass the entity motion after landing on the block */
  default void updateEntityAfterFallOn(BlockGetter level, Entity entity) {}

  /** If true, the block pulls and pushes its neighbors when moved by a piston */
  default boolean isStickyBlock(BlockState state) {
    return false;
  }
}
