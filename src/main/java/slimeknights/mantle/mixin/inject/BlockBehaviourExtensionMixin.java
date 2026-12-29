package slimeknights.mantle.mixin.inject;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.BlockExtension;

@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourExtensionMixin implements BlockExtension {}
