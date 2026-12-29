package slimeknights.tconstruct.tables.block;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.shared.block.TableBlock;

public abstract class TabbedTableBlock extends TableBlock implements ITabbedBlock {

  public TabbedTableBlock(Properties builder) {
    super(builder);
  }

  @Override
  public InteractionResult openGui(BlockState state, Level world, BlockPos pos, Player player) {
    return super.openGui(state, world, pos, player);
  }
}
