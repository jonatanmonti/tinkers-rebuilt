package slimeknights.mantle.platform.attributes;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Adds attributes to entities which already exist, a mixin on the default attributes calls {@link #apply} */
public class EntityAttributes {
  private record Entry(Predicate<EntityType<?>> types, Holder<Attribute> attribute, double value) {}

  private static final List<Entry> ENTRIES = new ArrayList<>();
  private static final Map<EntityType<?>,AttributeSupplier> CACHE = new ConcurrentHashMap<>();

  private EntityAttributes() {}

  public static void add(Predicate<EntityType<?>> types, Holder<Attribute> attribute, double value) {
    ENTRIES.add(new Entry(types, attribute, value));
    CACHE.clear();
  }

  public static void add(EntityType<?> type, Holder<Attribute> attribute, double value) {
    add(t -> t == type, attribute, value);
  }

  public static void add(EntityType<?> type, Holder<Attribute> attribute) {
    add(type, attribute, attribute.value().getDefaultValue());
  }

  public static void addToAll(Holder<Attribute> attribute, double value) {
    add(t -> true, attribute, value);
  }

  public static void addToAll(Holder<Attribute> attribute) {
    addToAll(attribute, attribute.value().getDefaultValue());
  }

  /** Gets the supplier with the extra attributes */
  public static AttributeSupplier apply(EntityType<? extends LivingEntity> type, AttributeSupplier original) {
    if (original == null || ENTRIES.isEmpty()) {
      return original;
    }
    return CACHE.computeIfAbsent(type, t -> {
      AttributeSupplier.Builder builder = AttributeSupplier.builder();
      for (Entry entry : ENTRIES) {
        if (entry.types.test(t)) {
          builder.add(entry.attribute, entry.value);
        }
      }
      // the originals go last as the last one wins
      for (Map.Entry<Holder<Attribute>,AttributeInstance> entry : original.instances.entrySet()) {
        builder.add(entry.getKey(), entry.getValue().getBaseValue());
      }
      return builder.build();
    });
  }
}
