package slimeknights.tconstruct.plugin.jei.util;

import com.mojang.datafixers.util.Either;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotRichTooltipCallback;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import slimeknights.mantle.fluid.tooltip.FluidTooltipHandler;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.plugin.jei.JeiFluids;

import java.util.ArrayList;
import java.util.List;

/** Tooltip callback replacing the amount shown by JEI with our units */
@FunctionalInterface
public interface FluidTooltipCallback extends IRecipeSlotRichTooltipCallback {
  /** Translation key for the amount in JEI */
  String AMOUNT_KEY = "jei.tooltip.liquid.amount";

  /** Shows the fluid units */
  FluidTooltipCallback UNITS = (fluid, recipeSlotView, tooltip) -> FluidTooltipHandler.appendMaterial(fluid, tooltip);
  /** Hides the amount */
  FluidTooltipCallback NO_AMOUNT = (fluid, recipeSlotView, tooltip) -> {};

  @Override
  default void onRichTooltip(IRecipeSlotView recipeSlotView, ITooltipBuilder tooltip) {
    FluidStack fluid = JeiFluids.displayed(recipeSlotView);
    if (fluid.isEmpty()) {
      return;
    }
    List<Component> newTooltip = new ArrayList<>();
    onFluidTooltip(fluid, recipeSlotView, newTooltip);
    List<Either<FormattedText,TooltipComponent>> added = newTooltip.stream().map(Either::<FormattedText,TooltipComponent>left).toList();

    // our lines go where the amount was
    List<Either<FormattedText,TooltipComponent>> lines = tooltip.getLines();
    for (int i = 0; i < lines.size(); i++) {
      if (lines.get(i).left().orElse(null) instanceof Component component && component.getContents() instanceof TranslatableContents translatable && AMOUNT_KEY.equals(translatable.getKey())) {
        lines.remove(i);
        lines.addAll(i, added);
        return;
      }
    }
    // failed to find the tooltip to replace, so just append our stuff at the end
    lines.addAll(added);
  }

  /** Adds the lines for the fluid */
  void onFluidTooltip(FluidStack fluid, IRecipeSlotView recipeSlotView, List<Component> tooltip);
}
