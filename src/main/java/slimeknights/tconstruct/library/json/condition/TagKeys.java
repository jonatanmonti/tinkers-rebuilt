package slimeknights.tconstruct.library.json.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.List;

/** Helpers to read tags of any registry */
class TagKeys {
  private TagKeys() {}

  static final MapCodec<ResourceKey<Registry<Object>>> REGISTRY = Identifier.CODEC.<ResourceKey<Registry<Object>>>xmap(ResourceKey::createRegistryKey, ResourceKey::identifier).fieldOf("registry");
  static final Codec<List<Identifier>> NAMES = Identifier.CODEC.listOf(1, Integer.MAX_VALUE);

  @SuppressWarnings("unchecked")
  static ResourceKey<Registry<Object>> registry(TagKey<?> key) {
    return (ResourceKey<Registry<Object>>) (ResourceKey<?>) key.registry();
  }

  static List<Identifier> names(List<? extends TagKey<?>> tags) {
    return tags.stream().map(TagKey::location).toList();
  }

  static List<TagKey<Object>> tags(ResourceKey<Registry<Object>> registry, List<Identifier> names) {
    return names.stream().map(name -> TagKey.create(registry, name)).toList();
  }
}
