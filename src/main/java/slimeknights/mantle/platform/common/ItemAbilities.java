package slimeknights.mantle.platform.common;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TridentItem;

/** Vanilla tool actions */
public class ItemAbilities {
  private ItemAbilities() {}

  public static final ItemAbility AXE_DIG = ItemAbility.get("axe_dig");
  public static final ItemAbility PICKAXE_DIG = ItemAbility.get("pickaxe_dig");
  public static final ItemAbility SHOVEL_DIG = ItemAbility.get("shovel_dig");
  public static final ItemAbility HOE_DIG = ItemAbility.get("hoe_dig");
  public static final ItemAbility SWORD_DIG = ItemAbility.get("sword_dig");
  public static final ItemAbility SHEARS_DIG = ItemAbility.get("shears_dig");
  public static final ItemAbility AXE_STRIP = ItemAbility.get("axe_strip");
  public static final ItemAbility AXE_SCRAPE = ItemAbility.get("axe_scrape");
  public static final ItemAbility AXE_WAX_OFF = ItemAbility.get("axe_wax_off");
  public static final ItemAbility SHOVEL_FLATTEN = ItemAbility.get("shovel_flatten");
  public static final ItemAbility SHOVEL_DOUSE = ItemAbility.get("shovel_douse");
  public static final ItemAbility SWORD_SWEEP = ItemAbility.get("sword_sweep");
  public static final ItemAbility SHEARS_HARVEST = ItemAbility.get("shears_harvest");
  public static final ItemAbility SHEARS_REMOVE_ARMOR = ItemAbility.get("shears_remove_armor");
  public static final ItemAbility SHEARS_CARVE = ItemAbility.get("shears_carve");
  public static final ItemAbility SHEARS_DISARM = ItemAbility.get("shears_disarm");
  public static final ItemAbility SHEARS_TRIM = ItemAbility.get("shears_trim");
  public static final ItemAbility HOE_TILL = ItemAbility.get("hoe_till");
  public static final ItemAbility SHIELD_BLOCK = ItemAbility.get("shield_block");
  public static final ItemAbility FISHING_ROD_CAST = ItemAbility.get("fishing_rod_cast");
  public static final ItemAbility TRIDENT_THROW = ItemAbility.get("trident_throw");
  public static final ItemAbility BRUSH_BRUSH = ItemAbility.get("brush_brush");
  public static final ItemAbility FIRESTARTER_LIGHT = ItemAbility.get("firestarter_light");
  public static final ItemAbility SPYGLASS_SCOPE = ItemAbility.get("spyglass_scope");

  /** Abilities of items which do not implement our interface */
  public static boolean vanillaCanPerform(ItemStack stack, ItemAbility ability) {
    return switch (ability.name()) {
      case "axe_dig", "axe_strip", "axe_scrape", "axe_wax_off" -> stack.is(ItemTags.AXES);
      case "pickaxe_dig" -> stack.is(ItemTags.PICKAXES);
      case "shovel_dig", "shovel_flatten", "shovel_douse" -> stack.is(ItemTags.SHOVELS);
      case "hoe_dig", "hoe_till" -> stack.is(ItemTags.HOES);
      case "sword_dig", "sword_sweep" -> stack.is(ItemTags.SWORDS);
      case "shears_dig", "shears_harvest", "shears_remove_armor", "shears_carve", "shears_disarm", "shears_trim" -> stack.getItem() instanceof ShearsItem;
      case "shield_block" -> stack.has(DataComponents.BLOCKS_ATTACKS);
      case "fishing_rod_cast" -> stack.getItem() instanceof FishingRodItem;
      case "trident_throw" -> stack.getItem() instanceof TridentItem;
      case "brush_brush" -> stack.getItem() instanceof BrushItem;
      case "firestarter_light" -> stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
      case "spyglass_scope" -> stack.is(Items.SPYGLASS);
      default -> false;
    };
  }
}
