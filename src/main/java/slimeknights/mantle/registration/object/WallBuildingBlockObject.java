package slimeknights.mantle.registration.object;

import slimeknights.mantle.platform.registries.DeferredHolder;
import lombok.Getter;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;

import java.util.List;

/**
 * Object containing a block with slab, stairs, and wall variants
 */
@SuppressWarnings("unused")
@Getter
public class WallBuildingBlockObject extends BuildingBlockObject {
  protected final DeferredHolder<Block,? extends Block> wallHolder;

  /**
   * Creates a new object from a building block object plus a wall.
   * @param object  Previous building block object
   * @param wall    Wall object
   */
  public WallBuildingBlockObject(BuildingBlockObject object, DeferredHolder<Block,? extends Block> wall) {
    super(object);
    this.wallHolder = wall;
  }

  /** Gets the wall for this block */
  public WallBlock getWall() {
    return (WallBlock) wallHolder.value();
  }

  @Override
  protected List<DeferredHolder<Block,? extends Block>> deferredHolders() {
    return List.of(DeferredHolder.<Block,Block>create(key), slabHolder, stairsHolder, wallHolder);
  }
}
