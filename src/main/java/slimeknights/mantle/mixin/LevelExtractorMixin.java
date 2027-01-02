package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;
import slimeknights.mantle.client.FluidOverlay;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.tools.client.ToolRenderEvents;

/** Finds what we draw over the game: overlays at the eyes and the blocks affected by large tools */
@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
  @Shadow
  @Final
  private Minecraft minecraft;

  @Inject(method = "extractPlayerState", at = @At("HEAD"))
  private void mantle$fluidOverlay(CallbackInfo ci) {
    FluidOverlay.reset();
    if (minecraft.player != null) {
      FluidOverlay.extractFluid(minecraft.player);
    }
  }

  @ModifyExpressionValue(method = "extractPlayerState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;getViewBlockingState(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/renderer/culling/Frustum;)Lnet/minecraft/world/level/block/state/BlockState;"))
  private BlockState mantle$transparentOverlay(BlockState state) {
    if (state != null && state.is(TinkerTags.Blocks.TRANSPARENT_OVERLAY)) {
      FluidOverlay.extractBlock(minecraft.player, state);
      return null;
    }
    return state;
  }

  @Inject(method = "extractBlockOutline", at = @At("TAIL"))
  private void mantle$toolOutline(CallbackInfo ci, @Local(argsOnly = true) LevelRenderState state) {
    ToolRenderEvents.extractOutlines(state);
  }

  @Inject(method = "extractBlockDestroyAnimation", at = @At("TAIL"))
  private void mantle$toolDamage(CallbackInfo ci, @Local(argsOnly = true) LevelRenderState state) {
    ToolRenderEvents.extractDamage(state);
  }
}
