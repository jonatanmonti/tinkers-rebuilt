package slimeknights.tconstruct.tools.logic;

import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.tools.entity.ModifiableArrow;

/** Dispenser behavior for a modifiable arrow item */
public class ModifiableArrowDispenserBehavior extends DefaultDispenseItemBehavior {
  public static final ModifiableArrowDispenserBehavior INSTANCE = new ModifiableArrowDispenserBehavior();

  private ModifiableArrowDispenserBehavior() {}

  @Override
  protected ItemStack execute(BlockSource source, ItemStack stack) {
    ServerLevel level = source.level();
    Direction direction = source.state().getValue(DispenserBlock.FACING);
    Position position = DispenserBlock.getDispensePosition(source);
    ModifiableArrow arrow = new ModifiableArrow(level, position.x(), position.y(), position.z());
    arrow.onCreate(stack, null);
    arrow.pickup = Pickup.ALLOWED;
    arrow.shoot(direction.getStepX(), direction.getStepY() + 0.1f, direction.getStepZ(), 1.1f, 6);
    level.addFreshEntity(arrow);
    stack.shrink(1);
    return stack;
  }

  @Override
  protected void playSound(BlockSource source) {
    source.level().levelEvent(LevelEvent.SOUND_DISPENSER_PROJECTILE_LAUNCH, source.pos(), 0);
  }
}
