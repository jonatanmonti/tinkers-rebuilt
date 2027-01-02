package slimeknights.tconstruct.plugin.jei.util;

import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.plugin.jei.JeiFluids;
import slimeknights.tconstruct.library.recipe.display.RecipeSlot;

import java.util.List;

/** Wrapper around one or more JEI slots showing the same fluid */
public record FluidSlotWrapper(List<IRecipeSlotDrawable> slots) implements RecipeSlot<FluidStack> {
  @Override
  public FluidStack get() {
    return JeiFluids.displayed(slots.get(0));
  }

  @Override
  public void set(FluidStack ingredient) {
    set(List.of(ingredient));
  }

  @Override
  public void set(List<FluidStack> ingredients) {
    for (IRecipeSlotDrawable slot : slots) {
      slot.createDisplayOverrides().addIngredients(JeiFluids.TYPE, JeiFluids.list(ingredients));
    }
  }
}
