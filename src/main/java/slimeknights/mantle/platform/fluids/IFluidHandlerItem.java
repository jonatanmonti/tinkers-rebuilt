package slimeknights.mantle.platform.fluids;

import net.minecraft.world.item.ItemStack;

/** Fluid handler inside an item, which may change the item when used */
public interface IFluidHandlerItem extends IFluidHandler {
  ItemStack getContainer();
}
