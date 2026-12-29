package slimeknights.mantle.platform.client;

import net.minecraft.server.packs.resources.ResourceManager;
import slimeknights.mantle.Mantle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Resources which load before the models */
public class EarlyResources {
  private static final List<Consumer<ResourceManager>> LISTENERS = new ArrayList<>();

  private EarlyResources() {}

  public static void register(Consumer<ResourceManager> listener) {
    LISTENERS.add(listener);
  }

  /** Called when the models start loading */
  public static void load(ResourceManager manager) {
    for (Consumer<ResourceManager> listener : LISTENERS) {
      try {
        listener.accept(manager);
      } catch (RuntimeException e) {
        Mantle.logger.error("Failed to load resources", e);
      }
    }
  }
}
