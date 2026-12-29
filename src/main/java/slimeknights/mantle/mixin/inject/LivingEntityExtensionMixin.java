package slimeknights.mantle.mixin.inject;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.LivingExtension;

@Mixin(LivingEntity.class)
public abstract class LivingEntityExtensionMixin implements LivingExtension {}
