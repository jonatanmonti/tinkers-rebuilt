package slimeknights.tconstruct.tools.modifiers.loot;

import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import net.minecraft.resources.Identifier;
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
/** Boosts drop rates based on modifier level */
public class ModifierBonusLootFunction extends LootItemConditionalFunction.ContextUser {
  public static final MapCodec<ModifierBonusLootFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).and(instance.group(
    Identifier.CODEC.fieldOf("modifier").xmap(ModifierId::new, id -> (Identifier) id).forGetter(f -> f.modifier),
    ApplyBonusCount.FORMULA_CODEC.forGetter(f -> f.formula),
    Codec.BOOL.optionalFieldOf("include_base", true).forGetter(f -> f.includeBase)
  )).apply(instance, ModifierBonusLootFunction::new));

  /** Modifier ID to use for multiplier bonus */
  private final ModifierId modifier;
  /** Formula to apply */
  private final Formula formula;
  /** If true, considers level 1 as bonus, if false considers level 1 as no bonus */
  private final boolean includeBase;
  protected ModifierBonusLootFunction(Optional<Holder<LootItemCondition>> condition, ModifierId modifier, Formula formula, boolean includeBase) {
    super(condition);
    this.modifier = modifier;
    this.formula = formula;
    this.includeBase = includeBase;
  }

  @Override
  public MapCodec<ModifierBonusLootFunction> codec() {
    return CODEC;
  }

  @Override
  public Set<ContextKey<?>> getRequiredParams() {
    return Set.of(LootContextParams.TOOL);
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    int level = context.getOptional(LootContextParams.TOOL) instanceof ItemStack tool ? ModifierUtil.getModifierLevel(tool, modifier) : 0;
    if (!includeBase) {
      level--;
    }
    if (level > 0) {
      stack.setCount(formula.calculateNewCount(context.getRandom(), stack.getCount(), level));
    }
    return stack;
  }
}
