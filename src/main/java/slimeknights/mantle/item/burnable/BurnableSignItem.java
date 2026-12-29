package slimeknights.mantle.item.burnable;

import slimeknights.mantle.platform.common.FuelItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;

/**
 * Sign item with a burn time. Used in {@link slimeknights.mantle.registration.object.WoodBlockObject} registration.
 * @see BurnableBlockItem
 * @see BurnableHangingSignItem
 */
public class BurnableSignItem extends StandingAndWallBlockItem implements FuelItem {
  private final int burnTime;
  public BurnableSignItem(Properties properties, Block floorBlock, Block wallBlock, int burnTime) {
    super(floorBlock, wallBlock, Direction.DOWN, properties);
    this.burnTime = burnTime;
  }

  @Override
  public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
    return burnTime;
  }
}
