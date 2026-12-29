package slimeknights.mantle.mixin.inject;

import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.BufferExtension;

@Mixin(RegistryFriendlyByteBuf.class)
public abstract class RegistryFriendlyByteBufExtensionMixin implements BufferExtension {}
