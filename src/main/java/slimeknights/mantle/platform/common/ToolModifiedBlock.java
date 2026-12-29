package slimeknights.mantle.platform.common;

import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Block which changes when a tool is used on it, such as stripping logs */
public interface ToolModifiedBlock {
  /** Gets the new state, or null if the tool does nothing */
  @Nullable
  BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility toolAction, boolean simulate);
}
