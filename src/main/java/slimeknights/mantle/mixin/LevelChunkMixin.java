package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells our blocks that they changed or were removed, while the block entity is still there */
@Mixin(LevelChunk.class)
public class LevelChunkMixin {
  @Shadow @Final
  private Level level;

  @Inject(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z", ordinal = 0))
  private void mantle$onRemove(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> info, @Local(ordinal = 1) BlockState oldState) {
    // 256 skips the side effects of the block entity
    if (!level.isClientSide() && (flags & 256) == 0) {
      oldState.getBlock().onRemove(oldState, level, pos, state, (flags & 64) != 0);
    }
  }
}
