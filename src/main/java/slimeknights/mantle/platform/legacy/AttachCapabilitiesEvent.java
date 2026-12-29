package slimeknights.mantle.platform.legacy;

import net.minecraft.resources.Identifier;
import slimeknights.mantle.platform.event.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Event to add capabilities to an object when it is first queried */
public class AttachCapabilitiesEvent<T> extends Event {
  private final T object;
  private final Map<Identifier,ICapabilityProvider> capabilities = new LinkedHashMap<>();
  private final List<Runnable> listeners = new ArrayList<>();

  public AttachCapabilitiesEvent(T object) {
    this.object = object;
  }

  public T getObject() {
    return object;
  }

  public void addCapability(Identifier key, ICapabilityProvider provider) {
    if (capabilities.putIfAbsent(key, provider) != null) {
      throw new IllegalStateException("Duplicate capability key: " + key);
    }
  }

  public void addListener(Runnable listener) {
    listeners.add(listener);
  }

  public Map<Identifier,ICapabilityProvider> getCapabilities() {
    return Collections.unmodifiableMap(capabilities);
  }

  public List<Runnable> getListeners() {
    return Collections.unmodifiableList(listeners);
  }
}
