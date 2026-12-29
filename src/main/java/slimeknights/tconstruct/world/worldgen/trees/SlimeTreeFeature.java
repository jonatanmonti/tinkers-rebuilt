package slimeknights.tconstruct.world.worldgen.trees;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import slimeknights.tconstruct.common.TinkerTags;

import java.util.List;
import java.util.Set;

/** Overworld slime tree */
public record SlimeTreeFeature(
  Holder<BlockStateProvider> trunkProvider, Holder<BlockStateProvider> leavesProvider, Holder<BlockStateProvider> vinesProvider,
  int baseHeight, int randomHeight, boolean canDoubleHeight, boolean hasVines, boolean planted
) implements Feature {
  public static final MapCodec<SlimeTreeFeature> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
    BlockStateProvider.CODEC.fieldOf("trunk_provider").forGetter(SlimeTreeFeature::trunkProvider),
    BlockStateProvider.CODEC.fieldOf("leaves_provider").forGetter(SlimeTreeFeature::leavesProvider),
    BlockStateProvider.CODEC.fieldOf("vines_provider").forGetter(SlimeTreeFeature::vinesProvider),
    Codec.INT.optionalFieldOf("base_height", 0).forGetter(SlimeTreeFeature::baseHeight),
    Codec.intRange(1, 64).optionalFieldOf("random_height", 1).forGetter(SlimeTreeFeature::randomHeight),
    Codec.BOOL.optionalFieldOf("can_double_height", false).forGetter(SlimeTreeFeature::canDoubleHeight),
    Codec.BOOL.optionalFieldOf("has_vines", false).forGetter(SlimeTreeFeature::hasVines),
    Codec.BOOL.optionalFieldOf("planted", false).forGetter(SlimeTreeFeature::planted)
  ).apply(inst, SlimeTreeFeature::new));

  @Override
  public MapCodec<SlimeTreeFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource rand, BlockPos origin) {
    // determine tree height
    int height = rand.nextInt(randomHeight) + baseHeight;
    if (canDoubleHeight && rand.nextInt(10) == 0) {
      height *= 2;
    }
    BlockPos ground = origin.below();
    if (level.isOutsideBuildHeight(ground) || level.isOutsideBuildHeight(origin.above(height)) || !isSlimySoilAt(level, ground)) {
      return false;
    }
    if (level.getBlockState(ground).is(BlockTags.DIRT)) {
      level.setBlock(ground, Blocks.DIRT.defaultBlockState(), 2);
    }
    Set<BlockPos> placed = Sets.newHashSet();
    this.placeTrunk(level, rand, height, origin, placed);
    this.placeCanopy(level, rand, height, origin, placed);
    if (placed.isEmpty()) {
      return false;
    }
    updateLeaves(level, placed);
    return true;
  }

  protected void placeTrunk(WorldGenLevel worldIn, RandomSource randomIn, int treeHeight, BlockPos blockPos, Set<BlockPos> blockPosSet) {
    while (treeHeight > 0) {
      this.setLog(worldIn, randomIn, blockPos, blockPosSet);

      blockPos = blockPos.above();
      treeHeight--;
    }
  }

  protected void placeCanopy(WorldGenLevel worldIn, RandomSource randomIn, int treeHeight, BlockPos blockPos, Set<BlockPos> blockPosSet) {
    blockPos = blockPos.above(treeHeight);
    for (int i = 0; i < 4; i++) {
      this.placeDiamondLayer(worldIn, randomIn, i + 1, blockPos.below(i), blockPosSet);
    }

    blockPos = blockPos.below(3);

    this.placeAir(worldIn, randomIn, blockPos.offset(+4, 0, 0), blockPosSet);
    this.placeAir(worldIn, randomIn, blockPos.offset(-4, 0, 0), blockPosSet);
    this.placeAir(worldIn, randomIn, blockPos.offset(0, 0, +4), blockPosSet);
    this.placeAir(worldIn, randomIn, blockPos.offset(0, 0, -4), blockPosSet);

    if (hasVines) {
      this.placeAir(worldIn, randomIn, blockPos.offset(+1, 0, +1), blockPosSet);
      this.placeAir(worldIn, randomIn, blockPos.offset(+1, 0, -1), blockPosSet);
      this.placeAir(worldIn, randomIn, blockPos.offset(-1, 0, +1), blockPosSet);
      this.placeAir(worldIn, randomIn, blockPos.offset(-1, 0, -1), blockPosSet);
    }

    //Drippers
    // stuck with only one block down because of leaf decay distance
    blockPos = blockPos.below();
    this.setLeaf(worldIn, randomIn, blockPos.offset(+3, 0, 0), blockPosSet);
    this.setLeaf(worldIn, randomIn, blockPos.offset(-3, 0, 0), blockPosSet);
    this.setLeaf(worldIn, randomIn, blockPos.offset(0, 0, -3), blockPosSet);
    this.setLeaf(worldIn, randomIn, blockPos.offset(0, 0, +3), blockPosSet);

    if (!hasVines) {
      this.setLeaf(worldIn, randomIn, blockPos.offset(+1, 0, +1), blockPosSet);
      this.setLeaf(worldIn, randomIn, blockPos.offset(-3, 0, 0), blockPosSet);
      this.setLeaf(worldIn, randomIn, blockPos.offset(-1, 0, +1), blockPosSet);
      this.setLeaf(worldIn, randomIn, blockPos.offset(-1, 0, -1), blockPosSet);
    }

    if (hasVines) {
      blockPos = blockPos.below();
      this.placeVine(worldIn, randomIn, blockPos.offset(+3, 0, 0), blockPosSet,
        this.getRandomizedVine(worldIn, randomIn, blockPos).setValue(VineBlock.UP, true));

      this.placeVine(worldIn, randomIn, blockPos.offset(-3, 0, 0), blockPosSet,
        this.getRandomizedVine(worldIn, randomIn, blockPos).setValue(VineBlock.UP, true));

      this.placeVine(worldIn, randomIn, blockPos.offset(0, 0, -3), blockPosSet,
        this.getRandomizedVine(worldIn, randomIn, blockPos).setValue(VineBlock.UP, true));

      this.placeVine(worldIn, randomIn, blockPos.offset(0, 0, +3), blockPosSet,
        this.getRandomizedVine(worldIn, randomIn, blockPos).setValue(VineBlock.UP, true));

      BlockState randomVine = this.getRandomizedVine(worldIn, randomIn, blockPos);
      this.placeVine(worldIn, randomIn, blockPos.offset(+2, 1, +2), blockPosSet,
        randomVine.setValue(VineBlock.UP, true));
      this.placeVine(worldIn, randomIn, blockPos.offset(+2, 0, +2), blockPosSet,
        randomVine);

      randomVine = this.getRandomizedVine(worldIn, randomIn, blockPos);
      this.placeVine(worldIn, randomIn, blockPos.offset(+2, 1, -2), blockPosSet,
        randomVine.setValue(VineBlock.UP, true));
      this.placeVine(worldIn, randomIn, blockPos.offset(+2, 0, -2), blockPosSet,
        randomVine);

      randomVine = this.getRandomizedVine(worldIn, randomIn, blockPos);
      this.placeVine(worldIn, randomIn, blockPos.offset(-2, 1, +2), blockPosSet,
        randomVine.setValue(VineBlock.UP, true));
      this.placeVine(worldIn, randomIn, blockPos.offset(-2, 0, +2), blockPosSet,
        randomVine);

      randomVine = this.getRandomizedVine(worldIn, randomIn, blockPos);
      this.placeVine(worldIn, randomIn, blockPos.offset(-2, 1, -2), blockPosSet,
        randomVine.setValue(VineBlock.UP, true));
      this.placeVine(worldIn, randomIn, blockPos.offset(-2, 0, -2), blockPosSet,
        randomVine);
    }
  }

  private void placeDiamondLayer(WorldGenLevel worldIn, RandomSource randomIn, int range, BlockPos blockPos, Set<BlockPos> blockPosSet) {
    for (int x = -range; x <= range; x++) {
      for (int z = -range; z <= range; z++) {
        if (Math.abs(x) + Math.abs(z) <= range) {
          BlockPos blockpos = blockPos.offset(x, 0, z);
          this.setLeaf(worldIn, randomIn, blockpos, blockPosSet);
        }
      }
    }
  }

  protected boolean setLog(WorldGenLevel worldIn, RandomSource randomIn, BlockPos blockPos, Set<BlockPos> blockPosSet) {
    if (!isAirOrLeavesAt(worldIn, blockPos)) {
      return false;
    }
    else {
      this.setBlock(worldIn, blockPos, trunkProvider.value().getState(worldIn, randomIn, blockPos));
      blockPosSet.add(blockPos.immutable());
      return true;
    }
  }

  protected boolean placeAir(WorldGenLevel worldIn, RandomSource random, BlockPos blockPos, Set<BlockPos> blockPosSet) {
    if (!isAirOrLeavesAt(worldIn, blockPos)) {
      return false;
    }
    else {
      this.setBlock(worldIn, blockPos, Blocks.AIR.defaultBlockState());
      blockPosSet.add(blockPos.immutable());
      return true;
    }
  }

  protected boolean setLeaf(WorldGenLevel worldIn, RandomSource random, BlockPos blockPos, Set<BlockPos> blockPosSet) {
    if (!isAirOrLeavesAt(worldIn, blockPos)) {
      return false;
    }
    else {
      this.setBlock(worldIn, blockPos, leavesProvider.value().getState(worldIn, random, blockPos));
      blockPosSet.add(blockPos.immutable());
      return true;
    }
  }

  protected boolean placeVine(WorldGenLevel worldIn, RandomSource random, BlockPos blockPos, Set<BlockPos> blockPosSet, BlockState vineState) {
    if (!isAirOrLeavesAt(worldIn, blockPos)) {
      return false;
    }
    else {
      this.setBlock(worldIn, blockPos, vineState);
      blockPosSet.add(blockPos.immutable());
      return true;
    }
  }

  private BlockState getRandomizedVine(WorldGenLevel worldIn, RandomSource random, BlockPos blockPos) {
    BlockState state = vinesProvider.value().getState(worldIn, random, blockPos);

    BooleanProperty[] sides = new BooleanProperty[] { VineBlock.NORTH, VineBlock.EAST, VineBlock.SOUTH, VineBlock.WEST };

    for (BooleanProperty side : sides) {
      state = state.setValue(side, false);
    }

    for (int i = random.nextInt(3) + 1; i > 0; i--) {
      state = state.setValue(sides[random.nextInt(sides.length)], true);
    }

    return state;
  }

  public static boolean isEmptyOrLogAt(LevelSimulatedReader reader, BlockPos blockPos) {
    return isReplaceableAt(reader, blockPos) || reader.isStateAtPosition(blockPos, state -> state.is(BlockTags.LOGS));
  }

  public static boolean isAirOrLeavesAt(LevelSimulatedReader reader, BlockPos blockPos) {
    return reader.isStateAtPosition(blockPos, state -> state.isAir() || state.is(BlockTags.LEAVES));
  }

  private static boolean isSlimySoilAt(LevelSimulatedReader reader, BlockPos blockPos) {
    return reader.isStateAtPosition(blockPos, state -> state.is(TinkerTags.Blocks.SLIMY_SOIL));
  }

  public static boolean isReplaceableAt(LevelSimulatedReader reader, BlockPos blockPos) {
    return reader.isStateAtPosition(blockPos, state -> state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES));
  }

  public static void setBlockStateAt(LevelWriter writer, BlockPos blockPos, BlockState state) {
    writer.setBlock(blockPos, state, 19);
  }

  /** Updates the distance to the log for all leaves around the tree */
  private static void updateLeaves(LevelAccessor world, Set<BlockPos> logs) {
    List<Set<BlockPos>> distanceList = Lists.newArrayList();
    for (int j = 0; j < 6; ++j) {
      distanceList.add(Sets.newHashSet());
    }

    BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();


    for (BlockPos logPos : Lists.newArrayList(logs)) {
      for (Direction direction : Direction.values()) {
        mutable.setWithOffset(logPos, direction);
        if (!logs.contains(mutable)) {
          BlockState blockstate = world.getBlockState(mutable);
          if (blockstate.hasProperty(BlockStateProperties.DISTANCE)) {
            distanceList.get(0).add(mutable.immutable());
            setBlockStateAt(world, mutable, blockstate.setValue(BlockStateProperties.DISTANCE, 1));
          }
        }
      }
    }

    for (int distance = 1; distance < 6; ++distance) {
      Set<BlockPos> current = distanceList.get(distance - 1);
      Set<BlockPos> next = distanceList.get(distance);

      for (BlockPos pos : current) {

        for (Direction direction : Direction.values()) {
          mutable.setWithOffset(pos, direction);
          if (!current.contains(mutable) && !next.contains(mutable)) {
            BlockState state = world.getBlockState(mutable);
            if (state.hasProperty(BlockStateProperties.DISTANCE)) {
              int stateDistance = state.getValue(BlockStateProperties.DISTANCE);
              if (stateDistance > distance + 1) {
                BlockState furtherState = state.setValue(BlockStateProperties.DISTANCE, distance + 1);
                setBlockStateAt(world, mutable, furtherState);
                next.add(mutable.immutable());
              }
            }
          }
        }
      }
    }
  }
}
