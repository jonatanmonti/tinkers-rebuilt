package slimeknights.mantle.mixin.inject;

import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.TagExtension;

@Mixin(CompoundTag.class)
public abstract class CompoundTagExtensionMixin implements TagExtension {}
