package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.player.PlayerEvent;

/** Fires the break speed event, here as this is where the position is known */
@Mixin(BlockBehaviour.class)
public class BlockBehaviourMixin {
  @WrapOperation(method = "getDestroyProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
  private float mantle$breakSpeed(Player player, BlockState state, Operation<Float> original, @Local(argsOnly = true) BlockPos pos) {
    float speed = original.call(player, state);
    PlayerEvent.BreakSpeed event = Platform.EVENT_BUS.post(new PlayerEvent.BreakSpeed(player, state, speed, speed, pos));
    return event.isCanceled() ? 0 : Math.max(0, event.getNewSpeed());
  }
}
