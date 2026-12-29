package slimeknights.mantle.platform.event.level;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;

/** Events for a block in the world */
@Getter
@RequiredArgsConstructor
public class BlockEvent extends Event {
  private final LevelAccessor level;
  private final BlockPos pos;
  private final BlockState state;

  /** Fired before a player breaks a block */
  @Getter
  public static class BreakEvent extends BlockEvent implements ICancellableEvent {
    private final Player player;
    @Setter
    private int expToDrop = 0;
    private boolean canceled = false;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public BreakEvent(Level level, BlockPos pos, BlockState state, Player player) {
      super(level, pos, state);
      this.player = player;
    }
  }
}
