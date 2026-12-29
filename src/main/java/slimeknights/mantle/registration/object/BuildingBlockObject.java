package slimeknights.mantle.registration.object;

import lombok.Getter;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import slimeknights.mantle.platform.registries.DeferredHolder;

import java.util.List;

/**
 * Object containing a block with slab and stairs variants
 */
@SuppressWarnings("WeakerAccess")
@Getter
public class BuildingBlockObject extends ItemObject<Block,Block> implements MultiObject.Holders<Block> {
  protected final DeferredHolder<Block,? extends Block> slabHolder;
  protected final DeferredHolder<Block,? extends Block> stairsHolder;

  /**
   * Creates a new object from a ItemObject and some suppliers.
   * @param block   Base block
   * @param slab    Slab block
   * @param stairs  Stairs block
   */
  public BuildingBlockObject(DeferredHolder<Block,? extends Block> block, DeferredHolder<Block,? extends Block> slab, DeferredHolder<Block,? extends Block> stairs) {
    super(block);
    this.slabHolder = slab;
    this.stairsHolder = stairs;
  }

  /**
   * Creates a new object from another building block object, intended to be used in subclasses to copy properties
   * @param object   Object to copy
   */
  protected BuildingBlockObject(BuildingBlockObject object) {
    super(object);
    this.slabHolder = object.slabHolder;
    this.stairsHolder = object.stairsHolder;
  }

  /** Gets the slab for this block */
  public SlabBlock getSlab() {
    return (SlabBlock) slabHolder.value();
  }

  /** Gets the stairs for this block */
  public StairBlock getStairs() {
    return (StairBlock) stairsHolder.value();
  }

  @Override
  public List<Holder<Block>> holders() {
    return deferredHolders().stream().flatMap(holder -> holder.asOptional().stream()).toList();
  }

  /** Gets all blocks in this object, does not need them to be registered */
  protected List<DeferredHolder<Block,? extends Block>> deferredHolders() {
    return List.of(DeferredHolder.<Block,Block>create(key), slabHolder, stairsHolder);
  }
}
