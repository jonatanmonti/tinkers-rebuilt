package slimeknights.tconstruct.common.mixin.client;

import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.tools.client.ToolClientEvents;

/** Shows the arm with some items, and hides the item fired by the ballista */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsMixin {
  @Shadow
  protected abstract void submitPlayerArm(PoseStack poseStack, SubmitNodeCollector collector, int light, float inverseArmHeight, float attack, InteractionHand hand, HumanoidArm arm, PlayerRenderState player);

  @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
  private void tconstruct$renderHand(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTicks, float xRot, InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
    if (state.isScoping || player.avatarRenderState == null) {
      return;
    }
    if (ToolClientEvents.isFiredByBallista(hand)) {
      ci.cancel();
    } else if (!player.avatarRenderState.isInvisible && ToolClientEvents.showArm(hand, stack)) {
      HumanoidArm arm = player.avatarRenderState.mainArm;
      poseStack.pushPose();
      submitPlayerArm(poseStack, collector, light, inverseArmHeight, attack, hand, hand == InteractionHand.MAIN_HAND ? arm : arm.getOpposite(), player);
      poseStack.popPose();
    }
  }
}
