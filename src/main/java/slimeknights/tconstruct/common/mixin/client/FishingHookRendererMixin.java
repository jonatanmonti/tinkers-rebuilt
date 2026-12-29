package slimeknights.tconstruct.common.mixin.client;

import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.tools.TinkerTools;

/** Makes the line start from our fishing rod */
@Mixin(FishingHookRenderer.class)
public class FishingHookRendererMixin {
  @Inject(method = "getHoldingArm", at = @At("HEAD"), cancellable = true)
  private static void tconstruct$holdingArm(Player owner, CallbackInfoReturnable<HumanoidArm> cir) {
    if (owner.getMainHandItem().is(TinkerTools.fishingRod.get())) {
      cir.setReturnValue(owner.getMainArm());
    }
  }
}
