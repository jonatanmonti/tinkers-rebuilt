package slimeknights.mantle.platform.legacy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Vanilla mining tiers, in order */
@Getter
@RequiredArgsConstructor
public enum Tiers implements Tier {
  WOOD(BlockTags.INCORRECT_FOR_WOODEN_TOOL),
  GOLD(BlockTags.INCORRECT_FOR_GOLD_TOOL),
  STONE(BlockTags.INCORRECT_FOR_STONE_TOOL),
  COPPER(BlockTags.INCORRECT_FOR_COPPER_TOOL),
  IRON(BlockTags.INCORRECT_FOR_IRON_TOOL),
  DIAMOND(BlockTags.INCORRECT_FOR_DIAMOND_TOOL),
  NETHERITE(BlockTags.INCORRECT_FOR_NETHERITE_TOOL);

  private final TagKey<Block> incorrectBlocksForDrops;
}
