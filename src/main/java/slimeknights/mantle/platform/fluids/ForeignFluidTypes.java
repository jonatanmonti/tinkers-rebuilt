package slimeknights.mantle.platform.fluids;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.common.SoundActions;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Builds fluid types for fluids from other mods out of the attributes Fabric API knows */
class ForeignFluidTypes {
  private ForeignFluidTypes() {}

  private static final Map<Fluid,FluidType> CACHE = new ConcurrentHashMap<>();

  static FluidType get(Fluid fluid) {
    return CACHE.computeIfAbsent(fluid, ForeignFluidTypes::create);
  }

  private static FluidType create(Fluid fluid) {
    FluidVariant variant = FluidVariant.of(fluid);
    FluidType.Properties properties = FluidType.Properties.create()
      .lightLevel(FluidVariantAttributes.getLuminance(variant))
      .temperature(FluidVariantAttributes.getTemperature(variant))
      .viscosity(FluidVariantAttributes.getViscosity(variant, null))
      .density(FluidVariantAttributes.isLighterThanAir(variant) ? -1000 : 1000)
      .sound(SoundActions.BUCKET_FILL, FluidVariantAttributes.getFillSound(variant))
      .sound(SoundActions.BUCKET_EMPTY, FluidVariantAttributes.getEmptySound(variant));
    Component name = FluidVariantAttributes.getName(variant);
    return new FluidType(properties) {
      @Override
      public Component getDescription() {
        return name;
      }

      @Override
      public String getDescriptionId() {
        return fluid.defaultFluidState().createLegacyBlock().getBlock().getDescriptionId();
      }
    };
  }
}
