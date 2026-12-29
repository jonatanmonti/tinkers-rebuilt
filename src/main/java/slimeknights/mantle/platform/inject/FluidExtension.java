package slimeknights.mantle.platform.inject;

import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.FluidType;

/** Gets the type with the properties of a fluid */
public interface FluidExtension {
  default FluidType getFluidType() {
    return new FluidStack((Fluid) (Object) this, 1000).getFluidType();
  }
}
