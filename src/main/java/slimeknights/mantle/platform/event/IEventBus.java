package slimeknights.mantle.platform.event;

import java.util.function.Consumer;

/** Minimal event bus used in place of the loader provided one, Fabric callbacks and mixins post into it. */
public interface IEventBus {
  <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> listener);
  default <T extends Event> void addListener(EventPriority priority, Class<T> type, Consumer<T> listener) { addListener(priority, false, type, listener); }
  default <T extends Event> void addListener(Class<T> type, Consumer<T> listener) { addListener(EventPriority.NORMAL, false, type, listener); }
  /** Registers all methods annotated with {@link SubscribeEvent}. Pass a class for static methods, an instance for the rest. */
  /** Listens to capability attachment for a type of object */
  @SuppressWarnings({"unchecked", "rawtypes"})
  default <T> void addGenericListener(Class<T> type, EventPriority priority, Consumer<slimeknights.mantle.platform.legacy.AttachCapabilitiesEvent<T>> listener) {
    addListener(priority, false, slimeknights.mantle.platform.legacy.AttachCapabilitiesEvent.class, event -> {
      if (type.isInstance(event.getObject())) {
        ((Consumer) listener).accept(event);
      }
    });
  }
  default <T> void addGenericListener(Class<T> type, Consumer<slimeknights.mantle.platform.legacy.AttachCapabilitiesEvent<T>> listener) { addGenericListener(type, EventPriority.NORMAL, listener); }

  void register(Object target);
  <T extends Event> T post(T event);
}
