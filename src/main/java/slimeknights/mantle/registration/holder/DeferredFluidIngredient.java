package slimeknights.mantle.registration.holder;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.platform.crafting.FluidIngredient;
import slimeknights.mantle.platform.crafting.FluidIngredientType;
import slimeknights.mantle.platform.registries.DeferredHolder;
import slimeknights.mantle.platform.registries.PlatformRegistries;

/** {@link DeferredHolder} for a {@link FluidIngredientType}. */
public class DeferredFluidIngredient<T extends FluidIngredient> extends DeferredHolder<FluidIngredientType<?>,FluidIngredientType<T>> {
  protected DeferredFluidIngredient(ResourceKey<FluidIngredientType<?>> key) {
    super(key);
  }

  /** Creates a new instance for the given resource location */
  public static <T extends FluidIngredient> DeferredFluidIngredient<T> createType(Identifier key) {
    return createType(ResourceKey.create(PlatformRegistries.Keys.FLUID_INGREDIENT_TYPES, key));
  }

  /** Creates a new instance for the given resource key */
  public static <T extends FluidIngredient> DeferredFluidIngredient<T> createType(ResourceKey<FluidIngredientType<?>> key) {
    return new DeferredFluidIngredient<>(key);
  }
}
