package slimeknights.mantle.registration.object;

import slimeknights.mantle.platform.registries.DeferredHolder;
import lombok.Getter;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;

import java.util.List;

/**
 * Object containing a block with slab, stairs, and fence variants
 */
@SuppressWarnings("unused")
@Getter
public class FenceBuildingBlockObject extends BuildingBlockObject {
  protected final DeferredHolder<Block,? extends Block> fenceHolder;

  /**
   * Creates a new object from a building block object plus a fence.
   * @param object  Previous building block object
   * @param fence   Fence object
   */
  public FenceBuildingBlockObject(BuildingBlockObject object, DeferredHolder<Block,? extends Block> fence) {
    super(object);
    this.fenceHolder = fence;
  }

  /** Gets the fence for this block */
  public FenceBlock getFence() {
    return (FenceBlock) fenceHolder.value();
  }

  @Override
  protected List<DeferredHolder<Block,? extends Block>> deferredHolders() {
    return List.of(DeferredHolder.<Block,Block>create(key), slabHolder, stairsHolder, fenceHolder);
  }
}
