package slimeknights.mantle.platform.legacy;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import slimeknights.mantle.client.SafeClientAccess;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

/** Enchantments of a stack as a map. Enchantments are now defined by datapacks. */
public class EnchantmentUtil {
  private EnchantmentUtil() {}

  /** Gets the enchantment registry */
  public static RegistryLookup<Enchantment> registry() {
    return SafeClientAccess.getRegistryAccess().lookupOrThrow(Registries.ENCHANTMENT);
  }

  /** Gets an enchantment, or null if a datapack removed it */
  @Nullable
  public static Holder<Enchantment> get(ResourceKey<Enchantment> key) {
    return SafeClientAccess.getRegistryAccess().lookup(Registries.ENCHANTMENT).flatMap(registry -> registry.get(key)).orElse(null);
  }

  /** Gets all enchantments */
  public static Stream<Holder<Enchantment>> all() {
    return registry().listElements().map(holder -> holder);
  }

  /** Converts the component to a map */
  public static Map<Holder<Enchantment>,Integer> toMap(ItemEnchantments enchantments) {
    Map<Holder<Enchantment>,Integer> map = new LinkedHashMap<>();
    for (Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
      map.put(entry.getKey(), entry.getIntValue());
    }
    return map;
  }

  /** Gets the enchantments on the stack, or stored in it for books */
  public static Map<Holder<Enchantment>,Integer> getEnchantments(ItemStack stack) {
    return toMap(EnchantmentHelper.getEnchantmentsForCrafting(stack));
  }

  /** Sets the enchantments on the stack, or stored in it for books */
  public static void setEnchantments(Map<Holder<Enchantment>,Integer> map, ItemStack stack) {
    ItemEnchantments.Mutable builder = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
    map.forEach(builder::set);
    ItemEnchantments enchantments = builder.toImmutable();
    stack.set(stack.is(Items.ENCHANTED_BOOK) ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, enchantments);
  }

  /** Gets the level written in the stack, ignoring the item */
  public static int getTagEnchantmentLevel(Holder<Enchantment> enchantment, ItemStack stack) {
    return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(enchantment);
  }
}
