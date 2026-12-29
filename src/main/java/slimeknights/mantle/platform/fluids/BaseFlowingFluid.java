package slimeknights.mantle.platform.fluids;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import slimeknights.mantle.platform.common.SoundActions;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Supplier;

/** Fluid which can be placed in the world, using a {@link FluidType} for its properties */
public abstract class BaseFlowingFluid extends FlowingFluid implements ITypedFluid {
  private final Properties properties;

  protected BaseFlowingFluid(Properties properties) {
    this.properties = properties;
  }

  @Override
  public FluidType getFluidType() {
    return properties.type.get();
  }

  @Override
  public Fluid getFlowing() {
    return properties.flowing.get();
  }

  @Override
  public Fluid getSource() {
    return properties.still.get();
  }

  @Override
  protected boolean canConvertToSource(ServerLevel level) {
    return false;
  }

  @Override
  protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
    BlockEntity be = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
    Block.dropResources(state, level, pos, be);
  }

  @Override
  protected int getSlopeFindDistance(LevelReader level) {
    return properties.slopeFindDistance;
  }

  @Override
  protected int getDropOff(LevelReader level) {
    return properties.levelDecreasePerBlock;
  }

  @Override
  public Item getBucket() {
    return properties.bucket != null ? properties.bucket.get() : Items.AIR;
  }

  @Override
  protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
    return direction == Direction.DOWN && !isSame(fluid);
  }

  @Override
  public int getTickDelay(LevelReader level) {
    return properties.tickRate;
  }

  @Override
  protected float getExplosionResistance() {
    return properties.explosionResistance;
  }

  @Override
  protected BlockState createLegacyBlock(FluidState state) {
    if (properties.block != null) {
      return properties.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
    return Blocks.AIR.defaultBlockState();
  }

  @Override
  public boolean isSame(Fluid fluid) {
    return fluid == getSource() || fluid == getFlowing();
  }

  @Override
  public Optional<SoundEvent> getPickupSound() {
    return Optional.ofNullable(getFluidType().getSound(SoundActions.BUCKET_FILL));
  }

  public static class Flowing extends BaseFlowingFluid {
    public Flowing(Properties properties) {
      super(properties);
      registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
    }

    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid,FluidState> builder) {
      super.createFluidStateDefinition(builder);
      builder.add(LEVEL);
    }

    @Override
    public int getAmount(FluidState state) {
      return state.getValue(LEVEL);
    }

    @Override
    public boolean isSource(FluidState state) {
      return false;
    }
  }

  public static class Source extends BaseFlowingFluid {
    public Source(Properties properties) {
      super(properties);
    }

    @Override
    public int getAmount(FluidState state) {
      return 8;
    }

    @Override
    public boolean isSource(FluidState state) {
      return true;
    }
  }

  @Setter
  @Accessors(fluent = true)
  public static class Properties {
    private final Supplier<? extends FluidType> type;
    private final Supplier<? extends Fluid> still;
    private final Supplier<? extends Fluid> flowing;
    @Nullable
    private Supplier<? extends Item> bucket;
    @Nullable
    private Supplier<? extends LiquidBlock> block;
    private int slopeFindDistance = 4;
    private int levelDecreasePerBlock = 1;
    private float explosionResistance = 1;
    private int tickRate = 5;

    public Properties(Supplier<? extends FluidType> type, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
      this.type = type;
      this.still = still;
      this.flowing = flowing;
    }
  }
}
