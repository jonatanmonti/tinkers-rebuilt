package slimeknights.tconstruct.tools.modifiers.loot;

import slimeknights.tconstruct.shared.TinkerAttributes;
import net.minecraft.world.entity.LivingEntity;
import java.util.Set;
import java.util.Optional;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount.Formula;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.context.ContextKey;
import net.minecraft.core.Holder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
/** Loot modifier to boost drops based on teh chrysophilite amount */
public class ChrysophiliteBonusFunction extends LootItemConditionalFunction.ContextUser {
  public static final MapCodec<ChrysophiliteBonusFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).and(instance.group(
    ApplyBonusCount.FORMULA_CODEC.forGetter(f -> f.formula),
    Codec.BOOL.optionalFieldOf("include_base", true).forGetter(f -> f.includeBase)
  )).apply(instance, ChrysophiliteBonusFunction::new));

  /** Formula to apply */
  private final Formula formula;
  /** If true, includes the helmet in the level, if false level is just gold pieces */
  private final boolean includeBase;
  protected ChrysophiliteBonusFunction(Optional<Holder<LootItemCondition>> condition, Formula formula, boolean includeBase) {
    super(condition);
    this.formula = formula;
    this.includeBase = includeBase;
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity entity) {
      int level = (int) entity.getAttributeValue(TinkerAttributes.CHRYSOPHILITE.holder());
      if (!includeBase) {
        level--;
      }
      if (level > 0) {
        stack.setCount(formula.calculateNewCount(context.getRandom(), stack.getCount(), level));
      }
    }
    return stack;
  }

  @Override
  public Set<ContextKey<?>> getRequiredParams() {
    return Set.of(LootContextParams.THIS_ENTITY);
  }

  @Override
  public MapCodec<ChrysophiliteBonusFunction> codec() {
    return CODEC;
  }
}
