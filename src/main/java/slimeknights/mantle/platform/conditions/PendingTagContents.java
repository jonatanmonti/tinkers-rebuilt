package slimeknights.mantle.platform.conditions;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Contents of the tags being loaded. While recipes load the game knows which tags exist, but does not fill them until the end */
public class PendingTagContents {
  private static final Map<ResourceKey<? extends Registry<?>>,Map<?,? extends Collection<?>>> CONTENTS = new ConcurrentHashMap<>();

  private PendingTagContents() {}

  /** Called when the tags of a registry are read */
  public static <T> void set(ResourceKey<? extends Registry<?>> registry, Map<TagKey<T>,? extends Collection<Holder<T>>> tags) {
    CONTENTS.put(registry, tags);
  }

  /** Gets the values in a tag, empty if missing */
  @SuppressWarnings("unchecked")
  public static <T> Collection<Holder<T>> get(HolderGetter.Provider lookup, TagKey<T> key) {
    Optional<HolderSet.Named<T>> set = lookup.lookup(key.registry()).flatMap(info -> info.get(key));
    if (set.isEmpty()) {
      return List.of();
    }
    Map<?,? extends Collection<?>> pending = CONTENTS.get(key.registry());
    if (pending != null) {
      Collection<?> values = pending.get(key);
      return values == null ? List.of() : (Collection<Holder<T>>)values;
    }
    return set.get().isBound() ? set.get().stream().toList() : List.of();
  }
}
