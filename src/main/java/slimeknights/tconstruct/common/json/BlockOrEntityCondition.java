package slimeknights.tconstruct.common.json;

import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.LootContext;
public enum BlockOrEntityCondition implements LootItemCondition {
  INSTANCE;

  public static final MapCodec<BlockOrEntityCondition> CODEC = MapCodec.unit(INSTANCE);

  @Override
  public MapCodec<BlockOrEntityCondition> codec() {
    return CODEC;
  }

  @Override
  public boolean test(LootContext context) {
    return context.hasParameter(LootContextParams.THIS_ENTITY) || context.hasParameter(LootContextParams.BLOCK_STATE);
  }
}
