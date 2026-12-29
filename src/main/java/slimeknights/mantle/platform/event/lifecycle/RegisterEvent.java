package slimeknights.mantle.platform.event.lifecycle;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.platform.event.Event;

/** Fired for each registry to add objects without a deferred register */
@Getter
@RequiredArgsConstructor
public class RegisterEvent extends Event {
  private final ResourceKey<? extends Registry<?>> registryKey;

  @SuppressWarnings("unchecked")
  public <T> void register(ResourceKey<? extends Registry<T>> key, Identifier id, java.util.function.Supplier<T> value) {
    if (key.equals(registryKey)) {
      Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.identifier()), id, value.get());
    }
  }
}
