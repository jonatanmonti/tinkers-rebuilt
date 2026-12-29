package slimeknights.mantle.platform.legacy;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Mining tier, only decides which blocks can be harvested. */
public interface Tier {
  /** Tag of blocks this tier cannot harvest */
  TagKey<Block> getIncorrectBlocksForDrops();
}
