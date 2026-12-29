package slimeknights.mantle.mixin;

import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets our blocks choose what they stick to when moved by a piston */
@Mixin(PistonStructureResolver.class)
public class PistonStructureResolverMixin {
  @Inject(method = "isSticky", at = @At("HEAD"), cancellable = true)
  private static void mantle$isSticky(BlockState state, CallbackInfoReturnable<Boolean> cir) {
    if (state.getBlock().isStickyBlock(state)) {
      cir.setReturnValue(true);
    }
  }

  @Inject(method = "canStickToEachOther", at = @At("RETURN"), cancellable = true)
  private static void mantle$canStick(BlockState first, BlockState second, CallbackInfoReturnable<Boolean> cir) {
    Boolean forward = first.getBlock().canStickTo(first, second);
    Boolean backward = second.getBlock().canStickTo(second, first);
    if (forward != null || backward != null) {
      boolean vanilla = cir.getReturnValueZ();
      cir.setReturnValue((forward == null ? vanilla : forward) && (backward == null ? vanilla : backward));
    }
  }
}
