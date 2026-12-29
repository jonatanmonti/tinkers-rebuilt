package slimeknights.tconstruct.library.client.modifiers;

import slimeknights.mantle.client.model.util.SpriteLayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.client.modifiers.model.SimpleModifierModel;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.IModDataView;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Modifier model that copies dye from a key.
 * TODO 1.21: move to {@link slimeknights.tconstruct.library.modifiers.modules}
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public class DyedModifierModel implements SimpleModifierModel {
  public static final RecordLoadable<DyedModifierModel> LOADER = SimpleModifierModel.loader(DyedModifierModel::new);

  /** Textures to show */
  @Nullable
  private final Identifier small;
  @Nullable
  private final Identifier large;

  @Override
  public RecordLoadable<? extends DyedModifierModel> getLoader() {
    return LOADER;
  }

  @Nullable
  @Override
  public Object getCacheKey(IToolStackView tool, ModifierEntry entry) {
    ModifierId modifier = entry.getId();
    IModDataView data = tool.getPersistentData();
    int color = -1;
    if (data.contains(modifier, Tag.TAG_INT)) {
      color = data.getInt(modifier);
    }
    return new CacheKey(modifier, color);
  }

  @Override
  public void addQuads(IToolStackView tool, ModifierEntry modifier, Function<Identifier,TextureAtlasSprite> spriteGetter, boolean isLarge, int startTintIndex, Consumer<SpriteLayer> quadConsumer) {
    Identifier texture = isLarge ? large : small;
    if (texture != null) {
      IModDataView data = tool.getPersistentData();
      Identifier key = modifier.getId();
      if (data.contains(key, Tag.TAG_INT)) {
        quadConsumer.accept(new SpriteLayer(0xFF000000 | data.getInt(key), -1, spriteGetter.apply(texture), 0));
      }
    }
  }

  /** Data class to cache a colored texture */
  private record CacheKey(ModifierId modifier, int color) {}
}
