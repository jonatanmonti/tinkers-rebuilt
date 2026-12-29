package slimeknights.tconstruct.library.client.modifiers.model;

import slimeknights.mantle.client.model.util.SpriteLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.record.RecordLoadable;

import javax.annotation.Nullable;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Modifier model that just requires a texture */
public interface SimpleModifierModel extends ModifierModel {
  /** field for small texture */
  LoadableField<Identifier, SimpleModifierModel> TEXTURE_FIELD = ModifierModel.MATERIAL_LOADABLE.nullableField("texture", SimpleModifierModel::small);
  /** field for large texture */
  LoadableField<Identifier, SimpleModifierModel> LARGE_TEXTURE_FIELD = ModifierModel.MATERIAL_LOADABLE.nullableField("texture_large", SimpleModifierModel::large);

  /** Small texture location */
  @Nullable
  Identifier small();
  /** Large texture location */
  @Nullable
  Identifier large();

  @Override
  default void validate(Function<Identifier,TextureAtlasSprite> spriteGetter) {
    Identifier material = small();
    if (material != null) {
      spriteGetter.apply(material);
    }
    material = large();
    if (material != null) {
      spriteGetter.apply(material);
    }
  }

  /** Creates a simple loader */
  static <T extends SimpleModifierModel> RecordLoadable<T> loader(BiFunction<Identifier, Identifier, T> constructor) {
    return RecordLoadable.create(TEXTURE_FIELD, LARGE_TEXTURE_FIELD, constructor);
  }
}
