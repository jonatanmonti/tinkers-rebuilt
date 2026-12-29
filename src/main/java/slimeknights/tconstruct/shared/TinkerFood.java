package slimeknights.tconstruct.shared;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.world.block.FoliageType;

@SuppressWarnings("WeakerAccess")
public final class TinkerFood {
  private TinkerFood() {}
  /** Bacon. What more is there to say? */
  public static final Food BACON = (new Food.Builder()).nutrition(4).saturationModifier(0.6F).build();

  /** Cheese is used for both the block and the ingot, eating the block returns 3 ingots */
  public static final Food CHEESE = (new Food.Builder()).nutrition(3).saturationModifier(0.4F).build();

  /** For the modifier */
  public static final Food JEWELED_APPLE = (new Food.Builder()).nutrition(4).saturationModifier(1.2F).effect(() -> new MobEffectInstance(MobEffects.HASTE, 1200, 0), 1.0F).effect(() -> new MobEffectInstance(MobEffects.RESISTANCE, 2400, 0), 1.0F).alwaysEdible().build();

  /* Cake block is set up to take food as a parameter */
  public static final Food EARTH_CAKE = new Food.Builder().nutrition(1).saturationModifier(0.3f).alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.bouncy.holder(),      30 * 20, 0), 1.0f).build();
  public static final Food SKY_CAKE   = new Food.Builder().nutrition(1).saturationModifier(0.2f).alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.doubleJump.holder(),  30 * 20, 0), 1.0f).build();
  public static final Food ICHOR_CAKE = new Food.Builder().nutrition(1).saturationModifier(0.3f).alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.antigravity.holder(), 30 * 20, 0), 1.0f).build();
  public static final Food ENDER_CAKE = new Food.Builder().nutrition(1).saturationModifier(0.4f).alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.returning.holder(),   30 * 20, 0), 1.0f).fast().build();
  public static final Food MAGMA_CAKE = new Food.Builder().nutrition(2).saturationModifier(0.2f).alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE,      30 * 20, 0), 1.0f).build();
  // regen is 50 ticks per half heart, so this heals 3 per slice
  public static final Food BLOOD_CAKE = new Food.Builder().nutrition(2).saturationModifier(0.2f).alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 3 * 50, 0), 1.0f).build();

  public static final Food EARTH_BOTTLE = new Food.Builder().alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.experienced.holder(),  120 * 20), 1.0f).effect(() -> new MobEffectInstance(MobEffects.SLOWNESS, 120 * 20, 1), 1.0f).build();
  public static final Food SKY_BOTTLE   = new Food.Builder().alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.ricochet.holder(),     120 * 20), 1.0f).effect(() -> new MobEffectInstance(MobEffects.SLOWNESS, 120 * 20, 1), 1.0f).build();
  public static final Food ICHOR_BOTTLE = new Food.Builder().alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.LEVITATION,             10 * 20), 1.0f).effect(() -> new MobEffectInstance(MobEffects.SLOWNESS,  10 * 20, 1), 1.0f).build();
  public static final Food ENDER_BOTTLE = new Food.Builder().alwaysEdible().effect(() -> new MobEffectInstance(TinkerEffects.enderference.holder(),  60 * 20), 1.0f).effect(() -> new MobEffectInstance(MobEffects.SLOWNESS,  60 * 20, 1), 1.0f).build();
  // 250 is 10 poison damage
  public static final Food VENOM_BOTTLE = new Food.Builder().alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.STRENGTH, 30 * 20), 1.0f).effect(() -> new MobEffectInstance(MobEffects.POISON, 250), 1.0f).build();
  /** @deprecated no longer used */
  @Deprecated(forRemoval = true)
  public static final Food MAGMA_BOTTLE = new Food.Builder().alwaysEdible().build();

  public static final Food MEAT_SOUP = new Food.Builder().nutrition(8).saturationModifier(0.6f).build();

  /**
   * Gets the cake for the given slime type
   * @param slime  Slime type
   * @return  Cake food
   */
  public static Food getCake(FoliageType slime) {
    return switch (slime) {
      default -> EARTH_CAKE;
      case SKY -> SKY_CAKE;
      case ICHOR -> ICHOR_CAKE;
      case BLOOD -> BLOOD_CAKE;
      case ENDER -> ENDER_CAKE;
    };
  }

  /**
   * Gets the cake for the given slime type
   * @param slime  Slime type
   * @return  Cake food
   */
  public static Food getBottle(SlimeType slime) {
    return switch (slime) {
      default -> EARTH_BOTTLE;
      case SKY -> SKY_BOTTLE;
      case ICHOR -> ICHOR_BOTTLE;
      case ENDER -> ENDER_BOTTLE;
    };
  }
}
