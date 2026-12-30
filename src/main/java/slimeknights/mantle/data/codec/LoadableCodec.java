package slimeknights.mantle.data.codec;

import net.minecraft.core.HolderGetter;
import java.util.List;
import java.util.Collection;
import net.minecraft.tags.TagKey;
import net.minecraft.core.Holder;
import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import net.minecraft.resources.RegistryOps;
import slimeknights.mantle.platform.conditions.ICondition.IContext;
import slimeknights.mantle.data.loadable.Loadable;
import slimeknights.mantle.data.loadable.SimpleJsonDeserializer;
import slimeknights.mantle.data.loadable.SimpleJsonSerializer;
import slimeknights.mantle.data.loadable.field.ContextKey;
import slimeknights.mantle.util.typed.TypedMap;
import slimeknights.mantle.util.typed.TypedMapBuilder;

import java.util.function.Consumer;

/**
 * Implementation of a codec using a loadable.
 * Note this will be inefficient comparatively when using dynamic ops other than {@link com.mojang.serialization.JsonOps}.
 * Consider just writing a codec directly if that is needed.
 * @see slimeknights.mantle.data.loadable.common.CodecLoadable
 */
public record LoadableCodec<T>(SimpleJsonDeserializer<? extends T> deserializer, SimpleJsonSerializer<? super T> serializer, Consumer<TypedMapBuilder> context) implements JsonCodec<T> {
  public LoadableCodec(Loadable<T> loadable, Consumer<TypedMapBuilder> context) {
    this(loadable, loadable, context);
  }

  public LoadableCodec(Loadable<T> loadable) {
    this(loadable, TypedMapBuilder.EMPTY_CONSUMER);
  }

  /** Shared logic with {@link LoadableMapCodec} to prepare context from ops */
  public static <O> TypedMapBuilder prepareContext(DynamicOps<O> ops) {
    TypedMapBuilder builder = TypedMap.builder();
    if (ops instanceof RegistryOps<?> registryOps) {
      builder.put(ContextKey.REGISTRY_LOOKUP, registryOps.getterProvider);
      builder.put(ContextKey.CONDITION_CONTEXT, new OpsContext(registryOps.getterProvider));
    }
    return builder;
  }

  /** Creates the context for this method */
  private TypedMap createContext(DynamicOps<?> ops) {
    TypedMapBuilder builder = prepareContext(ops);
    this.context.accept(builder);
    return builder.build();
  }

  @Override
  public T deserialize(JsonElement element, DynamicOps<?> ops) {
    return deserializer.convert(element, "codec", createContext(ops));
  }

  @Override
  public JsonElement serialize(T object, DynamicOps<?> ops) {
    return serializer.serialize(object, createContext(ops));
  }

  /** Tags of the registries being loaded */
  private record OpsContext(HolderGetter.Provider lookup) implements IContext {
    @Override
    public <R> Collection<Holder<R>> getTag(TagKey<R> key) {
      return lookup.lookup(key.registry()).flatMap(getter -> getter.get(key)).map(set -> (Collection<Holder<R>>) set.stream().toList()).orElse(List.of());
    }
  }
}
