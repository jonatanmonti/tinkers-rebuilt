package slimeknights.mantle.platform.registries;

import slimeknights.mantle.platform.event.lifecycle.RegisterEvent;
import slimeknights.mantle.platform.Platform;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import slimeknights.mantle.platform.event.IEventBus;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Collects objects to register, then registers them all at once in {@link #registerAll()}.
 * Registries are handled in a fixed order so objects may freely reference each other regardless of class loading order.
 */
public class DeferredRegister<T> {
  /** Registries that must run before all others, in order. Anything else runs afterwards in the order it was added. */
  private static final List<ResourceKey<? extends Registry<?>>> ORDER = List.of(
    Registries.SOUND_EVENT, Registries.ATTRIBUTE, Registries.DATA_COMPONENT_TYPE, Registries.MOB_EFFECT, Registries.PARTICLE_TYPE,
    PlatformRegistries.Keys.FLUID_TYPES, Registries.FLUID, Registries.BLOCK, Registries.ENTITY_TYPE, Registries.ITEM,
    Registries.BLOCK_ENTITY_TYPE, Registries.POTION, Registries.MENU, Registries.RECIPE_TYPE, Registries.RECIPE_SERIALIZER);
  private static final List<DeferredRegister<?>> PENDING = new ArrayList<>();
  /** Key of the object being created right now. Vanilla properties need the ID before the constructor runs, a mixin fetches it from here. */
  private static final ThreadLocal<ResourceKey<?>> CURRENT = new ThreadLocal<>();

  protected final ResourceKey<? extends Registry<T>> registryKey;
  protected final String namespace;
  private final Map<DeferredHolder<T,? extends T>,Function<Identifier,? extends T>> entries = new LinkedHashMap<>();
  private final Map<Identifier,Identifier> aliases = new LinkedHashMap<>();
  private boolean added = false;

  protected DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
    this.registryKey = registryKey;
    this.namespace = namespace;
  }

  public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registry, String namespace) {
    return new DeferredRegister<>(registry, namespace);
  }

  public static <T> DeferredRegister<T> create(Registry<T> registry, String namespace) {
    return new DeferredRegister<>(registry.key(), namespace);
  }

  /** Gets the key currently being registered if it belongs to the given registry */
  @SuppressWarnings("unchecked")
  @Nullable
  public static <R> ResourceKey<R> currentKey(ResourceKey<? extends Registry<R>> registry) {
    ResourceKey<?> key = CURRENT.get();
    return key != null && key.isFor(registry) ? (ResourceKey<R>) key : null;
  }

  public String getNamespace() {
    return namespace;
  }

  public ResourceKey<? extends Registry<T>> getRegistryKey() {
    return registryKey;
  }

  protected <I extends T> DeferredHolder<T,I> createHolder(ResourceKey<? extends Registry<T>> registryKey, Identifier key) {
    return DeferredHolder.create(registryKey, key);
  }

  public <I extends T> DeferredHolder<T,I> register(String name, Supplier<? extends I> sup) {
    return register(name, id -> sup.get());
  }

  public <I extends T> DeferredHolder<T,I> register(String name, Function<Identifier,? extends I> func) {
    DeferredHolder<T,I> holder = createHolder(registryKey, Identifier.fromNamespaceAndPath(namespace, name));
    if (entries.putIfAbsent(holder, func) != null) {
      throw new IllegalArgumentException("Duplicate registration " + name);
    }
    return holder;
  }

  public void addAlias(Identifier from, Identifier to) {
    aliases.put(from, to);
  }

  public Collection<DeferredHolder<T,? extends T>> getEntries() {
    return Collections.unmodifiableSet(entries.keySet());
  }

  /** Queues this register, the objects are created in {@link #registerAll()} */
  public void register(IEventBus bus) {
    if (!added) {
      added = true;
      PENDING.add(this);
    }
  }

  /** Registers all queued objects. Called once by each mod after all its registers are queued. */
  public static void registerAll() {
    List<DeferredRegister<?>> registers = new ArrayList<>(PENDING);
    PENDING.clear();
    for (ResourceKey<? extends Registry<?>> key : ORDER) {
      for (DeferredRegister<?> register : registers) {
        if (register.registryKey == key) {
          register.registerEntries();
        }
      }
      Platform.MOD_BUS.post(new RegisterEvent(key));
    }
    for (DeferredRegister<?> register : registers) {
      if (!ORDER.contains(register.registryKey)) {
        register.registerEntries();
      }
    }
    for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
      if (!ORDER.contains(registry.key())) {
        Platform.MOD_BUS.post(new RegisterEvent(registry.key()));
      }
    }
  }

  @SuppressWarnings("unchecked")
  private void registerEntries() {
    Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
    if (registry == null) {
      throw new IllegalStateException("Unknown registry " + registryKey);
    }
    entries.forEach((holder, constructor) -> {
      ResourceKey<?> previous = CURRENT.get();
      CURRENT.set(holder.getKey());
      try {
        Registry.register(registry, holder.getKey(), constructor.apply(holder.getId()));
      } catch (RuntimeException e) {
        throw new IllegalStateException("Failed to register " + holder.getKey(), e);
      } finally {
        CURRENT.set(previous);
      }
    });
    aliases.forEach(registry::addAlias);
  }
}
