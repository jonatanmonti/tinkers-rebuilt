package slimeknights.mantle.mixin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to the commands the client knows, to add ours to those of the server */
@Mixin(CommandBox.class)
public interface CommandBoxAccessor {
  @Accessor("dispatcher")
  CommandDispatcher<?> mantle$getDispatcher();
}
