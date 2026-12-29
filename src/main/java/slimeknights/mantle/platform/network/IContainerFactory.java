package slimeknights.mantle.platform.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Creates a menu on the client using extra data written by the server */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {
  T create(int id, Inventory inventory, RegistryFriendlyByteBuf buffer);
}
