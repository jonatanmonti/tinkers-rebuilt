package slimeknights.mantle.platform.fluids;

import net.minecraft.resources.ResourceKey;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
public class BaseFlowingFluid extends FlowingFluid implements ITypedFluid {
  private final Properties properties;

  public BaseFlowingFluid(Properties properties) {
    super(Fluid.Properties.of().explosionResistance(properties.explosionResistance));
    this.properties = properties;
  }

  @Override
  public FluidType getFluidType() {
    return properties.type.get();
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
  public ResourceKey<Item> getBucket() {
    return properties.bucket != null ? properties.bucket.get().builtInRegistryHolder().key() : super.getBucket();
  }

  @Override
  protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState fluid, Direction direction) {
    return direction == Direction.DOWN && !fluid.is(this);
  }

  @Override
  public int getTickDelay(LevelReader level) {
    return properties.tickRate;
  }

  @Override
  protected BlockState createLegacyBlock(FluidState state) {
    if (properties.block != null) {
      return properties.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
    return Blocks.AIR.defaultBlockState();
  }

  @Override
  public Optional<SoundEvent> getPickupSound() {
    return Optional.ofNullable(getFluidType().getSound(SoundActions.BUCKET_FILL));
  }

  @Override
  public double getFlowScale(Level level) {
    return getFluidType().getMotionScale();
  }

  @Override
  public boolean canEntitySprintInFluid(LivingEntity entity) {
    return true;
  }

  @Override
  public boolean canEntityMoveDown(Entity entity) {
    return getFluidType().isCanSwim();
  }

  @Override
  public float getFallDistanceMultiplier() {
    return 0.5f;
  }

  @Setter
  @Accessors(fluent = true)
  public static class Properties {
    private final Supplier<? extends FluidType> type;
    @Nullable
    private Supplier<? extends Item> bucket;
    @Nullable
    private Supplier<? extends LiquidBlock> block;
    private int slopeFindDistance = 4;
    private int levelDecreasePerBlock = 1;
    private float explosionResistance = 1;
    private int tickRate = 5;

    public Properties(Supplier<? extends FluidType> type) {
      this.type = type;
    }
  }
}
