package slimeknights.mantle.item.tooltip;

import slimeknights.mantle.platform.common.TooltipList;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import slimeknights.mantle.util.TranslationHelper;

import java.util.List;

/**
 * TODO: remove in a later build after we no longer use this
 */
@Deprecated(forRemoval = true)
public class BlockTooltipItem extends BlockItem {
  public BlockTooltipItem(Block blockIn, Item.Properties builder) {
    super(blockIn, builder);
  }

  @Override
  public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
    try (TooltipList tooltip = new TooltipList(builder)) {
      super.appendHoverText(stack, context, display, tooltip::add, flag);
      TranslationHelper.addOptionalTooltip(stack, tooltip);
    }
  }
}
