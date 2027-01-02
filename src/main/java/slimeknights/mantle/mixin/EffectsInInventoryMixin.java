package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.inject.CustomEffect;

import java.util.Collection;

/** Hides effects and changes their icons in the inventory */
@Mixin(EffectsInInventory.class)
public class EffectsInInventoryMixin {
  @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getActiveEffects()Ljava/util/Collection;"))
  private Collection<MobEffectInstance> mantle$hideEffects(Collection<MobEffectInstance> effects) {
    if (effects.stream().allMatch(effect -> !(effect.getEffect().value() instanceof CustomEffect custom) || custom.isVisibleInInventory(effect))) {
      return effects;
    }
    return effects.stream().filter(effect -> !(effect.getEffect().value() instanceof CustomEffect custom) || custom.isVisibleInInventory(effect)).toList();
  }

  @ModifyExpressionValue(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;getMobEffectSprite(Lnet/minecraft/core/Holder;)Lnet/minecraft/resources/Identifier;"))
  private Identifier mantle$icon(Identifier original, @Local MobEffectInstance effect) {
    Identifier icon = effect.getEffect().value() instanceof CustomEffect custom ? custom.getIcon(effect) : null;
    return icon != null ? icon : original;
  }
}
