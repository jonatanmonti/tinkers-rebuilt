package slimeknights.mantle.platform.conditions;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

import java.util.Collection;
import java.util.List;

/** Condition for a JSON object to load. Used inside our own JSON, vanilla resources go through the Fabric API conditions. */
public interface ICondition {
  BiMap<Identifier,MapCodec<? extends ICondition>> REGISTRY = HashBiMap.create();
  Codec<MapCodec<? extends ICondition>> TYPE_CODEC = Identifier.CODEC.comapFlatMap(id -> {
    MapCodec<? extends ICondition> codec = REGISTRY.get(id);
    return codec == null ? DataResult.error(() -> "Unknown condition " + id) : DataResult.success(codec);
  }, codec -> REGISTRY.inverse().get(codec));
  Codec<ICondition> CODEC = TYPE_CODEC.dispatch("type", ICondition::codec, codec -> codec);
  Codec<List<ICondition>> LIST_CODEC = CODEC.listOf();

  static void register(Identifier id, MapCodec<? extends ICondition> codec) {
    REGISTRY.put(id, codec);
  }

  boolean test(IContext context);

  MapCodec<? extends ICondition> codec();

  /** Provides tags to conditions */
  interface IContext {
    /** Treats all tags as empty */
    IContext EMPTY = new IContext() {
      @Override
      public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
        return List.of();
      }
    };
    /** Throws when a tag is requested, for places where tags are not available */
    IContext TAGS_INVALID = new IContext() {
      @Override
      public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
        throw new UnsupportedOperationException("Usage of tag-based conditions is not permitted in this context!");
      }
    };

    <T> Collection<Holder<T>> getTag(TagKey<T> key);

    default <T> boolean isTagLoaded(TagKey<T> key) {
      return !getTag(key).isEmpty();
    }
  }
}
