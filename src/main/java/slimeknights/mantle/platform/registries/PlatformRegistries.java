package slimeknights.mantle.platform.registries;

import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import slimeknights.mantle.platform.crafting.FluidIngredientType;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.platform.fluids.FluidType;

/** Registries which other loaders provide and vanilla lacks */
public class PlatformRegistries {
  private PlatformRegistries() {}

  public static class Keys {
    public static final ResourceKey<Registry<FluidType>> FLUID_TYPES = key("fluid_type");
    public static final ResourceKey<Registry<IngredientType<?>>> INGREDIENT_TYPES = key("ingredient_type");
    public static final ResourceKey<Registry<FluidIngredientType<?>>> FLUID_INGREDIENT_TYPES = key("fluid_ingredient_type");

    private static <T> ResourceKey<Registry<T>> key(String name) {
      return ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("mantle", name));
    }
  }

  public static final Registry<FluidType> FLUID_TYPES = FabricRegistryBuilder.create(Keys.FLUID_TYPES).buildAndRegister();
  public static final Registry<IngredientType<?>> INGREDIENT_TYPES = FabricRegistryBuilder.create(Keys.INGREDIENT_TYPES).buildAndRegister();
  public static final Registry<FluidIngredientType<?>> FLUID_INGREDIENT_TYPES = FabricRegistryBuilder.create(Keys.FLUID_INGREDIENT_TYPES).buildAndRegister();

  /** Loads the class */
  public static void init() {
    Registry.register(FLUID_INGREDIENT_TYPES, slimeknights.mantle.Mantle.getResource("simple"), slimeknights.mantle.platform.crafting.SimpleFluidIngredient.TYPE);
  }
}
