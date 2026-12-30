package slimeknights.tconstruct.library.json.loot;

import net.minecraft.world.level.storage.loot.ValidationContext;
import javax.annotation.Nullable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.util.context.ContextKey;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.LootContext;
/**
 * Loot condition that only runs if all required values in the given loot context set are present. Good heuristic for using that set.
 * TODO: migrate to Mantle
 */
public record HasLootContextSetCondition(ContextKeySet set) implements LootItemCondition {
  public static final MapCodec<HasLootContextSetCondition> CODEC = LootContextParamSets.CODEC.fieldOf("set").xmap(HasLootContextSetCondition::new, HasLootContextSetCondition::set);

  /** Creates a builder instance for the given set */
  public static LootItemCondition.Builder builder(ContextKeySet set) {
    return () -> new HasLootContextSetCondition(set);
  }

  @Override
  public MapCodec<HasLootContextSetCondition> codec() {
    return CODEC;
  }

  @Override
  public boolean test(LootContext context) {
    for (ContextKey<?> param : set.required()) {
      if (!context.hasParameter(param)) {
        return false;
      }
    }
    return true;
  }

  @Nullable
  @Override
  public Boolean constantValue(ConstantConditionEvaluationContext context) {
    return null;
  }

  @Override
  public void validate(ValidationContext context) {}
}
