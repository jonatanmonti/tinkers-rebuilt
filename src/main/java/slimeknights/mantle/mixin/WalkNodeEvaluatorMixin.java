package slimeknights.mantle.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.mantle.platform.fluids.ITypedFluid;

/** Lets our blocks choose how mobs see them when walking */
@Mixin(WalkNodeEvaluator.class)
public class WalkNodeEvaluatorMixin {
  @Inject(method = "getPathTypeFromState", at = @At("HEAD"), cancellable = true)
  private static void mantle$pathType(BlockGetter level, BlockPos pos, CallbackInfoReturnable<PathType> info) {
    BlockState state = level.getBlockState(pos);
    PathType type = state.getBlock().getBlockPathType(state, level, pos, null);
    if (type != null) {
      info.setReturnValue(type);
    } else if (state.getBlock() instanceof LiquidBlock && state.getFluidState().getType() instanceof ITypedFluid typed) {
      // hot fluids are avoided like lava
      info.setReturnValue(typed.getFluidType().isCanSwim() ? PathType.WATER : PathType.LAVA);
    }
  }
}
