package slimeknights.mantle.platform.legacy;

import net.minecraft.core.Direction;
import javax.annotation.Nullable;

/** Object which provides capabilities */
public interface ICapabilityProvider {
  <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side);

  default <T> LazyOptional<T> getCapability(Capability<T> capability) {
    return getCapability(capability, null);
  }
}
