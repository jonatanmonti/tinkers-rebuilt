package slimeknights.tconstruct.library.utils;

import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import java.util.function.Predicate;
import java.util.Optional;
import java.util.Objects;
import java.util.List;
import java.util.ArrayList;
import javax.annotation.Nullable;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
/** Helper class for more control over explosions */
public class CustomExplosion extends ServerExplosion {
  private static final Predicate<Entity> DEFAULT_ENTITY_PREDICATE = EntitySelector.NO_SPECTATORS.and(entity -> !entity.isRemoved());

  /** Checks if the explosion can hit the entity */
  protected final Predicate<Entity> entityPredicate;
  /** Max damage to deal, 0 to deal no damage */
  protected final float damage;
  /** Knockback multiplier, can be negative to pull */
  protected final float knockback;
  /** If true, damages entities even if they were recently hurt */
  protected final boolean bypassInvulnerableTime;

  public CustomExplosion(ServerLevel level, Vec3 location, float radius, @Nullable Entity sourceEntity, @Nullable Predicate<Entity> entityPredicate, float damage, @Nullable DamageSource damageSource, float knockback, @Nullable ExplosionDamageCalculator damageCalculator, boolean placeFire, BlockInteraction blockInteraction, boolean bypassInvulnerableTime) {
    super(level, sourceEntity, damageSource, damageCalculator, location, radius, placeFire, blockInteraction);
    this.entityPredicate = Objects.requireNonNullElse(entityPredicate, DEFAULT_ENTITY_PREDICATE);
    this.damage = damage;
    this.knockback = knockback;
    this.bypassInvulnerableTime = bypassInvulnerableTime;
  }

  public CustomExplosion(ServerLevel level, Vec3 location, float radius, @Nullable Entity sourceEntity, @Nullable Predicate<Entity> entityPredicate, float damage, @Nullable DamageSource damageSource, float knockback, @Nullable ExplosionDamageCalculator damageCalculator, boolean placeFire, BlockInteraction blockInteraction) {
    this(level, location, radius, sourceEntity, entityPredicate, damage, damageSource, knockback, damageCalculator, placeFire, blockInteraction, false);
  }

  /** Checks if this explosion changes any block */
  protected boolean affectsBlocks() {
    return getBlockInteraction() != BlockInteraction.KEEP;
  }

  @Override
  protected List<BlockPos> calculateExplodedPositions() {
    // optimization: if we are not interacting with blocks, no need to calculate blocks
    return affectsBlocks() || fire ? super.calculateExplodedPositions() : new ArrayList<>();
  }

  /** Called to run the logic for damaging and blasting back entities in range */
  @Override
  protected void hurtEntities() {
    // skip running if we disabled both damage and knockback as there is nothing left to do
    if (damage <= 0 && knockback == 0) {
      return;
    }
    float diameter = radius() * 2;
    Vec3 center = center();
    AABB bounds = new AABB(Math.floor(center.x - diameter - 1), Math.floor(center.y - diameter - 1), Math.floor(center.z - diameter - 1),
                           Math.floor(center.x + diameter + 1), Math.floor(center.y + diameter + 1), Math.floor(center.z + diameter + 1));
    // this logic is for the most part identical to vanilla, except the damage is a parameter
    for (Entity entity : level().getEntities(getDirectSourceEntity(), bounds, entityPredicate)) {
      Vec3 dir = entity.position().subtract(center);
      double distance = dir.length() / diameter;
      if (distance > 1) {
        continue;
      }
      // non-TNT uses eye height for explosion direction
      if (!(entity instanceof PrimedTnt)) {
        dir = dir.add(0, entity.getEyeY() - entity.getY(), 0);
      }
      double length = dir.length();
      if (length <= 1.0E-4D) {
        continue;
      }
      double strength = (1 - distance) * getSeenPercent(center, entity);
      if (damage > 0) {
        int toDeal = (int) ((strength * strength + strength) / 2 * damage + 1);
        if (bypassInvulnerableTime) {
          ToolAttackUtil.hurtNoInvulnerableTime(entity, getDamageSource(), toDeal);
        } else {
          entity.hurtServer(level(), getDamageSource(), toDeal);
        }
      }
      if (knockback != 0) {
        double push = strength * knockback;
        if (entity instanceof LivingEntity living) {
          push *= 1 - living.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE);
        }
        Vec3 velocity = dir.scale(push / length);
        entity.pushFromExplosion(velocity);
        // the client moves the player, so it has to know
        if (entity instanceof ServerPlayer player && (!player.isCreative() || !player.getAbilities().flying)) {
          player.connection.send(new ClientboundAddEntityMotionPacket(player.getId(), velocity));
        }
      }
    }
  }

  /** Runs the logic on the server, syncing to the client. Based on {@link ServerLevel#explode} */
  public void handleServer() {
    int blocks = explode();
    Vec3 center = center();
    for (ServerPlayer player : level().players()) {
      if (player.distanceToSqr(center) < 4096) {
        player.connection.send(createPacket(player, blocks));
      }
    }
  }

  /** Creates the packet showing the explosion */
  protected ClientboundExplodePacket createPacket(ServerPlayer player, int blocks) {
    return new ClientboundExplodePacket(center(), radius(), blocks, Optional.of(isSmall() ? ParticleTypes.EXPLOSION : ParticleTypes.EXPLOSION_EMITTER), Optional.of(SoundEvents.GENERIC_EXPLODE), Level.DEFAULT_EXPLOSION_BLOCK_PARTICLES);
  }
}
