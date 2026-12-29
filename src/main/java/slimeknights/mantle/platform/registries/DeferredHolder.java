package slimeknights.mantle.platform.registries;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Reference to an object which is registered later.
 * Vanilla seals {@link Holder}, so unlike on other loaders this is not a holder, use {@link #holder()} to fetch it.
 */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
  protected final ResourceKey<R> key;
  @Nullable
  private Holder<R> holder;

  protected DeferredHolder(ResourceKey<R> key) {
    this.key = Objects.requireNonNull(key);
  }

  public static <R, T extends R> DeferredHolder<R,T> create(ResourceKey<R> key) {
    return new DeferredHolder<>(key);
  }

  public static <R, T extends R> DeferredHolder<R,T> create(ResourceKey<? extends Registry<R>> registry, Identifier id) {
    return create(ResourceKey.create(registry, id));
  }

  @SuppressWarnings("unchecked")
  @Nullable
  private Holder<R> find() {
    if (holder == null) {
      Registry<R> registry = (Registry<R>) BuiltInRegistries.REGISTRY.getValue(key.registry());
      if (registry != null) {
        holder = registry.get(key).orElse(null);
      }
    }
    return holder;
  }

  /** Gets the vanilla holder, throwing if not yet registered */
  public Holder<R> holder() {
    Holder<R> found = find();
    if (found == null) {
      throw new NullPointerException("Trying to access unbound value: " + key);
    }
    return found;
  }

  public Optional<Holder<R>> asOptional() {
    return Optional.ofNullable(find());
  }

  public boolean isBound() {
    Holder<R> found = find();
    return found != null && found.isBound();
  }

  @SuppressWarnings("unchecked")
  public T value() {
    return (T) holder().value();
  }

  @Override
  public T get() {
    return value();
  }

  public ResourceKey<R> getKey() {
    return key;
  }

  public Identifier getId() {
    return key.identifier();
  }

  public boolean is(Identifier id) {
    return key.identifier().equals(id);
  }

  public boolean is(ResourceKey<R> other) {
    return key == other;
  }

  @Override
  public boolean equals(Object other) {
    return this == other || other instanceof DeferredHolder<?,?> h && h.key == key;
  }

  @Override
  public int hashCode() {
    return key.hashCode();
  }

  @Override
  public String toString() {
    return "DeferredHolder{" + key + "}";
  }

  /** Wraps an existing holder, for objects registered by the game */
  public static <R> DeferredHolder<R,R> of(Holder<R> holder) {
    DeferredHolder<R,R> deferred = new DeferredHolder<>(holder.unwrapKey().orElseThrow());
    deferred.holder = holder;
    return deferred;
  }
}
