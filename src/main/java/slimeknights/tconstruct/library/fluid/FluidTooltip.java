package slimeknights.tconstruct.library.fluid;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import slimeknights.mantle.platform.fluids.FluidStack;

import java.util.List;

/** Shows amounts of molten fluids using ingots and nuggets */
public class FluidTooltip {
  private FluidTooltip() {}

  /** Adds the amount of fluid to the tooltip */
  public static void append(FluidStack fluid, List<Component> tooltip) {
    int amount = fluid.getAmount();
    amount = append(tooltip, "ingot", amount, 90);
    amount = append(tooltip, "nugget", amount, 10);
    append(tooltip, "millibucket", amount, 1);
  }

  private static int append(List<Component> tooltip, String unit, int amount, int divisor) {
    int full = amount / divisor;
    if (full > 0) {
      tooltip.add(Component.translatable("gui.mantle.fluid." + unit, full).withStyle(ChatFormatting.GRAY));
    }
    return amount % divisor;
  }
}
