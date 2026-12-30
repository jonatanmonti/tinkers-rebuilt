package slimeknights.tconstruct.common.registration;

import slimeknights.mantle.platform.registries.DeferredItem;
import slimeknights.mantle.registration.object.MetalItemObject;
import slimeknights.mantle.registration.object.WallBuildingBlockObject;
import slimeknights.mantle.registration.object.FenceBuildingBlockObject;
import slimeknights.mantle.registration.object.BuildingBlockObject;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import java.util.function.Supplier;
import java.util.function.Function;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import slimeknights.mantle.platform.registries.DeferredHolder;
import slimeknights.mantle.registration.deferred.BlockDeferredRegister;
import slimeknights.tconstruct.common.registration.GeodeItemObject.BudSize;

import java.util.Map;

/** Additional methods in deferred register extension */
@SuppressWarnings("UnusedReturnValue")
public class BlockDeferredRegisterExtension extends BlockDeferredRegister {
  public BlockDeferredRegisterExtension(String modID) {
    super(modID);
  }

  /**
   * Registers a geode block
   * @param name         Geode name
   * @param color        Color of the geode
   * @param blockSound   Sound of the block and budding block
   * @param props        Item props
   * @return The geode block
   */
  public GeodeItemObject registerGeode(String name, MapColor color, ResourceKey<BlockSoundSet> blockSound, SoundEvent chimeSound, Map<BudSize,ResourceKey<BlockSoundSet>> clusterSounds, int baseLight, Item.Properties props) {
    DeferredItem<Item> shard = DeferredItem.createItem(itemRegister.<Item>register(name, () -> new Item(props)).getId());
    return new GeodeItemObject(shard, this, color, blockSound, chimeSound, clusterSounds, baseLight, props);
  }

  /** Registers a metal with a custom block */
  public MetalItemObject registerMetal(String name, Supplier<Block> block, Function<? super Block,? extends BlockItem> blockItem, Item.Properties itemProps) {
    return registerMetal(name).blockItem(blockItem).ingotNugget(itemProps).block(block);
  }

  /** Registers a metal with a simple block */
  public MetalItemObject registerMetal(String name, BlockBehaviour.Properties props, Function<? super Block,? extends BlockItem> blockItem, Item.Properties itemProps) {
    return registerMetal(name, () -> new Block(props), blockItem, itemProps);
  }

  /** Registers a building block with slabs and stairs */
  public BuildingBlockObject registerBuilding(String name, BlockBehaviour.Properties props, Function<? super Block,? extends BlockItem> blockItem) {
    return registerBuilding(name, props).blockItem(blockItem).build();
  }

  /** Registers a building block with slabs, stairs, and walls */
  public WallBuildingBlockObject registerWallBuilding(String name, BlockBehaviour.Properties props, Function<? super Block,? extends BlockItem> blockItem) {
    return registerBuilding(name, props).blockItem(blockItem).wall();
  }

  /** Registers a building block with slabs, stairs, and fences */
  public FenceBuildingBlockObject registerFenceBuilding(String name, BlockBehaviour.Properties props, Function<? super Block,? extends BlockItem> blockItem) {
    return registerBuilding(name, props).blockItem(blockItem).fence();
  }
}
