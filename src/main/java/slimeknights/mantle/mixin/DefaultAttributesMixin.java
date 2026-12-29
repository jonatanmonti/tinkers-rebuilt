package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.attributes.EntityAttributes;

/** Adds our attributes to all entities */
@Mixin(DefaultAttributes.class)
public class DefaultAttributesMixin {
  @ModifyReturnValue(method = "getSupplier", at = @At("RETURN"))
  private static AttributeSupplier mantle$addAttributes(AttributeSupplier original, EntityType<? extends LivingEntity> type) {
    return EntityAttributes.apply(type, original);
  }
}
