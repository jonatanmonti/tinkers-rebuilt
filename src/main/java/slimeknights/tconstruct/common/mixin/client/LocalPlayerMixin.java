package slimeknights.tconstruct.common.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.tools.client.ToolClientEvents;

/** Speed while using an item */
@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
  @ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
  private float tconstruct$useItemSpeed(float speed) {
    return speed * ToolClientEvents.getUseItemSpeed((LocalPlayer)(Object)this);
  }
}
