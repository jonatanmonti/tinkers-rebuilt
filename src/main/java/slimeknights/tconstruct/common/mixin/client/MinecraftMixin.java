package slimeknights.tconstruct.common.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.tools.client.ToolClientEvents;

/** Clicks in the air, which vanilla does not tell to the items */
@Mixin(Minecraft.class)
public class MinecraftMixin {
  @Shadow
  public LocalPlayer player;
  @Shadow
  public HitResult hitResult;

  @Inject(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z", ordinal = 1), cancellable = true)
  private void tconstruct$rightClickEmpty(CallbackInfo ci, @Local ItemStack held, @Local InteractionHand hand) {
    if (held.isEmpty() && (hitResult == null || hitResult.getType() == HitResult.Type.MISS) && ToolClientEvents.rightClickEmpty(player, hand)) {
      ci.cancel();
    }
  }

  @Inject(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;resetAttackStrengthTicker()V", shift = At.Shift.AFTER))
  private void tconstruct$leftClickEmpty(CallbackInfoReturnable<Boolean> cir) {
    ToolClientEvents.leftClickEmpty(player);
  }
}
