package slimeknights.mantle.data.gson;

import slimeknights.mantle.platform.data.ContextReloadListener;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import slimeknights.mantle.data.loadable.Loadable;

import java.lang.reflect.Type;

/** Lets Gson use a loadable */
public record LoadableSerializer<T>(Loadable<T> loadable) implements JsonSerializer<T>, JsonDeserializer<T> {
  @Override
  public T deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
    return loadable.convert(json, type.getTypeName(), ContextReloadListener.contextBuilder().build());
  }

  @Override
  public JsonElement serialize(T object, Type type, JsonSerializationContext context) {
    return loadable.serialize(object);
  }
}
