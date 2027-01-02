package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Item hooks for gliding and shields */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
  @Inject(method = "canGlideUsing", at = @At("HEAD"), cancellable = true)
  private static void mantle$canGlide(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
    if (slot == EquipmentSlot.CHEST && !stack.isEmpty() && stack.getItem().hasStackBehavior()) {
      cir.setReturnValue(stack.getItem().canElytraFly(stack, null));
    }
  }

  @Inject(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canGlide()Z"), cancellable = true)
  private void mantle$glide(CallbackInfo ci) {
    LivingEntity self = (LivingEntity)(Object)this;
    ItemStack chest = self.getItemBySlot(EquipmentSlot.CHEST);
    if (!chest.isEmpty() && chest.getItem().hasStackBehavior() && chest.getItem().canElytraFly(chest, self) && self.canGlide()) {
      int ticks = self.getFallFlyingTicks();
      if (!chest.getItem().elytraFlightTick(chest, self, ticks)) {
        self.setSharedFlag(7, false);
      } else if ((ticks + 1) % 10 == 0) {
        self.gameEvent(GameEvent.ELYTRA_GLIDE);
      }
      ci.cancel();
    }
  }

  @Inject(method = "getSecondsToDisableBlocking", at = @At("HEAD"), cancellable = true)
  private void mantle$disableShield(CallbackInfoReturnable<Float> cir) {
    LivingEntity self = (LivingEntity)(Object)this;
    ItemStack weapon = self.getWeaponItem();
    if (!weapon.isEmpty() && weapon.getItem().hasStackBehavior()) {
      cir.setReturnValue(weapon.getItem().canDisableShield(weapon, ItemStack.EMPTY, self, self) ? 5f : 0f);
    }
  }

  /** Lets the item know that the stack in use was replaced */
  @WrapOperation(method = "updatingUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isSameItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
  private boolean mantle$continueUsing(ItemStack held, ItemStack using, Operation<Boolean> original) {
    return using.isEmpty() ? original.call(held, using) : original.call(held, using) && using.getItem().canContinueUsing(using, held);
  }
}
