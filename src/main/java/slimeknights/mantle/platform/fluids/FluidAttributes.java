package slimeknights.mantle.platform.fluids;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import slimeknights.mantle.platform.common.SoundActions;

import java.util.Optional;

/** Tells other mods about our fluids, such as the name shown in recipe viewers */
public class FluidAttributes implements FluidVariantAttributeHandler {
  private static final FluidAttributes INSTANCE = new FluidAttributes();

  private FluidAttributes() {}

  /** Registers the attributes for all fluids of the mod */
  public static void register(String namespace) {
    for (Fluid fluid : BuiltInRegistries.FLUID) {
      if (BuiltInRegistries.FLUID.getKey(fluid).getNamespace().equals(namespace)) {
        FluidVariantAttributes.register(fluid, INSTANCE);
      }
    }
  }

  @SuppressWarnings("deprecation")
  private static FluidStack stack(FluidVariant variant) {
    return new FluidStack(variant.getFluid().builtInRegistryHolder(), FluidType.BUCKET_VOLUME, variant.getComponentsPatch());
  }

  @Override
  public Component getName(FluidVariant variant) {
    return stack(variant).getHoverName();
  }

  @Override
  public Optional<SoundEvent> getFillSound(FluidVariant variant) {
    FluidStack stack = stack(variant);
    return Optional.ofNullable(stack.getFluidType().getSound(stack, SoundActions.BUCKET_FILL));
  }

  @Override
  public Optional<SoundEvent> getEmptySound(FluidVariant variant) {
    FluidStack stack = stack(variant);
    return Optional.ofNullable(stack.getFluidType().getSound(stack, SoundActions.BUCKET_EMPTY));
  }

  @Override
  public int getLightEmission(FluidVariant variant) {
    FluidStack stack = stack(variant);
    return Math.clamp(stack.getFluidType().getLightLevel(stack), 0, 15);
  }

  @Override
  public int getTemperature(FluidVariant variant) {
    FluidStack stack = stack(variant);
    return Math.max(0, stack.getFluidType().getTemperature(stack));
  }

  @Override
  public int getViscosity(FluidVariant variant, @Nullable Level level) {
    FluidStack stack = stack(variant);
    return Math.max(1, stack.getFluidType().getViscosity(stack));
  }

  @Override
  public boolean isLighterThanAir(FluidVariant variant) {
    FluidStack stack = stack(variant);
    return stack.getFluidType().getDensity(stack) < 0;
  }
}
