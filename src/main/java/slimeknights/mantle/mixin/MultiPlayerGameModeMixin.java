package slimeknights.mantle.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Item hooks before breaking and using blocks, client side */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
  @Shadow @Final
  private Minecraft minecraft;

  @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
  private void mantle$startBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
    LocalPlayer player = minecraft.player;
    ItemStack stack = player.getMainHandItem();
    if (!stack.isEmpty() && !player.isSpectator() && stack.getItem().onBlockStartBreak(stack, pos, player)) {
      cir.setReturnValue(false);
    }
  }

  @Inject(method = "performUseItemOn", at = @At("HEAD"), cancellable = true)
  private void mantle$useFirst(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
    ItemStack stack = player.getItemInHand(hand);
    if (!stack.isEmpty() && !player.isSpectator()) {
      InteractionResult result = stack.getItem().onItemUseFirst(stack, new UseOnContext(player, hand, hit));
      if (result != InteractionResult.PASS) {
        cir.setReturnValue(result);
      }
    }
  }
}
