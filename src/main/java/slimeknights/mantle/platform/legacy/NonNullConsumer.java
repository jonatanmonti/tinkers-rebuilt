package slimeknights.mantle.platform.legacy;


/** Consumer of values which are never null */
@FunctionalInterface
public interface NonNullConsumer<T> {
  void accept(T value);
}
