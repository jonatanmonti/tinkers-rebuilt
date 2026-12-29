package slimeknights.mantle.platform.legacy;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/** Lazily created capability instance which tells its listeners once it is no longer valid */
public class LazyOptional<T> {
  private static final LazyOptional<?> EMPTY = new LazyOptional<>(null);
  @Nullable
  private NonNullSupplier<T> supplier;
  @Nullable
  private T value;
  private boolean valid = true;
  private final List<NonNullConsumer<LazyOptional<T>>> listeners = new ArrayList<>();

  private LazyOptional(@Nullable NonNullSupplier<T> supplier) {
    this.supplier = supplier;
  }

  @SuppressWarnings("unchecked")
  public static <T> LazyOptional<T> of(@Nullable NonNullSupplier<T> supplier) {
    return supplier == null ? empty() : new LazyOptional<>(supplier);
  }

  /** Wraps a value which may be missing */
  public static <T> LazyOptional<T> ofNullable(@Nullable T value) {
    return value == null ? empty() : new LazyOptional<>(() -> value);
  }

  @SuppressWarnings("unchecked")
  public static <T> LazyOptional<T> empty() {
    return (LazyOptional<T>) EMPTY;
  }

  @SuppressWarnings("unchecked")
  public <X> LazyOptional<X> cast() {
    return (LazyOptional<X>) this;
  }

  @Nullable
  private T getValue() {
    if (!valid || supplier == null) {
      return null;
    }
    if (value == null) {
      value = supplier.get();
    }
    return value;
  }

  public boolean isPresent() {
    return valid && supplier != null;
  }

  public void ifPresent(NonNullConsumer<? super T> consumer) {
    T value = getValue();
    if (value != null) {
      consumer.accept(value);
    }
  }

  public Optional<T> resolve() {
    return Optional.ofNullable(getValue());
  }

  public <U> Optional<U> map(Function<? super T,? extends U> mapper) {
    return resolve().map(mapper);
  }

  public <U> LazyOptional<U> lazyMap(Function<? super T,? extends U> mapper) {
    return isPresent() ? new LazyOptional<>(() -> mapper.apply(orElseThrow(IllegalStateException::new))) : empty();
  }

  public Optional<T> filter(Predicate<? super T> predicate) {
    return resolve().filter(predicate);
  }

  public T orElse(@Nullable T other) {
    T value = getValue();
    return value != null ? value : other;
  }

  public T orElseGet(NonNullSupplier<? extends T> other) {
    T value = getValue();
    return value != null ? value : other.get();
  }

  public <X extends Throwable> T orElseThrow(NonNullSupplier<? extends X> exception) throws X {
    T value = getValue();
    if (value != null) {
      return value;
    }
    throw exception.get();
  }

  public void addListener(NonNullConsumer<LazyOptional<T>> listener) {
    if (isPresent()) {
      listeners.add(listener);
    } else {
      listener.accept(this);
    }
  }

  public void invalidate() {
    if (valid && supplier != null) {
      valid = false;
      listeners.forEach(listener -> listener.accept(this));
      listeners.clear();
    }
  }

  public void removeListener(NonNullConsumer<LazyOptional<T>> listener) {
    listeners.remove(listener);
  }
}
