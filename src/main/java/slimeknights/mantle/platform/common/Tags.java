package slimeknights.mantle.platform.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/** Common tags shared between mods */
public class Tags {
  private Tags() {}

  public static class Blocks {
    public static final TagKey<Block> ORES = create("ores");
    public static final TagKey<Block> ORES_GOLD = create("ores/gold");
    public static final TagKey<Block> ORES_IN_GROUND_NETHERRACK = create("ores_in_ground/netherrack");
    public static final TagKey<Block> ORE_RATES_SINGULAR = create("ore_rates/singular");
    public static final TagKey<Block> GLASS = create("glass_blocks");
    public static final TagKey<Block> GLASS_COLORLESS = create("glass_blocks/colorless");
    public static final TagKey<Block> GLASS_SILICA = create("glass_blocks/cheap");
    public static final TagKey<Block> GLASS_TINTED = create("glass_blocks/tinted");
    public static final TagKey<Block> GLASS_PANES = create("glass_panes");
    public static final TagKey<Block> GLASS_PANES_COLORLESS = create("glass_panes/colorless");
    public static final TagKey<Block> STAINED_GLASS = create("dyed_glass_blocks");
    public static final TagKey<Block> STAINED_GLASS_PANES = create("dyed_glass_panes");
    public static final TagKey<Block> STORAGE_BLOCKS = create("storage_blocks");
    public static final TagKey<Block> STORAGE_BLOCKS_NETHERITE = create("storage_blocks/netherite");
    public static final TagKey<Block> FENCES = create("fences");
    public static final TagKey<Block> FENCES_WOODEN = create("fences/wooden");
    public static final TagKey<Block> FENCE_GATES_WOODEN = create("fence_gates/wooden");
    public static final TagKey<Block> NEEDS_NETHERITE_TOOL = create("needs_netherite_tool");
    public static final TagKey<Block> NEEDS_GOLD_TOOL = create("needs_gold_tool");

    private static TagKey<Block> create(String name) {
      return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", name));
    }
  }
  public static class Items {
    public static final TagKey<Item> INGOTS = create("ingots");
    public static final TagKey<Item> INGOTS_COPPER = create("ingots/copper");
    public static final TagKey<Item> INGOTS_GOLD = create("ingots/gold");
    public static final TagKey<Item> INGOTS_IRON = create("ingots/iron");
    public static final TagKey<Item> INGOTS_NETHERITE = create("ingots/netherite");
    public static final TagKey<Item> GLASS = create("glass_blocks");
    public static final TagKey<Item> GLASS_COLORLESS = create("glass_blocks/colorless");
    public static final TagKey<Item> GLASS_SILICA = create("glass_blocks/cheap");
    public static final TagKey<Item> GLASS_TINTED = create("glass_blocks/tinted");
    public static final TagKey<Item> GLASS_PANES = create("glass_panes");
    public static final TagKey<Item> GLASS_PANES_COLORLESS = create("glass_panes/colorless");
    public static final TagKey<Item> STAINED_GLASS = create("dyed_glass_blocks");
    public static final TagKey<Item> STAINED_GLASS_PANES = create("dyed_glass_panes");
    public static final TagKey<Item> STRING = create("strings");
    public static final TagKey<Item> SLIMEBALLS = create("slime_balls");
    public static final TagKey<Item> RODS = create("rods");
    public static final TagKey<Item> RODS_WOODEN = create("rods/wooden");
    public static final TagKey<Item> RODS_BLAZE = create("rods/blaze");
    public static final TagKey<Item> GEMS = create("gems");
    public static final TagKey<Item> GEMS_QUARTZ = create("gems/quartz");
    public static final TagKey<Item> GEMS_DIAMOND = create("gems/diamond");
    public static final TagKey<Item> GEMS_LAPIS = create("gems/lapis");
    public static final TagKey<Item> GEMS_EMERALD = create("gems/emerald");
    public static final TagKey<Item> GEMS_AMETHYST = create("gems/amethyst");
    public static final TagKey<Item> DUSTS_REDSTONE = create("dusts/redstone");
    public static final TagKey<Item> DUSTS_GLOWSTONE = create("dusts/glowstone");
    public static final TagKey<Item> DUSTS_PRISMARINE = create("dusts/prismarine");
    public static final TagKey<Item> ENDER_PEARLS = create("ender_pearls");
    public static final TagKey<Item> TOOLS_SHIELDS = create("tools/shield");
    public static final TagKey<Item> TOOLS_CROSSBOWS = create("tools/crossbow");
    public static final TagKey<Item> TOOLS_BOWS = create("tools/bow");
    public static final TagKey<Item> TOOLS_FISHING_RODS = create("tools/fishing_rod");
    public static final TagKey<Item> TOOLS_TRIDENTS = create("tools/spear");
    public static final TagKey<Item> SHEARS = create("tools/shear");
    public static final TagKey<Item> NUGGETS = create("nuggets");
    public static final TagKey<Item> NUGGETS_GOLD = create("nuggets/gold");
    public static final TagKey<Item> NUGGETS_IRON = create("nuggets/iron");
    public static final TagKey<Item> STORAGE_BLOCKS = create("storage_blocks");
    public static final TagKey<Item> STORAGE_BLOCKS_LAPIS = create("storage_blocks/lapis");
    public static final TagKey<Item> STORAGE_BLOCKS_REDSTONE = create("storage_blocks/redstone");
    public static final TagKey<Item> STORAGE_BLOCKS_QUARTZ = create("storage_blocks/quartz");
    public static final TagKey<Item> STORAGE_BLOCKS_COAL = create("storage_blocks/coal");
    public static final TagKey<Item> STORAGE_BLOCKS_IRON = create("storage_blocks/iron");
    public static final TagKey<Item> STORAGE_BLOCKS_COPPER = create("storage_blocks/copper");
    public static final TagKey<Item> ORE_RATES_SINGULAR = create("ore_rates/singular");
    public static final TagKey<Item> ORE_RATES_SPARSE = create("ore_rates/sparse");
    public static final TagKey<Item> ORE_RATES_DENSE = create("ore_rates/dense");
    public static final TagKey<Item> ORES = create("ores");
    public static final TagKey<Item> ORES_NETHERITE_SCRAP = create("ores/netherite_scrap");
    public static final TagKey<Item> ORES_IN_GROUND_NETHERRACK = create("ores_in_ground/netherrack");
    public static final TagKey<Item> ORES_EMERALD = create("ores/emerald");
    public static final TagKey<Item> ORES_DIAMOND = create("ores/diamond");
    public static final TagKey<Item> RAW_MATERIALS = create("raw_materials");
    public static final TagKey<Item> HEADS = create("heads");
    public static final TagKey<Item> COBBLESTONE = create("cobblestones");
    public static final TagKey<Item> CHESTS_WOODEN = create("chests/wooden");
    public static final TagKey<Item> STONE = create("stones");
    public static final TagKey<Item> SAND_RED = create("sands/red");
    public static final TagKey<Item> SAND_COLORLESS = create("sands/colorless");
    public static final TagKey<Item> SANDSTONE = create("sandstone/blocks");
    public static final TagKey<Item> LEATHER = create("leathers");
    public static final TagKey<Item> GUNPOWDER = create("gunpowders");
    public static final TagKey<Item> END_STONES = create("end_stones");
    public static final TagKey<Item> ARMORS = create("armors");
    public static final TagKey<Item> ARMORS_HELMETS = create("armors/helmets");
    public static final TagKey<Item> ARMORS_CHESTPLATES = create("armors/chestplates");
    public static final TagKey<Item> ARMORS_LEGGINGS = create("armors/leggings");
    public static final TagKey<Item> ARMORS_BOOTS = create("armors/boots");
    public static final TagKey<Item> SEEDS = create("seeds");
    public static final TagKey<Item> POTIONS = create("potions");
    public static final TagKey<Item> OBSIDIAN = create("obsidians");
    public static final TagKey<Item> MUSHROOMS = create("mushrooms");
    public static final TagKey<Item> GRAVEL = create("gravels");
    public static final TagKey<Item> FENCES_WOODEN = create("fences/wooden");
    public static final TagKey<Item> FENCE_GATES_WOODEN = create("fence_gates/wooden");
    public static final TagKey<Item> FEATHERS = create("feathers");
    public static final TagKey<Item> DYES = create("dyes");
    public static final TagKey<Item> CROPS_CARROT = create("crops/carrot");
    public static final TagKey<Item> BONES = create("bones");

    private static TagKey<Item> create(String name) {
      return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", name));
    }
  }
  public static class Fluids {
    public static final TagKey<Fluid> POTION = create("potion");
    public static final TagKey<Fluid> MILK = create("milk");
    public static final TagKey<Fluid> WATER = create("water");
    public static final TagKey<Fluid> LAVA = create("lava");
    public static final TagKey<Fluid> HONEY = create("honey");
    public static final TagKey<Fluid> RABBIT_STEW = create("rabbit_stew");
    public static final TagKey<Fluid> MUSHROOM_STEW = create("mushroom_stew");
    public static final TagKey<Fluid> BEETROOT_SOUP = create("beetroot_soup");
    public static final TagKey<Fluid> HIDDEN_FROM_RECIPE_VIEWERS = create("hidden_from_recipe_viewers");

    private static TagKey<Fluid> create(String name) {
      return TagKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath("c", name));
    }
  }
}
