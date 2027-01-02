package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.inject.CustomEffect;

/** Hides effects and changes their icons in the corner of the screen */
@Mixin(Hud.class)
public class HudMixin {
  @WrapOperation(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;showIcon()Z"))
  private boolean mantle$hideEffects(MobEffectInstance effect, Operation<Boolean> original) {
    return original.call(effect) && (!(effect.getEffect().value() instanceof CustomEffect custom) || custom.isVisibleInGui(effect));
  }

  @ModifyExpressionValue(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;getMobEffectSprite(Lnet/minecraft/core/Holder;)Lnet/minecraft/resources/Identifier;"))
  private Identifier mantle$icon(Identifier original, @Local MobEffectInstance effect) {
    Identifier icon = effect.getEffect().value() instanceof CustomEffect custom ? custom.getIcon(effect) : null;
    return icon != null ? icon : original;
  }

  @Inject(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite", ordinal = 2, shift = At.Shift.AFTER))
  private void mantle$overlay(CallbackInfo info, @Local(argsOnly = true) GuiGraphicsExtractor graphics, @Local MobEffectInstance effect, @Local(ordinal = 2) int x, @Local(ordinal = 3) int y) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.player != null && effect.getEffect().value() instanceof CustomEffect custom) {
      Identifier overlay = custom.getOverlay(effect, minecraft.player);
      int height = overlay == null ? 0 : Math.clamp(custom.getOverlayHeight(effect, minecraft.player), 0, 18);
      if (height > 0) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, overlay, 18, 18, 0, 18 - height, x + 3, y + 21 - height, 18, height);
      }
    }
  }
}
