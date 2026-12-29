package slimeknights.mantle.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Calls the use method of our blocks, which handles the click with and without items at once */
@Mixin(BlockStateBase.class)
public class BlockStateUseMixin {
  @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
  private void mantle$use(ItemStack stack, Level level, Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
    BlockState state = (BlockState)(Object)this;
    InteractionResult result = state.getBlock().use(state, level, hit.getBlockPos(), player, hand, hit);
    if (result != null) {
      cir.setReturnValue(result);
    }
  }
}
