package slimeknights.mantle.platform.legacy;

import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.platform.crafting.ICustomIngredient;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Stream;

/** Custom ingredient caching the matching items until datapacks reload */
public abstract class AbstractIngredient implements ICustomIngredient {
  private static volatile int reloads = 0;

  @Nullable
  private List<ItemStack> items;
  private int version = -1;

  /** Discards the cached items of all ingredients */
  public static void invalidateAll() {
    reloads++;
  }

  /** Finds all items matching the ingredient */
  protected abstract Stream<ItemStack> findItems();

  @Override
  public final Stream<ItemStack> getItems() {
    List<ItemStack> items = this.items;
    if (items == null || version != reloads) {
      version = reloads;
      items = findItems().toList();
      this.items = items;
    }
    return items.stream();
  }
}
