package slimeknights.mantle.item;

import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.component.Consumable;
import slimeknights.mantle.platform.common.TooltipList;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import slimeknights.mantle.util.TranslationHelper;

import java.util.List;

/** Food item that includes food effects in the tooltip and easily overriding the food animation. */
@SuppressWarnings("unused")  // API
public class EdibleItem extends Item {
  private final ItemUseAnimation useAnim;
  public EdibleItem(ItemUseAnimation useAnim, Item.Properties properties) {
    super(properties);
    this.useAnim = useAnim;
  }

  public EdibleItem(Item.Properties properties) {
    this(ItemUseAnimation.EAT, properties);
  }

  @Override
  public ItemUseAnimation getUseAnimation(ItemStack stack) {
    return useAnim;
  }

  /** Adds effects to the tooltip */
  public static void addEffectTooltip(ItemStack stack, TooltipContext context, List<Component> tooltip) {
    Consumable food = stack.get(DataComponents.CONSUMABLE);
    if (food != null) {
      addEffectTooltip(food, context, tooltip);
    }
  }

  /** Adds effects to the tooltip */
  public static void addEffectTooltip(Consumable food, TooltipContext context, List<Component> tooltip) {
    float ticksPerSecond = context.tickRate();

    // add effects to the tooltip, code based on potion items
    for (ConsumeEffect consumeEffect : food.onConsumeEffects()) {
      if (!(consumeEffect instanceof ApplyStatusEffectsConsumeEffect status)) {
        continue;
      }
      for (MobEffectInstance effect : status.effects()) {
      MutableComponent mutable = Component.translatable(effect.getDescriptionId());
      if (effect.getAmplifier() > 0) {
        mutable = Component.translatable("potion.withAmplifier", mutable, Component.translatable("potion.potency." + effect.getAmplifier()));
      }
      if (effect.getDuration() > ticksPerSecond) {
        mutable = Component.translatable("potion.withDuration", mutable, MobEffectUtil.formatDuration(effect, 1, ticksPerSecond));
      }
      tooltip.add(mutable.withStyle(effect.getEffect().value().getCategory().getTooltipFormatting()));
      }
    }
  }

  @Override
  public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
    try (TooltipList tooltip = new TooltipList(builder)) {
      TranslationHelper.addOptionalTooltip(stack, tooltip);
      addEffectTooltip(stack, context, tooltip);
    }
  }
}
