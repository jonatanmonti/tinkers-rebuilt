package slimeknights.mantle.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Item hooks before breaking and using blocks */
@Mixin(ServerPlayerGameMode.class)
public class ServerPlayerGameModeMixin {
  @Shadow @Final
  protected ServerPlayer player;

  @Inject(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"), cancellable = true)
  private void mantle$startBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
    ItemStack stack = player.getMainHandItem();
    if (!stack.isEmpty() && stack.getItem().onBlockStartBreak(stack, pos, player)) {
      cir.setReturnValue(false);
    }
  }

  @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
  private void mantle$useFirst(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
    if (!stack.isEmpty() && !player.isSpectator()) {
      InteractionResult result = stack.getItem().onItemUseFirst(stack, new UseOnContext(player, hand, hit));
      if (result != InteractionResult.PASS) {
        cir.setReturnValue(result);
      }
    }
  }
}
