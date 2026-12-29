package slimeknights.tconstruct.shared;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Food along with its effects, which the game keeps in separate components */
public record Food(FoodProperties properties, List<Effect> effects, boolean fast) {
  public record Effect(Supplier<MobEffectInstance> effect, float probability) {}

  /** Creates the consumable for this food. Requires effects to be registered */
  public Consumable consumable() {
    Consumable.Builder builder = Consumables.defaultFood();
    if (fast) {
      builder.consumeSeconds(0.8f);
    }
    for (Effect effect : effects) {
      builder.onConsume(new ApplyStatusEffectsConsumeEffect(effect.effect.get(), effect.probability));
    }
    return builder.build();
  }

  /** Adds this food to the item properties */
  public Item.Properties apply(Item.Properties item) {
    return item.food(properties, consumable());
  }

  public static class Builder {
    private final FoodProperties.Builder properties = new FoodProperties.Builder();
    private final List<Effect> effects = new ArrayList<>();
    private boolean fast = false;

    public Builder nutrition(int nutrition) {
      properties.nutrition(nutrition);
      return this;
    }

    public Builder saturationModifier(float modifier) {
      properties.saturationModifier(modifier);
      return this;
    }

    public Builder alwaysEdible() {
      properties.alwaysEdible();
      return this;
    }

    public Builder fast() {
      this.fast = true;
      return this;
    }

    public Builder effect(Supplier<MobEffectInstance> effect, float probability) {
      effects.add(new Effect(effect, probability));
      return this;
    }

    public Food build() {
      return new Food(properties.build(), List.copyOf(effects), fast);
    }
  }
}
