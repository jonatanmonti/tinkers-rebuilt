package slimeknights.mantle.command.tags;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Stream;

/** Tags of a registry */
public record RegistryTagSource<T>(Registry<T> registry) implements TagSource<T> {
  @Override
  public ResourceKey<? extends Registry<T>> key() {
    return registry.key();
  }

  @Override
  public String folder() {
    return Registries.tagsDirPath(key());
  }

  @Override
  public Stream<TagKey<T>> tagKeys() {
    return registry.getTags().map(HolderSet.Named::key);
  }

  @Nullable
  @Override
  public List<Identifier> keysInTag(TagKey<T> tag) {
    return registry.get(tag).map(set -> set.stream().filter(Holder::isBound).map(holder -> registry.getKey(holder.value())).toList()).orElse(null);
  }

  @Nullable
  @Override
  public Stream<TagKey<T>> tagsFor(Identifier value) {
    // prevents the registries with a default from returning it
    return registry.containsKey(value) ? registry.get(value).stream().flatMap(Holder::tags) : null;
  }

  @Override
  public Stream<Identifier> valueKeys() {
    return registry.keySet().stream();
  }
}
