package slimeknights.mantle.platform.event;

import slimeknights.mantle.platform.legacy.AttachCapabilitiesEvent;
import java.lang.reflect.ParameterizedType;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Default implementation of {@link IEventBus} */
public class EventBus implements IEventBus {
  private record Listener(EventPriority priority, boolean receiveCanceled, Class<?> type, Consumer<Event> action) {}

  private final List<Listener> listeners = new ArrayList<>();
  /** Sorted listeners for each event class, cleared when a listener is added */
  private final Map<Class<?>,List<Listener>> cache = new ConcurrentHashMap<>();

  @SuppressWarnings("unchecked")
  @Override
  public synchronized <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> listener) {
    listeners.add(new Listener(priority, receiveCanceled, type, (Consumer<Event>) listener));
    cache.clear();
  }

  @SuppressWarnings("unchecked")
  @Override
  public void register(Object target) {
    boolean isStatic = target instanceof Class<?>;
    Class<?> clazz = isStatic ? (Class<?>) target : target.getClass();
    for (Method method : clazz.getDeclaredMethods()) {
      SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
      if (annotation == null || Modifier.isStatic(method.getModifiers()) != isStatic) {
        continue;
      }
      if (method.getParameterCount() != 1 || !Event.class.isAssignableFrom(method.getParameterTypes()[0])) {
        throw new IllegalArgumentException("Event listener must take exactly one event: " + method);
      }
      // generic events are only for objects of the given type
      Class<?> filter = method.getGenericParameterTypes()[0] instanceof ParameterizedType type && AttachCapabilitiesEvent.class == type.getRawType() && type.getActualTypeArguments()[0] instanceof Class<?> argument ? argument : null;
      try {
        method.setAccessible(true);
        MethodHandle found = MethodHandles.lookup().unreflect(method);
        MethodHandle handle = isStatic ? found : found.bindTo(target);
        addListener(annotation.priority(), annotation.receiveCanceled(), (Class<Event>) method.getParameterTypes()[0], event -> {
          if (filter != null && !filter.isInstance(((AttachCapabilitiesEvent<?>) event).getObject())) {
            return;
          }
          try {
            handle.invoke(event);
          } catch (RuntimeException | Error e) {
            throw e;
          } catch (Throwable e) {
            throw new RuntimeException(e);
          }
        });
      } catch (IllegalAccessException e) {
        throw new IllegalArgumentException("Cannot access event listener " + method, e);
      }
    }
  }

  private synchronized List<Listener> find(Class<?> type) {
    return listeners.stream().filter(l -> l.type.isAssignableFrom(type)).sorted(Comparator.comparing(Listener::priority)).toList();
  }

  @Override
  public <T extends Event> T post(T event) {
    List<Listener> found = cache.get(event.getClass());
    if (found == null) {
      found = find(event.getClass());
      cache.put(event.getClass(), found);
    }
    for (Listener listener : found) {
      if (listener.receiveCanceled || !(event instanceof ICancellableEvent cancel && cancel.isCanceled())) {
        listener.action.accept(event);
      }
    }
    return event;
  }
}
