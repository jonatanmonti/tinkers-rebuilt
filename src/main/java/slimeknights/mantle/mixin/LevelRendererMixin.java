package slimeknights.mantle.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.tools.client.ToolRenderEvents;

/** Draws the outline on the extra blocks from large tools */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
  @Unique
  private boolean mantle$extraOutline;

  @Shadow
  private void submitBlockOutline(PoseStack poseStack, SubmitNodeCollector collector, LevelRenderState state) {}

  @Inject(method = "submitBlockOutline", at = @At("TAIL"))
  private void mantle$toolOutline(PoseStack poseStack, SubmitNodeCollector collector, LevelRenderState state, CallbackInfo ci) {
    if (!mantle$extraOutline && state.blockOutlineRenderState != null) {
      BlockOutlineRenderState target = state.blockOutlineRenderState;
      mantle$extraOutline = true;
      for (BlockOutlineRenderState extra : ToolRenderEvents.getOutlines()) {
        state.blockOutlineRenderState = extra;
        submitBlockOutline(poseStack, collector, state);
      }
      state.blockOutlineRenderState = target;
      mantle$extraOutline = false;
    }
  }
}
