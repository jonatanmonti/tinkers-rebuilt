package slimeknights.mantle.client.model.util;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jspecify.annotations.Nullable;

/**
 * A sprite drawn as a flat item layer
 * @param color       Color of the layer, ignored if there is a tint index
 * @param tintIndex   Index of the color asked to the model, -1 for none
 * @param sprite      Sprite to draw
 * @param emissivity  Light emitted by the layer, from 0 to 15
 * @param mask        If set, only the pixels of this sprite are drawn, used for fluids
 */
public record SpriteLayer(int color, int tintIndex, TextureAtlasSprite sprite, int emissivity, @Nullable TextureAtlasSprite mask) {
  public SpriteLayer(int color, int tintIndex, TextureAtlasSprite sprite, int emissivity) {
    this(color, tintIndex, sprite, emissivity, null);
  }
}
