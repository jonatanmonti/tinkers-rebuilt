package slimeknights.tconstruct.world.worldgen.trees;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;

/** Huge fungus growing on any block in a tag instead of on a single block */
public record SlimeFungusFeature(TagKey<Block> validBase, BlockState stem, BlockState hat, BlockState decor, BlockPredicate replaceable, boolean planted) implements Feature {
  public static final MapCodec<SlimeFungusFeature> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
    TagKey.codec(Registries.BLOCK).fieldOf("valid_base").forGetter(SlimeFungusFeature::validBase),
    BlockState.CODEC.fieldOf("stem_state").forGetter(SlimeFungusFeature::stem),
    BlockState.CODEC.fieldOf("hat_state").forGetter(SlimeFungusFeature::hat),
    BlockState.CODEC.fieldOf("decor_state").forGetter(SlimeFungusFeature::decor),
    BlockPredicate.CODEC.fieldOf("replaceable_blocks").forGetter(SlimeFungusFeature::replaceable),
    Codec.BOOL.optionalFieldOf("planted", false).forGetter(SlimeFungusFeature::planted)
  ).apply(inst, SlimeFungusFeature::new));

  @Override
  public MapCodec<SlimeFungusFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
    BlockState ground = level.getBlockState(origin.below());
    // vanilla only compares the ground to a single block, so hand it the one we just validated
    return ground.is(validBase) && new HugeFungusFeature(ground, stem, hat, decor, replaceable, planted).place(level, generator, random, origin);
  }
}
