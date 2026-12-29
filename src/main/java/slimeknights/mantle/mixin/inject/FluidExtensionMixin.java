package slimeknights.mantle.mixin.inject;

import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.FluidExtension;

@Mixin(Fluid.class)
public abstract class FluidExtensionMixin implements FluidExtension {}
