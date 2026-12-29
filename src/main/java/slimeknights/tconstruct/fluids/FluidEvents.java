package slimeknights.tconstruct.fluids;

import slimeknights.mantle.platform.legacy.FluidItemProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import slimeknights.mantle.platform.legacy.AttachCapabilitiesEvent;
import slimeknights.mantle.platform.event.SubscribeEvent;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.FluidType;
import slimeknights.tconstruct.TConstruct;
import slimeknights.mantle.item.ConstantFluidHandlerItem;

/**
 * Event subscriber for modifier events
 * Note the way the subscribers are set up, technically works on anything that has the tic_modifiers tag
 */
@SuppressWarnings("unused")
public class FluidEvents {

  @SubscribeEvent
  static void attachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
    ItemStack stack = event.getObject();
    if (event.getObject().is(Items.POWDER_SNOW_BUCKET)) {
      event.addCapability(
        TConstruct.getResource("powdered_snow"),
        new FluidItemProvider(new ConstantFluidHandlerItem(new FluidStack(TinkerFluids.powderedSnow.get(), FluidType.BUCKET_VOLUME), stack, Items.BUCKET.getDefaultInstance())));
    }
  }
}
