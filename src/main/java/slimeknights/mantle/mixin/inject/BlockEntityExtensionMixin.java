package slimeknights.mantle.mixin.inject;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.BlockEntityExtension;

@Mixin(BlockEntity.class)
public abstract class BlockEntityExtensionMixin implements BlockEntityExtension {}
