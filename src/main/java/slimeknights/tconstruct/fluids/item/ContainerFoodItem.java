package slimeknights.tconstruct.fluids.item;

import slimeknights.mantle.platform.legacy.FluidItemProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.item.ConstantFluidHandlerItem;
import slimeknights.mantle.item.EdibleItem;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.legacy.ICapabilityProvider;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Drinkable item which also works as a container for a fluid */
public class ContainerFoodItem extends EdibleItem {
  private final Supplier<FluidStack> fluid;
  public ContainerFoodItem(Item.Properties props, Supplier<FluidStack> fluid) {
    super(props);
    this.fluid = fluid;
  }

  @Override
  public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
    return new FluidItemProvider(new ConstantFluidHandlerItem(fluid.get(), stack));
  }
}
