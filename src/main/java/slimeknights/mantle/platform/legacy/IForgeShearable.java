package slimeknights.mantle.platform.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Block or entity with special behavior when sheared */
public interface IForgeShearable {
  default boolean isShearable(ItemStack item, Level level, BlockPos pos) {
    return true;
  }

  List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos, int fortune);
}
