package slimeknights.tconstruct.tools.modifiers.loot;

import net.minecraft.world.level.storage.loot.ValidationContext;
import java.util.Set;
import slimeknights.tconstruct.shared.TinkerAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.util.context.ContextKey;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.LootContext;
/** Condition to check if the enemy has the chrysophilite modifier */
public enum ChrysophiliteLootCondition implements LootItemCondition.ContextUser {
  INSTANCE;

  public static final MapCodec<ChrysophiliteLootCondition> CODEC = MapCodec.unit(INSTANCE);

  @Override
  public boolean test(LootContext context) {
    return context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity living && living.getAttributeValue(TinkerAttributes.CHRYSOPHILITE.holder()) >= 1;
  }

  @Override
  public Set<ContextKey<?>> requiredContextParams() {
    return Set.of(LootContextParams.THIS_ENTITY);
  }

  @Override
  public MapCodec<ChrysophiliteLootCondition> codec() {
    return CODEC;
  }

  @Override
  public void validate(ValidationContext context) {}
}
