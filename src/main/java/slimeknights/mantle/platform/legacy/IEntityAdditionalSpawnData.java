package slimeknights.mantle.platform.legacy;

import net.minecraft.network.RegistryFriendlyByteBuf;

/** Entity that sends extra data when a player starts tracking it */
public interface IEntityAdditionalSpawnData {
  void writeSpawnData(RegistryFriendlyByteBuf buffer);

  void readSpawnData(RegistryFriendlyByteBuf buffer);
}
