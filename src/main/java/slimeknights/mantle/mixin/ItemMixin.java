package slimeknights.mantle.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.platform.common.TooltipBlock;

import java.util.function.Consumer;

/** Lets blocks add to the tooltip of their item */
@Mixin(Item.class)
public class ItemMixin {
  @Inject(method = "appendHoverText", at = @At("HEAD"))
  private void mantle$blockTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag, CallbackInfo info) {
    if ((Object) this instanceof BlockItem item && item.getBlock() instanceof TooltipBlock block) {
      block.appendHoverText(stack, context, display, builder, flag);
    }
  }
}
