package slimeknights.mantle.loot;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.loot.condition.BlockTagLootCondition;
import slimeknights.mantle.loot.function.RetexturedLootFunction;
import slimeknights.mantle.loot.function.SetFluidLootFunction;

/** Registers loot table logic */
public class MantleLoot {
  private MantleLoot() {}

  public static void init() {
    LootDataManager.init();
    Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Mantle.getResource("block_tag"), BlockTagLootCondition.CODEC);
    Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Mantle.getResource("fill_retextured_block"), RetexturedLootFunction.CODEC);
    Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, Mantle.getResource("set_fluid"), SetFluidLootFunction.CODEC);
  }
}
