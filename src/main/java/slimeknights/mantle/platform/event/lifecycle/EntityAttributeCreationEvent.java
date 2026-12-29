package slimeknights.mantle.platform.event.lifecycle;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import slimeknights.mantle.platform.event.Event;

/** Fired to set the attributes of our entities */
public class EntityAttributeCreationEvent extends Event {
  public void put(EntityType<? extends LivingEntity> type, AttributeSupplier attributes) {
    FabricDefaultAttributeRegistry.register(type, attributes);
  }
}
