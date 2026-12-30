package slimeknights.mantle.mixin;

import net.minecraft.core.Holder;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.mantle.platform.common.ItemAbilities;
import slimeknights.mantle.platform.common.ItemAbility;

import javax.annotation.Nullable;

/** Lets our blocks react to the axes of vanilla and other mods */
@Mixin(BlockTransformer.class)
public class BlockTransformerMixin {
  @Nullable
  @ModifyExpressionValue(method = "transformBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/stateproviders/BlockStateProvider;getOptionalState(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
  private BlockState mantle$modifiedState(@Nullable BlockState modified, @Local(argsOnly = true) UseOnContext context, @Local BlockTransformer.BlockTransformData data) {
    if (modified != null) {
      return modified;
    }
    // the sound is the only thing that says what the tool is doing
    SoundEvent sound = data.sound().map(Holder::value).orElse(null);
    ItemAbility action = sound == SoundEvents.AXE_STRIP.value() ? ItemAbilities.AXE_STRIP
      : sound == SoundEvents.AXE_SCRAPE.value() ? ItemAbilities.AXE_SCRAPE
      : sound == SoundEvents.AXE_WAX_OFF.value() ? ItemAbilities.AXE_WAX_OFF : null;
    if (action == null) {
      return null;
    }
    BlockState state = context.getLevel().getBlockState(context.getClickedPos());
    return state.getBlock().getToolModifiedState(state, context, action, false);
  }
}
