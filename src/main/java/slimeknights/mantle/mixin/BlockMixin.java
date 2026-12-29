package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.level.BlockDropsEvent;

/** Fires the event to change the experience dropped by blocks */
@Mixin(Block.class)
public class BlockMixin {
  /** Block being harvested on this thread */
  private record Harvest(BlockState state, @Nullable Entity breaker, ItemStack tool) {}
  @Unique
  private static final ThreadLocal<Harvest> mantle$harvest = new ThreadLocal<>();

  @WrapMethod(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V")
  private static void mantle$dropResources(BlockState state, Level level, BlockPos pos, @Nullable BlockEntity be, @Nullable Entity breaker, ItemStack tool, Operation<Void> original) {
    Harvest last = mantle$harvest.get();
    mantle$harvest.set(new Harvest(state, breaker, tool));
    try {
      original.call(state, level, pos, be, breaker, tool);
    } finally {
      mantle$harvest.set(last);
    }
  }

  @ModifyVariable(method = "popExperience", at = @At("HEAD"), argsOnly = true)
  private int mantle$experience(int amount, ServerLevel level, BlockPos pos) {
    Harvest harvest = mantle$harvest.get();
    if (harvest != null) {
      return Platform.EVENT_BUS.post(new BlockDropsEvent(level, pos, harvest.state, harvest.breaker, harvest.tool, amount)).getDroppedExperience();
    }
    return amount;
  }
}
