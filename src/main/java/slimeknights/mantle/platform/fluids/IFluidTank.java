package slimeknights.mantle.platform.fluids;

import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;

/** Single fluid container */
public interface IFluidTank {
  FluidStack getFluid();
  int getFluidAmount();
  int getCapacity();
  boolean isFluidValid(FluidStack stack);
  int fill(FluidStack resource, FluidAction action);
  FluidStack drain(int maxDrain, FluidAction action);
  FluidStack drain(FluidStack resource, FluidAction action);
}
