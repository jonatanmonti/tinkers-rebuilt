package slimeknights.mantle.platform.event.lifecycle;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.platform.attributes.EntityAttributes;
import slimeknights.mantle.platform.event.Event;

import java.util.List;

/** Fired to add attributes to existing entities */
public class EntityAttributeModificationEvent extends Event {
  @SuppressWarnings("unchecked")
  public List<EntityType<? extends LivingEntity>> getTypes() {
    return BuiltInRegistries.ENTITY_TYPE.stream().filter(DefaultAttributes::hasSupplier).<EntityType<? extends LivingEntity>>map(type -> (EntityType<? extends LivingEntity>) type).toList();
  }

  public void add(EntityType<? extends LivingEntity> type, Holder<Attribute> attribute) {
    add(type, attribute, attribute.value().getDefaultValue());
  }

  public void add(EntityType<? extends LivingEntity> type, Holder<Attribute> attribute, double value) {
    EntityAttributes.add(type, attribute, value);
  }
}
