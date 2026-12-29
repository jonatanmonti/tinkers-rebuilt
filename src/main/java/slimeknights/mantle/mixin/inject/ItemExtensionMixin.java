package slimeknights.mantle.mixin.inject;

import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.ItemExtension;

@Mixin(Item.class)
public abstract class ItemExtensionMixin implements ItemExtension {}
