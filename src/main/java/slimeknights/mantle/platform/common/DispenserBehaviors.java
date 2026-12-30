package slimeknights.mantle.platform.common;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.platform.legacy.ArmorItem;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** What a dispenser does with our items. The behaviors are in the datapack, items get theirs as a default component */
public class DispenserBehaviors {
  private static final Map<Item,ResourceKey<List<DispenseBehavior>>> BEHAVIORS = new IdentityHashMap<>();

  private DispenserBehaviors() {}

  /** Sets the behavior for an item, call during common setup */
  public static void register(ItemLike item, ResourceKey<List<DispenseBehavior>> behavior) {
    BEHAVIORS.put(item.asItem(), behavior);
  }

  /** Adds the components to the items */
  public static void init() {
    DefaultItemComponentEvents.MODIFY.register(context -> {
      context.modify(item -> item instanceof ArmorItem && !BEHAVIORS.containsKey(item),
        (builder, registries, item) -> builder.set(DataComponents.DISPENSE_BEHAVIOR, registries.getOrThrow(DispenseBehaviorIds.EQUIPMENT)));
      context.modify(BEHAVIORS::containsKey,
        (builder, registries, item) -> builder.set(DataComponents.DISPENSE_BEHAVIOR, registries.getOrThrow(BEHAVIORS.get(item))));
    });
  }
}
