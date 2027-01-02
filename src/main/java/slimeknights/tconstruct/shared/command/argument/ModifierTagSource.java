package slimeknights.tconstruct.shared.command.argument;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.command.tags.TagSource;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Stream;

/** {@link TagSource} for {@link ModifierManager} */
public enum ModifierTagSource implements TagSource<Modifier> {
  INSTANCE;

  @Override
  public ResourceKey<? extends Registry<Modifier>> key() {
    return ModifierManager.REGISTRY_KEY;
  }

  @Override
  public String folder() {
    return ModifierManager.TAG_FOLDER;
  }

  @Override
  public Stream<TagKey<Modifier>> tagKeys() {
    return ModifierManager.getAllTags().map(Entry::getKey);
  }

  @Nullable
  @Override
  public List<Identifier> keysInTag(TagKey<Modifier> tag) {
    List<Modifier> entries = ModifierManager.getTagOrNull(tag);
    return entries == null ? null : entries.stream().<Identifier>map(Modifier::getId).toList();
  }

  @Nullable
  @Override
  public Stream<TagKey<Modifier>> tagsFor(Identifier value) {
    ModifierId id = new ModifierId(value);
    return ModifierManager.INSTANCE.contains(id) ? ModifierManager.getTagKeys(id) : null;
  }

  @Override
  public Stream<Identifier> valueKeys() {
    return ModifierManager.INSTANCE.getAllValues().map(Modifier::getId);
  }
}
