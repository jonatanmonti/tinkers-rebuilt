package slimeknights.mantle.mixin.inject;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.StackExtension;

@Mixin(ItemStack.class)
public abstract class ItemStackExtensionMixin implements StackExtension {}
