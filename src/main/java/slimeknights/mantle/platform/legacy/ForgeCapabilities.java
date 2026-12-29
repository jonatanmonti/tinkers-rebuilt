package slimeknights.mantle.platform.legacy;

import slimeknights.mantle.platform.capabilities.Capabilities;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.platform.fluids.IFluidHandlerItem;
import slimeknights.mantle.platform.items.IItemHandler;

/** Capabilities shared with other mods */
public class ForgeCapabilities {
  private ForgeCapabilities() {}

  public static final Capability<IItemHandler> ITEM_HANDLER = Capability.create("item_handler", Capabilities.ItemHandler.BLOCK, null);
  public static final Capability<IFluidHandler> FLUID_HANDLER = Capability.create("fluid_handler", Capabilities.FluidHandler.BLOCK, null);
  public static final Capability<IFluidHandlerItem> FLUID_HANDLER_ITEM = Capability.create("fluid_handler_item", null, Capabilities.FluidHandler.ITEM);
  public static final Capability<IEnergyStorage> ENERGY = Capability.create("energy", null, null);
}
