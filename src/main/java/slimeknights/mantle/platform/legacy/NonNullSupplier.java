package slimeknights.mantle.platform.legacy;


/** Supplier of values which are never null */
@FunctionalInterface
public interface NonNullSupplier<T> {
  T get();
}
