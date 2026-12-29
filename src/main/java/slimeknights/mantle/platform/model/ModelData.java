package slimeknights.mantle.platform.model;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/** Immutable data passed from a block entity to its model, sent through the Fabric render data */
public final class ModelData {
  public static final ModelData EMPTY = new ModelData(Map.of());
  private final Map<ModelProperty<?>,Object> values;

  private ModelData(Map<ModelProperty<?>,Object> values) {
    this.values = values;
  }

  public boolean has(ModelProperty<?> property) {
    return values.containsKey(property);
  }

  @SuppressWarnings("unchecked")
  @Nullable
  public <T> T get(ModelProperty<T> property) {
    return (T) values.get(property);
  }

  public Builder derive() {
    Builder builder = new Builder();
    builder.values.putAll(values);
    return builder;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private final Map<ModelProperty<?>,Object> values = new IdentityHashMap<>();

    public <T> Builder with(ModelProperty<T> property, T value) {
      if (!property.test(value)) {
        throw new IllegalArgumentException("Value " + value + " is not valid for the property");
      }
      values.put(property, value);
      return this;
    }

    public ModelData build() {
      return new ModelData(new IdentityHashMap<>(values));
    }
  }
}
