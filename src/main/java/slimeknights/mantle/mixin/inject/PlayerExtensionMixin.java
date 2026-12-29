package slimeknights.mantle.mixin.inject;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.PlayerExtension;

@Mixin(Player.class)
public abstract class PlayerExtensionMixin implements PlayerExtension {}
