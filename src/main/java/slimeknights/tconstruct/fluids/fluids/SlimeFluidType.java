package slimeknights.tconstruct.fluids.fluids;

import slimeknights.mantle.platform.fluids.FluidType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.tconstruct.common.TinkerTags;

import java.util.function.Consumer;

/** Fluid Type that does not affect slimes */
public class SlimeFluidType extends FluidType {
  public SlimeFluidType(Properties properties) {
    super(properties);
  }

  /** Slimes breathe in their own fluid */
  public boolean canDrownIn(LivingEntity entity) {
    return !entity.getType().is(TinkerTags.EntityTypes.SLIMES);
  }

  public static class Inverted extends SlimeFluidType {
    public Inverted(Properties properties) {
      super(properties);
    }

  }
}
