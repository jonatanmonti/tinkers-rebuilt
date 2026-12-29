package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.TickEvent;
import slimeknights.mantle.platform.event.living.LivingDamageEvent;
import slimeknights.mantle.platform.event.living.LivingHurtEvent;
import slimeknights.mantle.platform.event.player.AttackEntityEvent;
import slimeknights.mantle.platform.event.player.PlayerInteractEvent;

/** Fires our events about players */
@Mixin(value = Player.class, priority = 900)
public abstract class PlayerEventsMixin {
  private Player mantle$self() {
    return (Player)(Object)this;
  }

  @Inject(method = "tick", at = @At("TAIL"))
  private void mantle$tick(CallbackInfo ci) {
    Platform.EVENT_BUS.post(new TickEvent.PlayerTickEvent(mantle$self()));
  }

  @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
  private void mantle$attack(Entity target, CallbackInfo ci) {
    if (Platform.EVENT_BUS.post(new AttackEntityEvent(mantle$self(), target)).isCanceled()) {
      ci.cancel();
    }
  }

  @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
  private void mantle$interact(Entity target, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
    if (!mantle$self().isSpectator()) {
      PlayerInteractEvent.EntityInteract event = Platform.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(mantle$self(), hand, target, InteractionResult.PASS));
      if (event.isCanceled()) {
        cir.setReturnValue(event.getCancellationResult());
      }
    }
  }

  @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
  private float mantle$hurt(Player self, DamageSource source, float damage, Operation<Float> original) {
    LivingHurtEvent event = Platform.EVENT_BUS.post(new LivingHurtEvent(self, source, damage));
    return event.isCanceled() || event.getAmount() <= 0 ? 0 : original.call(self, source, event.getAmount());
  }

  @ModifyVariable(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setAbsorptionAmount(F)V", ordinal = 0, shift = At.Shift.AFTER), argsOnly = true)
  private float mantle$damage(float damage, ServerLevel level, DamageSource source) {
    LivingDamageEvent event = Platform.EVENT_BUS.post(new LivingDamageEvent(mantle$self(), source, damage));
    return event.isCanceled() ? 0 : Math.max(0, event.getAmount());
  }
}
