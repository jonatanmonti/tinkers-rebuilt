package slimeknights.mantle.platform.legacy;

import net.minecraft.nbt.Tag;

/** Capability provider that is saved with its holder */
public interface ICapabilitySerializable<T extends Tag> extends ICapabilityProvider, INBTSerializable<T> {}
