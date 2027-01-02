package slimeknights.tconstruct.shared.command.argument;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.command.tags.TagSource;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialManager;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Stream;

/** {@link TagSource} for {@link MaterialManager} */
public record MaterialTagSource(MaterialManager manager) implements TagSource<IMaterial> {
  @Override
  public ResourceKey<? extends Registry<IMaterial>> key() {
    return MaterialManager.REGISTRY_KEY;
  }

  @Override
  public String folder() {
    return MaterialManager.TAG_FOLDER;
  }

  @Override
  public Stream<TagKey<IMaterial>> tagKeys() {
    return manager.getAllTags().map(Entry::getKey);
  }

  @Nullable
  @Override
  public List<Identifier> keysInTag(TagKey<IMaterial> tag) {
    List<IMaterial> entries = manager.getTagOrNull(tag);
    return entries == null ? null : entries.stream().<Identifier>map(IMaterial::getIdentifier).toList();
  }

  @Nullable
  @Override
  public Stream<TagKey<IMaterial>> tagsFor(Identifier value) {
    MaterialId id = new MaterialId(value);
    return manager.getMaterial(id).isPresent() ? manager.getTagKeys(id) : null;
  }

  @Override
  public Stream<Identifier> valueKeys() {
    return manager.getAllMaterials().stream().map(IMaterial::getIdentifier);
  }
}
