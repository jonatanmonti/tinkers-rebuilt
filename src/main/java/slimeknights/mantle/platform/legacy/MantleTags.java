package slimeknights.mantle.platform.legacy;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Tags from Mantle used by Tinkers */
public class MantleTags {
  public static class Items {
    public static final TagKey<Item> SPLASH_BOTTLE = tag("bottles/splash");
    public static final TagKey<Item> LINGERING_BOTTLE = tag("bottles/lingering");

    private static TagKey<Item> tag(String name) {
      return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", name));
    }
  }

  public static class Blocks {
    public static final TagKey<Block> GAUGES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("mantle", "gauges"));
    public static final TagKey<Block> ATTACHED_GAUGES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("mantle", "gauges/attached"));
  }

  public static class BlockEntities {
    /** Block entities whose tooltip shows just the capacity of the gauge */
    public static final TagKey<BlockEntityType<?>> HIDES_GAUGE_AMOUNT = TagKey.create(Registries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath("mantle", "hides_gauge_amount"));
    /** Block entities ignored by the gauge */
    public static final TagKey<BlockEntityType<?>> GAUGE_BLACKLIST = TagKey.create(Registries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath("mantle", "gauge_blacklist"));
  }

  public static class MenuTypes {
    /** Menus which can be closed to open a book in them */
    public static final TagKey<MenuType<?>> REPLACEABLE = TagKey.create(Registries.MENU, Identifier.fromNamespaceAndPath("mantle", "replaceable"));
  }
}
