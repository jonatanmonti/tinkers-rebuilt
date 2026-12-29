package slimeknights.mantle.platform.legacy;

import net.minecraft.core.Direction;
import slimeknights.mantle.platform.fluids.IFluidHandlerItem;

import javax.annotation.Nullable;

/** Capability provider with just a fluid handler */
public record FluidItemProvider(IFluidHandlerItem handler) implements ICapabilityProvider {
  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
    return capability == ForgeCapabilities.FLUID_HANDLER_ITEM ? LazyOptional.of(() -> handler).cast() : LazyOptional.empty();
  }
}
