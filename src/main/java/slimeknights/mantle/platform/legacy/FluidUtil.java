package slimeknights.mantle.platform.legacy;

import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.fluids.IFluidHandlerItem;

/** Helpers for fluids in items */
public class FluidUtil {
  private FluidUtil() {}

  /** Gets the fluid handler for the given stack */
  public static LazyOptional<IFluidHandlerItem> getFluidHandler(ItemStack stack) {
    return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM);
  }

  /** Gets the fluid in the first tank of the stack */
  public static java.util.Optional<slimeknights.mantle.platform.fluids.FluidStack> getFluidContained(ItemStack stack) {
    return getFluidHandler(stack).map(handler -> handler.getTanks() == 0 ? slimeknights.mantle.platform.fluids.FluidStack.EMPTY : handler.getFluidInTank(0)).filter(fluid -> !fluid.isEmpty());
  }
}
