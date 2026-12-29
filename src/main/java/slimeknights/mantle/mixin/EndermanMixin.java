package slimeknights.mantle.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Item hook to look at endermen */
@Mixin(Enderman.class)
public class EndermanMixin {
  @Inject(method = "isBeingStaredBy", at = @At("HEAD"), cancellable = true)
  private void mantle$mask(Player player, CallbackInfoReturnable<Boolean> cir) {
    ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
    if (!helmet.isEmpty() && helmet.getItem().isEnderMask(helmet, player, (Enderman)(Object)this)) {
      cir.setReturnValue(false);
    }
  }
}
