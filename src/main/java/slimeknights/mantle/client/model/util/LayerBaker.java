package slimeknights.mantle.client.model.util;

import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import com.mojang.math.Quadrant;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Creates the quads for item layers after the models are baked, needed as the sprites depend on the stack */
public class LayerBaker {
  private record Key(TextureAtlasSprite sprite, int tintIndex, int emissivity, @Nullable TextureAtlasSprite mask) {}

  private static final ModelBaker.Interner INTERNER = new ModelBaker.Interner() {
    @Override
    public Vector3fc vector(Vector3fc vector) {
      return vector;
    }

    @Override
    public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo material) {
      return material;
    }
  };

  private final Map<Key,List<BakedQuad>> cache = new ConcurrentHashMap<>();

  /** Gets the quads for the given layer, with the tint index set to the passed index */
  public List<BakedQuad> getQuads(SpriteLayer layer, int tintIndex) {
    return cache.computeIfAbsent(new Key(layer.sprite(), tintIndex, layer.emissivity(), layer.mask()), LayerBaker::bake);
  }

  private static List<BakedQuad> bake(Key key) {
    BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(new Material.Baked(key.sprite, false), key.sprite.transparency(), key.tintIndex, null, key.emissivity);
    QuadCollection.Builder builder = new QuadCollection.Builder();
    if (key.mask != null) {
      bakeMask(builder, info, key.mask.contents());
    } else {
      ItemModelGenerator.bakeExtrudedSprite(builder, INTERNER, BlockModelRotation.IDENTITY, info, 0);
    }
    return builder.build().getAll();
  }

  /** Creates a quad on the front and back for each row of pixels in the mask */
  private static void bakeMask(QuadCollection.Builder builder, BakedQuad.MaterialInfo info, SpriteContents mask) {
    float xScale = 16f / mask.width();
    float yScale = 16f / mask.height();
    for (int y = 0; y < mask.height(); y++) {
      int start = -1;
      for (int x = 0; x <= mask.width(); x++) {
        boolean opaque = x < mask.width() && !mask.isTransparent(0, x, y);
        if (opaque && start == -1) {
          start = x;
        } else if (!opaque && start != -1) {
          float x0 = start * xScale;
          float x1 = x * xScale;
          float v0 = y * yScale;
          float v1 = (y + 1) * yScale;
          // slightly larger than the item so it draws over it
          Vector3f from = new Vector3f(x0, 16 - v1, 7.498f);
          Vector3f to = new Vector3f(x1, 16 - v0, 8.502f);
          builder.addUnculledFace(FaceBakery.bakeQuad(INTERNER, from, to, new CuboidFace.UVs(x0, v0, x1, v1), Quadrant.R0, info, Direction.SOUTH, BlockModelRotation.IDENTITY, null));
          builder.addUnculledFace(FaceBakery.bakeQuad(INTERNER, from, to, new CuboidFace.UVs(x1, v0, x0, v1), Quadrant.R0, info, Direction.NORTH, BlockModelRotation.IDENTITY, null));
          start = -1;
        }
      }
    }
  }
}
