package slimeknights.tconstruct.shared.effect;

import slimeknights.mantle.platform.event.living.LivingEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import slimeknights.mantle.platform.event.EventPriority;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import lombok.ToString;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.living.LivingEvent.LivingJumpEvent;
import slimeknights.tconstruct.common.TinkerEffect;
import slimeknights.tconstruct.shared.TinkerAttributes;

import java.util.function.IntFunction;

/** Logic for handling the antigravity effect */
public class AntigravityEffect extends TinkerEffect {
  /** Map of previous tick velocities for affected entities. Working under the assumption there are not many anti-gravity entities */
  private final Int2ObjectMap<LastVelocity> LAST_VELOCITY = new Int2ObjectArrayMap<>();
  private final Int2ObjectMap<LastVelocity> clientVelocity = new Int2ObjectArrayMap<>();
  /** Cached constructor as we call this every tick */
  private final IntFunction<LastVelocity> CONSTRUCTOR = i -> new LastVelocity();

  public AntigravityEffect() {
    super(MobEffectCategory.HARMFUL, 0xff970d, true);
    this.addAttributeModifier(Attributes.GRAVITY, "5bd6b8c8-8de9-4357-a74e-afb2a8f00c20", -2, Operation.ADD_MULTIPLIED_TOTAL);
    Platform.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingJumpEvent.class, this::onLivingJump);
    // the game only ticks effects in the server, but players move in their client
    Platform.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingEvent.LivingTickEvent.class, event -> {
      LivingEntity entity = event.getEntity();
      if (entity.level().isClientSide() && entity.hasEffect(holder())) {
        tick(entity.level(), entity, clientVelocity);
      }
    });
  }

  @Override
  public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
    return true;
  }

  /** Tracks the last velocity for the entity */
  @ToString
  private static class LastVelocity {
    private double lastTick = 0;
    private double twoTicks = 0;

    /** Updates the last velocity */
    void update(double current) {
      twoTicks = lastTick;
      lastTick = current;
    }
  }

  /** Handles movement while under anti-gravity */
  @Override
  public boolean applyEffectTick(ServerLevel level, LivingEntity living, int amplifier) {
    tick(level, living, LAST_VELOCITY);
    return true;
  }

  /** Runs the effect on either side */
  private void tick(Level level, LivingEntity living, Int2ObjectMap<LastVelocity> velocities) {
    // ensure we are actually under the effects of antigrav, might have a double negative
    if (living.getAttributeValue(Attributes.GRAVITY) < 0) {
      if (!living.level().isClientSide()) {
        // 6100 meters is when it starts becoming hard to breathe, assuming world height is 320
        // really just need some arbitrarily big number to start damaging entities so you don't get entities falling up forever
        if (living.getY() > level.getMaxBuildHeight() + 5780) {
          living.hurt(level.damageSources().fellOutOfWorld(), 4.0F);
        }
      }

      // entities which lost the effect are not removed, so clear it from time to time
      if (velocities.size() > 256) {
        velocities.clear();
      }
      LastVelocity lastVelocity = velocities.computeIfAbsent(living.getId(), CONSTRUCTOR);
      if (living.verticalCollision && !living.verticalCollisionBelow) {
        if (lastVelocity.twoTicks > 0.1f) {
          Vec3 velocity = living.getDeltaMovement();
          living.setDeltaMovement(velocity.x, lastVelocity.twoTicks, velocity.z);
          BlockPos above = BlockPos.containing(living.getX(), living.getBoundingBox().maxY + 0.1, living.getZ());
          BlockState hit = level.getBlockState(above);
          float height = (float)(lastVelocity.twoTicks * 10 - 3 - living.getAttributeValue(TinkerAttributes.SAFE_FALL_DISTANCE.holder()) - TinkerEffect.getLevel(living, MobEffects.JUMP_BOOST));
          if (height > 0.0F) {
            hit.getBlock().fallOn(level, hit, above, living, height);
          }
          hit.getBlock().updateEntityAfterFallOn(level, living);
        }
        lastVelocity.update(0);
      } else {
        lastVelocity.update(living.getDeltaMovement().y);
      }

      // handle falling up ladders
      Vec3 velocity = living.getDeltaMovement();
      double y = velocity.y;
      if (living.onClimbable()) {
        // moving forwards or jumping means climb
        if (living.horizontalCollision || living.jumping) {
          y = -0.2;
        }
        // shift means stop moving
        else if (y > 0 && living.isSuppressingSlidingDownLadder() && living instanceof Player) {
          y = 0;
          // otherwise slow descent
        } else if (y > 0.15f) {
          y = 0.15f;
        }
      }
      // handle friction
      float friction = 1f;
      if (living.verticalCollision && !living.verticalCollisionBelow && !living.shouldDiscardFriction()) {
        BlockPos above = BlockPos.containing(living.getX(), living.getBoundingBox().maxY + 0.1, living.getZ());
        friction = level.getBlockState(above).getBlock().getFriction();
      }
      // update speed based on ladders and friction
      living.setDeltaMovement(velocity.x * friction, y, velocity.z * friction);
    }
    }

  /** Handles making the player jump down instead of up */
  private void onLivingJump(LivingJumpEvent event) {
    // handles jumping down instead of up
    LivingEntity entity = event.getEntity();
    if (entity.hasEffect(holder()) && entity.getAttributeValue(Attributes.GRAVITY) < 0) {
      Vec3 movement = entity.getDeltaMovement();
      entity.setDeltaMovement(movement.x, -movement.y, movement.z);
    }
  }

  /** Called by controls to jump when the player is affected by negative gravity */
  public boolean antigravityJump(Player player) {
    // must be on the ground, not swimming, not on a ladder, and have antigravity to jump
    // jump reversal is handled in ModifierEvents to ensure ordering between that and the attribute boost
    if (player.verticalCollision && !player.verticalCollisionBelow && !player.isInWater()
      && player.hasEffect(holder()) && player.getAttributeValue(Attributes.GRAVITY) < 0 && !player.onClimbable()) {
      player.jumpFromGround();
      return true;
    }
    return false;
  }
}
