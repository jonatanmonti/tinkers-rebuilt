package slimeknights.mantle.platform.capabilities;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.platform.fluids.IFluidHandlerItem;
import slimeknights.mantle.platform.items.IItemHandler;

/** Lookups for inventories and tanks in blocks and items */
public class Capabilities {
  private Capabilities() {}

  private static Identifier id(String name) {
    return Identifier.fromNamespaceAndPath("mantle", name);
  }

  public static class FluidHandler {
    public static final BlockApiLookup<IFluidHandler,Direction> BLOCK = BlockApiLookup.get(id("fluid_handler"), IFluidHandler.class, Direction.class);
    public static final ItemApiLookup<IFluidHandlerItem,Void> ITEM = ItemApiLookup.get(id("fluid_handler"), IFluidHandlerItem.class, Void.class);
  }

  public static class ItemHandler {
    public static final BlockApiLookup<IItemHandler,Direction> BLOCK = BlockApiLookup.get(id("item_handler"), IItemHandler.class, Direction.class);
  }
}
