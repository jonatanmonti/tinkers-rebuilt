package slimeknights.mantle.mixin.inject;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.LevelExtension;

@Mixin(Level.class)
public abstract class LevelExtensionMixin implements LevelExtension {}
