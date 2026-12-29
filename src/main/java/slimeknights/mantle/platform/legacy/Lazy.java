package slimeknights.mantle.platform.legacy;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Value created on first use */
public final class Lazy<T> implements Supplier<T> {
  @Nullable
  private Supplier<T> supplier;
  private T value;

  private Lazy(Supplier<T> supplier) {
    this.supplier = supplier;
  }

  public static <T> Lazy<T> of(Supplier<T> supplier) {
    return new Lazy<>(supplier);
  }

  @Override
  public T get() {
    if (supplier != null) {
      value = supplier.get();
      supplier = null;
    }
    return value;
  }
}
