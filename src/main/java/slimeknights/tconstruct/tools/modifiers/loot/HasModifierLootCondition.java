package slimeknights.tconstruct.tools.modifiers.loot;

import net.minecraft.world.level.storage.loot.ValidationContext;
import java.util.Set;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.common.TinkerTags;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.util.context.ContextKey;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.LootContext;
/** Condition to check if a held tool has the given modifier */
public record HasModifierLootCondition(ModifierId modifier) implements LootItemCondition.ContextUser {
  public static final MapCodec<HasModifierLootCondition> CODEC = Identifier.CODEC.fieldOf("modifier").xmap(id -> new HasModifierLootCondition(new ModifierId(id)), condition -> condition.modifier);

  @Override
  public MapCodec<HasModifierLootCondition> codec() {
    return CODEC;
  }

  @Override
  public Set<ContextKey<?>> requiredContextParams() {
    return Set.of(LootContextParams.TOOL);
  }

  @Override
  public boolean test(LootContext context) {
    return context.getOptional(LootContextParams.TOOL) instanceof ItemStack tool && tool.is(TinkerTags.Items.MODIFIABLE) && ModifierUtil.getModifierLevel(tool, modifier) > 0;
  }

  @Override
  public void validate(ValidationContext context) {}
}
