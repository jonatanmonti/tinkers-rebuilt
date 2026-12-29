package slimeknights.tconstruct.library.tools.item;

import slimeknights.mantle.platform.legacy.Tier;

/** Dummy tier implementation to allow Tinkers' Construct to make modifiable items extend TieredItem, for piglin compat */
public enum TinkerTier implements Tier {
  INSTANCE;

  @Override
  public net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() {
    return net.minecraft.tags.BlockTags.INCORRECT_FOR_WOODEN_TOOL;
  }
}
