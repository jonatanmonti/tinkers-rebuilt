package slimeknights.mantle.command.tags;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Stream;

/** Something with tags. Usually a registry, but some of our managers have them too */
public interface TagSource<T> {
  /** Key used as name in the commands */
  ResourceKey<? extends Registry<T>> key();

  /** Datapack folder containing the tags */
  String folder();

  /** Gets all the tags */
  Stream<TagKey<T>> tagKeys();

  /** Gets the IDs in the tag, null if there is no such tag */
  @Nullable
  List<Identifier> keysInTag(TagKey<T> tag);

  /** Gets the tags having the given value, null if there is no such value */
  @Nullable
  Stream<TagKey<T>> tagsFor(Identifier value);

  /** Gets the IDs of all the values */
  Stream<Identifier> valueKeys();

  /** Gets the IDs in the tag, null if there is no such tag */
  @Nullable
  default List<Identifier> keysInTag(Identifier tag) {
    return keysInTag(TagKey.create(key(), tag));
  }
}
