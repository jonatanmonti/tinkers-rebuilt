package slimeknights.mantle.platform.common;

import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;

import javax.annotation.Nullable;

/** Component holder allowing changes, implemented by our fluid stack. Vanilla's item stack has matching methods without the interface. */
public interface MutableDataComponentHolder extends DataComponentHolder {
  @Nullable
  <T> T set(DataComponentType<T> type, @Nullable T value);
  @Nullable
  <T> T remove(DataComponentType<? extends T> type);
  void applyComponents(DataComponentPatch patch);
  void applyComponents(DataComponentMap map);
}
