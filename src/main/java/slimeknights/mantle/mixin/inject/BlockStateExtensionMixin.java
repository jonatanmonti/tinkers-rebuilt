package slimeknights.mantle.mixin.inject;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.StateExtension;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateExtensionMixin implements StateExtension {}
