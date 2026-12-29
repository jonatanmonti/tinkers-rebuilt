package slimeknights.mantle.platform.event.level;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.platform.event.Event;

import javax.annotation.Nullable;

/** Fired when a broken block is about to drop experience */
@Getter
public class BlockDropsEvent extends Event {
  private final ServerLevel level;
  private final BlockPos pos;
  private final BlockState state;
  @Nullable
  private final Entity breaker;
  private final ItemStack tool;
  @Setter
  private int droppedExperience;

  public BlockDropsEvent(ServerLevel level, BlockPos pos, BlockState state, @Nullable Entity breaker, ItemStack tool, int droppedExperience) {
    this.level = level;
    this.pos = pos;
    this.state = state;
    this.breaker = breaker;
    this.tool = tool;
    this.droppedExperience = droppedExperience;
  }
}
