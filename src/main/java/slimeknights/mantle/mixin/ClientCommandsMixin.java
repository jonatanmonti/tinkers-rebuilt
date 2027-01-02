package slimeknights.mantle.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.mantle.command.client.MantleClientCommand;

/** The server sends its commands again when the permissions change, so ours have to be added again */
@Mixin(ClientPacketListener.class)
public class ClientCommandsMixin {
  @Inject(method = "handleCommands", at = @At("RETURN"))
  private void mantle$addCommands(ClientboundCommandsPacket packet, CallbackInfo ci) {
    MantleClientCommand.addSuggestions((ClientPacketListener)(Object)this);
  }
}
