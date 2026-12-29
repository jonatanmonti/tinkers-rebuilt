package slimeknights.mantle.platform.legacy;

import net.minecraft.nbt.Tag;

/** Object that saves to a tag */
public interface INBTSerializable<T extends Tag> {
  T serializeNBT();

  void deserializeNBT(T nbt);
}
