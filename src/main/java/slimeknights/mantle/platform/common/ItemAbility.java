package slimeknights.mantle.platform.common;

import net.minecraft.world.item.ItemStack;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Named action a tool may perform. Instances are unique by name. */
public final class ItemAbility {
  private static final Map<String,ItemAbility> ABILITIES = new ConcurrentHashMap<>();
  private final String name;

  private ItemAbility(String name) {
    this.name = name;
  }

  public static ItemAbility get(String name) {
    return ABILITIES.computeIfAbsent(name, ItemAbility::new);
  }

  public static Collection<ItemAbility> getActions() {
    return Collections.unmodifiableCollection(ABILITIES.values());
  }

  public String name() {
    return name;
  }

  @Override
  public String toString() {
    return "ItemAbility[" + name + "]";
  }

  /** Checks if the given stack supports this ability */
  public boolean test(ItemStack stack) {
    if (stack.isEmpty()) {
      return false;
    }
    return stack.canPerformAction(this);
  }

}
