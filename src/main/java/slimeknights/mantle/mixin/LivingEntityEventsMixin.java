package slimeknights.mantle.mixin;

import java.util.Optional;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.common.ItemAbilities;
import slimeknights.mantle.platform.event.DropCapture;
import slimeknights.mantle.platform.event.entity.EntityTeleportEvent;
import slimeknights.mantle.platform.event.living.LivingAttackEvent;
import slimeknights.mantle.platform.event.living.LivingDamageEvent;
import slimeknights.mantle.platform.event.living.LivingDeathEvent;
import slimeknights.mantle.platform.event.living.LivingDropsEvent;
import slimeknights.mantle.platform.event.living.LivingEntityUseItemEvent;
import slimeknights.mantle.platform.event.living.LivingEvent;
import slimeknights.mantle.platform.event.living.LivingExperienceDropEvent;
import slimeknights.mantle.platform.event.living.LivingFallEvent;
import slimeknights.mantle.platform.event.living.LivingHurtEvent;
import slimeknights.mantle.platform.event.living.LivingKnockBackEvent;
import slimeknights.mantle.platform.event.living.MobEffectEvent;
import slimeknights.mantle.platform.event.living.ShieldBlockEvent;
import slimeknights.mantle.platform.legacy.LootHelper;

/** Fires our events about living entities */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEventsMixin {
  @Shadow
  protected int lastHurtByPlayerMemoryTime;
  @Shadow
  protected ItemStack useItem;

  @Shadow
  public abstract @Nullable Player getLastHurtByPlayer();

  private LivingEntity mantle$self() {
    return (LivingEntity)(Object)this;
  }

  @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
  private void mantle$tick(CallbackInfo ci) {
    if (Platform.EVENT_BUS.post(new LivingEvent.LivingTickEvent(mantle$self())).isCanceled()) {
      ci.cancel();
    }
  }

  @Inject(method = "jumpFromGround", at = @At("TAIL"))
  private void mantle$jump(CallbackInfo ci) {
    Platform.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(mantle$self()));
  }

  @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
  private void mantle$attack(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
    if (Platform.EVENT_BUS.post(new LivingAttackEvent(mantle$self(), source, damage)).isCanceled()) {
      cir.setReturnValue(false);
    }
  }

  @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
  private float mantle$hurt(LivingEntity self, DamageSource source, float damage, Operation<Float> original) {
    LivingHurtEvent event = Platform.EVENT_BUS.post(new LivingHurtEvent(self, source, damage));
    return event.isCanceled() || event.getAmount() <= 0 ? 0 : original.call(self, source, event.getAmount());
  }

  @ModifyVariable(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setAbsorptionAmount(F)V", ordinal = 0, shift = At.Shift.AFTER), argsOnly = true)
  private float mantle$damage(float damage, ServerLevel level, DamageSource source) {
    LivingDamageEvent event = Platform.EVENT_BUS.post(new LivingDamageEvent(mantle$self(), source, damage));
    return event.isCanceled() ? 0 : Math.max(0, event.getAmount());
  }

  @Inject(method = "die", at = @At("HEAD"), cancellable = true)
  private void mantle$die(DamageSource source, CallbackInfo ci) {
    if (Platform.EVENT_BUS.post(new LivingDeathEvent(mantle$self(), source)).isCanceled()) {
      ci.cancel();
    }
  }

  @WrapMethod(method = "dropAllDeathLoot")
  private void mantle$drops(ServerLevel level, DamageSource source, Operation<Void> original) {
    boolean recentlyHit = lastHurtByPlayerMemoryTime > 0;
    List<ItemEntity> drops;
    DropCapture.start();
    try {
      original.call(level, source);
    } finally {
      drops = DropCapture.finish();
    }
    int looting = source.getEntity() instanceof LivingEntity attacker ? LootHelper.getLooting(mantle$self(), attacker, source) : 0;
    if (!Platform.EVENT_BUS.post(new LivingDropsEvent(mantle$self(), source, drops, looting, recentlyHit)).isCanceled()) {
      drops.forEach(level::addFreshEntity);
    }
  }

  @ModifyArg(method = "dropExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"), index = 2)
  private int mantle$experience(int amount) {
    LivingExperienceDropEvent event = Platform.EVENT_BUS.post(new LivingExperienceDropEvent(mantle$self(), getLastHurtByPlayer(), amount));
    return event.isCanceled() ? 0 : event.getDroppedExperience();
  }

  @WrapMethod(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V")
  private void mantle$knockback(double power, double x, double z, DamageSource source, float damage, boolean fromEffect, Operation<Void> original) {
    LivingKnockBackEvent event = Platform.EVENT_BUS.post(new LivingKnockBackEvent(mantle$self(), power, x, z));
    if (!event.isCanceled()) {
      original.call(event.getStrength(), event.getRatioX(), event.getRatioZ(), source, damage, fromEffect);
    }
  }

  @WrapMethod(method = "causeFallDamage")
  private boolean mantle$fall(double distance, float multiplier, DamageSource source, Operation<Boolean> original) {
    LivingFallEvent event = Platform.EVENT_BUS.post(new LivingFallEvent(mantle$self(), distance, multiplier));
    return !event.isCanceled() && original.call(event.getDistance(), event.getDamageMultiplier(), source);
  }

  @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
  private double mantle$visibility(double visibility, ServerLevel level, @Nullable Entity looking) {
    return Platform.EVENT_BUS.post(new LivingEvent.LivingVisibilityEvent(mantle$self(), visibility, looking)).getVisibilityModifier();
  }

  @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
  private void mantle$effectApplicable(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
    Boolean allowed = Platform.EVENT_BUS.post(new MobEffectEvent.Applicable(mantle$self(), effect, null)).getAllowed();
    if (allowed != null) {
      cir.setReturnValue(allowed);
    }
  }

  @ModifyExpressionValue(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
  private Object mantle$effectAdded(Object old, MobEffectInstance effect, @Nullable Entity source) {
    Platform.EVENT_BUS.post(new MobEffectEvent.Added(mantle$self(), (MobEffectInstance)old, effect, source));
    return old;
  }

  @WrapOperation(method = "completeUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
  private ItemStack mantle$finishUsing(ItemStack stack, Level level, LivingEntity self, Operation<ItemStack> original) {
    ItemStack used = stack.copy();
    ItemStack result = original.call(stack, level, self);
    return Platform.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(self, used, 0, result)).getResultStack();
  }

  @Inject(method = "randomTeleport(DDDZLjava/util/function/Predicate;)Z", at = @At("HEAD"), cancellable = true)
  private void mantle$teleport(double x, double y, double z, boolean particles, java.util.function.Predicate<?> invalid, CallbackInfoReturnable<Boolean> cir) {
    if (Platform.EVENT_BUS.post(new EntityTeleportEvent(mantle$self(), x, y, z)).isCanceled()) {
      cir.setReturnValue(false);
    }
  }

  /** Items can block without having the component, they decide it on their own */
  @WrapOperation(method = {"getItemBlockingWith", "applyItemBlocking"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
  private Object mantle$blocking(ItemStack stack, DataComponentType<?> type, Operation<Object> original) {
    Object value = original.call(stack, type);
    if (value == null && type == DataComponents.BLOCKS_ATTACKS && !stack.isEmpty() && stack.getItem().hasStackBehavior() && stack.canPerformAction(ItemAbilities.SHIELD_BLOCK)) {
      return Items.SHIELD.components().get(DataComponents.BLOCKS_ATTACKS);
    }
    return value;
  }

  /** Items with their own logic check the angle on their own */
  @ModifyArg(method = "applyItemBlocking", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/BlocksAttacks;resolveBlockedDamage(Lnet/minecraft/world/damagesource/DamageSource;FD)Ljava/util/Optional;"), index = 2)
  private double mantle$blockAngle(double angle) {
    return useItem.getItem().hasStackBehavior() ? 0d : angle;
  }

  /** The first call is for attacks that deal no damage, those have nothing to change */
  @WrapOperation(method = "applyItemBlocking", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/BlocksAttacks;resolveBlockedDamage(Lnet/minecraft/world/damagesource/DamageSource;FD)Ljava/util/Optional;", ordinal = 1))
  private Optional<Float> mantle$shieldBlock(BlocksAttacks component, DamageSource source, float damage, double angle, Operation<Optional<Float>> original, @Share("keepShield") LocalBooleanRef keepShield) {
    Optional<Float> blocked = original.call(component, source, damage, angle);
    if (blocked.isPresent()) {
      ShieldBlockEvent event = Platform.EVENT_BUS.post(new ShieldBlockEvent(mantle$self(), source, damage, blocked.get()));
      if (event.isCanceled()) {
        return Optional.empty();
      }
      keepShield.set(!event.isShieldTakesDamage());
      return Optional.of(event.getBlockedDamage());
    }
    return blocked;
  }

  @WrapOperation(method = "applyItemBlocking", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/BlocksAttacks;hurtBlockingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;F)V"))
  private void mantle$shieldDamage(BlocksAttacks component, Level level, ItemStack stack, LivingEntity self, InteractionHand hand, float damage, Operation<Void> original, @Share("keepShield") LocalBooleanRef keepShield) {
    if (!keepShield.get()) {
      original.call(component, level, stack, self, hand, damage);
    }
  }
}
