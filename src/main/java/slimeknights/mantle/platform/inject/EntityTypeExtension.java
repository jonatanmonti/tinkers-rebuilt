package slimeknights.mantle.platform.inject;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/** Tag check for entity types */
public interface EntityTypeExtension {
  default boolean is(TagKey<EntityType<?>> tag) {
    return ((EntityType<?>) (Object) this).builtInRegistryHolder().is(tag);
  }
}
