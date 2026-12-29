package slimeknights.mantle.mixin.inject;

import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.EntityTypeExtension;

@Mixin(EntityType.class)
public abstract class EntityTypeExtensionMixin implements EntityTypeExtension {}
