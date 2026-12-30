package slimeknights.mantle.platform.common;

import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Vanilla results of using an axe, shovel or hoe on a block. They are data driven, so we tell the axe ones apart by the sound */
public class ToolStates {
  private ToolStates() {}

  @Nullable
  public static BlockState getModified(BlockState state, UseOnContext context, ItemAbility action) {
    if (action == ItemAbilities.SHOVEL_DOUSE) {
      return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT) ? state.setValue(CampfireBlock.LIT, false) : null;
    }
    if (action == ItemAbilities.SHOVEL_FLATTEN) {
      return find(context, BlockTransformers.SHOVEL, null);
    }
    if (action == ItemAbilities.HOE_TILL) {
      return find(context, BlockTransformers.HOE, null);
    }
    if (action == ItemAbilities.AXE_STRIP) {
      return find(context, BlockTransformers.AXE, SoundEvents.AXE_STRIP);
    }
    if (action == ItemAbilities.AXE_SCRAPE) {
      return find(context, BlockTransformers.AXE, SoundEvents.AXE_SCRAPE);
    }
    if (action == ItemAbilities.AXE_WAX_OFF) {
      return find(context, BlockTransformers.AXE, SoundEvents.AXE_WAX_OFF);
    }
    return null;
  }

  @Nullable
  private static BlockState find(UseOnContext context, ResourceKey<BlockTransformer> key, @Nullable Holder<SoundEvent> sound) {
    Level level = context.getLevel();
    BlockTransformer transformer = level.registryAccess().lookupOrThrow(Registries.BLOCK_TRANSFORMER).getValue(key);
    if (transformer != null) {
      for (BlockTransformData data : transformer.transforms()) {
        if ((sound == null || data.sound().map(Holder::value).orElse(null) == sound.value()) && !data.disallowedFaces().contains(context.getClickedFace())) {
          BlockState result = data.blockStateProvider().value().getOptionalState(level, level.getRandom(), context.getClickedPos());
          if (result != null) {
            return result;
          }
        }
      }
    }
    return null;
  }
}
