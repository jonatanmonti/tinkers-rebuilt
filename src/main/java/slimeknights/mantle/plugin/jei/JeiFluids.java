package slimeknights.mantle.plugin.jei;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import mezz.jei.api.fabric.constants.FabricTypes;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.ingredients.IIngredientTypeWithSubtypes;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;

import java.util.List;

/** Converts our fluids, measured in millibuckets, to those from JEI in Fabric, measured in droplets */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class JeiFluids {
  /** Droplets in a millibucket */
  private static final long DROPLETS = FluidConstants.BUCKET / 1000;
  /** Fluid ingredient type in JEI */
  public static final IIngredientTypeWithSubtypes<Fluid,IJeiFluidIngredient> TYPE = FabricTypes.FLUID_STACK;

  /** Converts an amount in millibuckets into droplets */
  public static long droplets(int amount) {
    return amount * DROPLETS;
  }

  /** Converts a fluid to JEI */
  public static IJeiFluidIngredient of(FluidStack fluid) {
    return new Ingredient(FluidVariant.of(fluid.getFluid(), fluid.getComponentsPatch()), droplets(fluid.getAmount()));
  }

  /** Converts a list of fluids to JEI, skipping any empty as JEI does not allow them */
  public static List<IJeiFluidIngredient> list(List<FluidStack> fluids) {
    return fluids.stream().filter(fluid -> !fluid.isEmpty()).map(JeiFluids::of).toList();
  }

  /** Converts a fluid from JEI */
  @SuppressWarnings("deprecation")
  public static FluidStack from(IJeiFluidIngredient ingredient) {
    FluidVariant variant = ingredient.getFluidVariant();
    if (variant.isBlank()) {
      return FluidStack.EMPTY;
    }
    // round up so tiny amounts are not lost
    return new FluidStack(variant.getFluid().builtInRegistryHolder(), (int)Math.ceilDiv(ingredient.getAmount(), DROPLETS), variant.getComponentsPatch());
  }

  /** Gets the fluid shown in the given slot */
  public static FluidStack displayed(IRecipeSlotView slot) {
    return slot.getDisplayedIngredient(TYPE).map(JeiFluids::from).orElse(FluidStack.EMPTY);
  }

  /** Fluid for JEI */
  private record Ingredient(FluidVariant getFluidVariant, long getAmount) implements IJeiFluidIngredient {}
}
