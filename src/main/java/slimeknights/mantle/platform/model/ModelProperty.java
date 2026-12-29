package slimeknights.mantle.platform.model;

import java.util.function.Predicate;

/** Key for {@link ModelData} */
public class ModelProperty<T> implements Predicate<T> {
  private final Predicate<T> predicate;

  public ModelProperty(Predicate<T> predicate) {
    this.predicate = predicate;
  }

  public ModelProperty() {
    this(value -> true);
  }

  @Override
  public boolean test(T value) {
    return predicate.test(value);
  }
}
