package slimeknights.tconstruct.shared;

import slimeknights.mantle.platform.Platform;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import slimeknights.mantle.platform.event.lifecycle.EntityAttributeModificationEvent;
import slimeknights.mantle.platform.event.SubscribeEvent;
import slimeknights.mantle.platform.event.lifecycle.FMLCommonSetupEvent;
import slimeknights.mantle.platform.registries.DeferredHolder;
import slimeknights.mantle.registration.deferred.AttributeDeferredRegister;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.config.Config;

public class TinkerAttributes {
  private static final AttributeDeferredRegister ATTRIBUTES = new AttributeDeferredRegister(TConstruct.MOD_ID);

  public TinkerAttributes() {
    ATTRIBUTES.register(Platform.MOD_BUS);
  }

  // booleans
  /** If true, the entity will bounce. Used to implement slime boots */
  public static final DeferredHolder<Attribute,? extends Attribute> BOUNCY = ATTRIBUTES.registerPercent("generic.bouncy", 0f, true);

  // stats
  /** Changes the speed debuff percentage when the player moves while using an item */
  public static final DeferredHolder<Attribute,? extends Attribute> USE_ITEM_SPEED = ATTRIBUTES.registerPercent("player.use_item_speed", 0.2f, true);
  /** Changes the speed debuff when the player moves while using an item */
  public static final DeferredHolder<Attribute,? extends Attribute> PROTECTION_CAP = ATTRIBUTES.register("generic.protection_cap", 0.8, 0, 0.95f, true);
  /** Percentage boost to critical hits for any airborne attacker, used for {@link slimeknights.tconstruct.tools.data.ModifierIds#dragonborn} */
  public static final DeferredHolder<Attribute,? extends Attribute> CRITICAL_DAMAGE = ATTRIBUTES.register("player.critical_damage", 1.5f, 0, 100, false);
  /** Loot bonus for {@link slimeknights.tconstruct.tools.data.ModifierIds#chrysophilite} */
  public static final DeferredHolder<Attribute,? extends Attribute> CHRYSOPHILITE = ATTRIBUTES.register("generic.chrysophilite", 0, 0, 100, false);

  // stat bonuses
  /** Bonus jump height in blocks */
  public static final DeferredHolder<Attribute,? extends Attribute> JUMP_BOOST = ATTRIBUTES.register("generic.jump_boost", 0, 0, 100, true);
  /** Distance you can safely fall without damage */
  public static final DeferredHolder<Attribute,? extends Attribute> SAFE_FALL_DISTANCE = ATTRIBUTES.register("generic.safe_fall_distance", 0, -10, 100, true);
  /** Number of jumps the player may perform, used by the double jump modifier. */
  public static final DeferredHolder<Attribute,? extends Attribute> JUMP_COUNT = ATTRIBUTES.register("player.jump_count", 1, 1, 100, true);

  // stat multipliers
  /** Multiplier for knockback this entity takes. Similar to {@link net.minecraft.world.entity.ai.attributes.Attributes#KNOCKBACK_RESISTANCE} but can be used to increase knockback */
  public static final DeferredHolder<Attribute,? extends Attribute> KNOCKBACK_MULTIPLIER = ATTRIBUTES.registerMultiplier("generic.knockback_multiplier", true);
  /** Player modifier data key for mining speed multiplier as an additive percentage boost on mining speed. Used for armor haste. */
  public static final DeferredHolder<Attribute,? extends Attribute> MINING_SPEED_MULTIPLIER = ATTRIBUTES.registerMultiplier("player.mining_speed_multiplier", true);
  /** Attribute for experience from all sources */
  public static final DeferredHolder<Attribute,? extends Attribute> EXPERIENCE_MULTIPLIER = ATTRIBUTES.registerMultiplier("player.experience_multiplier", false);
  /** Percentage boost to damage while crouching, used by {@link slimeknights.tconstruct.tools.data.ModifierIds#shulking} */
  public static final DeferredHolder<Attribute,? extends Attribute> CROUCH_DAMAGE_MULTIPLIER = ATTRIBUTES.registerMultiplier("generic.crouch_damage_multiplier", false);
  /** Multiplier for speed while swimming */
  public static final DeferredHolder<Attribute,? extends Attribute> SWIM_SPEED = ATTRIBUTES.registerMultiplier("generic.swim_speed", true);
  // effect durations
  /** Percentage boost to positive potion effects */
  public static final DeferredHolder<Attribute,? extends Attribute> GOOD_EFFECT_DURATION = ATTRIBUTES.registerMultiplier("generic.good_effect_duration_multiplier", false);
  /** Percentage boost to negative potion effects, used for {@link slimeknights.tconstruct.tools.data.ModifierIds#magicProtection} */
  public static final DeferredHolder<Attribute,? extends Attribute> BAD_EFFECT_DURATION = ATTRIBUTES.registerMultiplier("generic.bad_effect_duration_multiplier", false);


  @SubscribeEvent
  void addAttributes(EntityAttributeModificationEvent event) {
    // player attributes
    event.add(EntityTypes.PLAYER, USE_ITEM_SPEED.holder());
    event.add(EntityTypes.PLAYER, CRITICAL_DAMAGE.holder());
    event.add(EntityTypes.PLAYER, MINING_SPEED_MULTIPLIER.holder());
    event.add(EntityTypes.PLAYER, EXPERIENCE_MULTIPLIER.holder());
    event.add(EntityTypes.PLAYER, JUMP_COUNT.holder());
    // general attributes
    addToAll(event, BOUNCY);
    addToAll(event, SWIM_SPEED);
    addToAll(event, PROTECTION_CAP);
    addToAll(event, CHRYSOPHILITE);
    addToAll(event, JUMP_BOOST);
    addToAll(event, SAFE_FALL_DISTANCE);
    addToAll(event, CROUCH_DAMAGE_MULTIPLIER);
    addToAll(event, KNOCKBACK_MULTIPLIER);
    addToAll(event, GOOD_EFFECT_DURATION);
    addToAll(event, BAD_EFFECT_DURATION);
  }

  @SubscribeEvent
  void commonSetup(FMLCommonSetupEvent event) {
    event.enqueueWork(() -> {
      // make knockback resistance syncable, as we need that info clientside
      if (Config.COMMON.syncKnockbackResistance.get()) {
        Attributes.KNOCKBACK_RESISTANCE.value().setSyncable(true);
      }
    });
  }

  /** Adds an attribute to all entities */
  private static void addToAll(EntityAttributeModificationEvent event, DeferredHolder<Attribute,? extends Attribute> attribute) {
    for (EntityType<? extends LivingEntity> entity : event.getTypes()) {
      event.add(entity, attribute.holder());
    }
  }
}
