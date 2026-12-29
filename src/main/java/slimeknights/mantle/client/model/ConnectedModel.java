package slimeknights.mantle.client.model;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Model that changes the texture on each side based on the neighbors with the same block.
 * The textures for a connected side are next to the original, in a folder with its name. Names contain u, d, l and r for the sides that connect.
 */
public class ConnectedModel extends WrapperBlockStateModel {
  /** Connected variants of each sprite, null array element 0 means it does not support connections. Made again on each reload */
  private final Map<TextureAtlasSprite,TextureAtlasSprite[]> variants;

  private ConnectedModel(BlockStateModel model, Map<TextureAtlasSprite,TextureAtlasSprite[]> variants) {
    super(model);
    this.variants = variants;
  }

  /** Makes all matching blocks connect */
  public static void register(Predicate<BlockState> blocks) {
    ModelLoadingPlugin.register(context -> {
      Map<TextureAtlasSprite,TextureAtlasSprite[]> variants = new ConcurrentHashMap<>();
      context.modifyBlockModelAfterBake().register((model, bake) -> blocks.test(bake.state()) ? new ConnectedModel(model, variants) : model);
    });
  }

  /** If true, the pane has a side */
  private static boolean hasSide(BlockState state) {
    return state.getValue(PipeBlock.NORTH) || state.getValue(PipeBlock.EAST) || state.getValue(PipeBlock.SOUTH) || state.getValue(PipeBlock.WEST);
  }

  /** Checks if the two blocks connect */
  private static boolean connects(BlockState state, BlockState neighbor) {
    // both panes must be center only, or neither are center only
    return state.getBlock() == neighbor.getBlock() && (!(state.getBlock() instanceof IronBarsBlock) || hasSide(state) == hasSide(neighbor));
  }

  /** Gets a bit for each side with a connection */
  private static int getConnections(BlockAndTintGetter level, BlockPos pos, BlockState state) {
    int connections = 0;
    for (Direction side : Direction.values()) {
      if (connects(state, level.getBlockState(pos.relative(side)))) {
        connections |= 1 << side.get3DDataValue();
      }
    }
    return connections;
  }

  /** Finds the sprites for each combination of sides */
  private static TextureAtlasSprite[] findVariants(TextureAtlas atlas, TextureAtlasSprite base) {
    TextureAtlasSprite[] sprites = new TextureAtlasSprite[16];
    Identifier name = base.contents().name();
    for (int i = 1; i < 16; i++) {
      String suffix = ((i & 1) != 0 ? "u" : "") + ((i & 2) != 0 ? "d" : "") + ((i & 4) != 0 ? "l" : "") + ((i & 8) != 0 ? "r" : "");
      Identifier variant = name.withSuffix("/" + suffix);
      TextureAtlasSprite sprite = atlas.getSprite(variant);
      sprites[i] = sprite.contents().name().equals(variant) ? sprite : base;
      if (sprites[i] != base) {
        sprites[0] = base;
      }
    }
    return sprites;
  }

  /** Bit for the side that is in the direction from the first vertex to the other one */
  private static int side(MutableQuadView quad, int to, float sign) {
    return 1 << Direction.getApproximateNearest((quad.x(to) - quad.x(0)) * sign, (quad.y(to) - quad.y(0)) * sign, (quad.z(to) - quad.z(0)) * sign).get3DDataValue();
  }

  /** Changes the texture of the quad */
  private boolean transform(MutableQuadView quad, TextureAtlas atlas, int connections) {
    TextureAtlasSprite base = atlas.spriteFinder().find(quad);
    TextureAtlasSprite[] sprites = variants.computeIfAbsent(base, key -> findVariants(atlas, key));
    if (sprites[0] == null) {
      return true;
    }
    // find where the texture points to in the world, that way we do not need to care about rotations of the model
    int right = 0, down = 0, left = 0, up = 0;
    for (int vertex = 1; vertex < 4; vertex += 2) {
      float u = quad.u(vertex) - quad.u(0);
      float v = quad.v(vertex) - quad.v(0);
      if (Math.abs(u) > Math.abs(v)) {
        right = side(quad, vertex, Math.signum(u));
        left = side(quad, vertex, -Math.signum(u));
      } else {
        down = side(quad, vertex, Math.signum(v));
        up = side(quad, vertex, -Math.signum(v));
      }
    }
    int key = ((connections & up) != 0 ? 1 : 0) | ((connections & down) != 0 ? 2 : 0) | ((connections & left) != 0 ? 4 : 0) | ((connections & right) != 0 ? 8 : 0);
    TextureAtlasSprite sprite = sprites[key];
    if (sprite != base) {
      float width = (sprite.getU1() - sprite.getU0()) / (base.getU1() - base.getU0());
      float height = (sprite.getV1() - sprite.getV0()) / (base.getV1() - base.getV0());
      for (int i = 0; i < 4; i++) {
        quad.uv(i, sprite.getU0() + (quad.u(i) - base.getU0()) * width, sprite.getV0() + (quad.v(i) - base.getV0()) * height);
      }
    }
    return true;
  }

  @Override
  public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cullTest) {
    int connections = getConnections(level, pos, state);
    if (connections == 0) {
      super.emitQuads(emitter, level, pos, state, random, cullTest);
      return;
    }
    TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
    emitter.pushTransform(quad -> transform(quad, atlas, connections));
    super.emitQuads(emitter, level, pos, state, random, cullTest);
    emitter.popTransform();
  }

  @Nullable
  @Override
  public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
    Object key = super.createGeometryKey(level, pos, state, random);
    return key == null ? null : new Key(key, getConnections(level, pos, state));
  }

  private record Key(Object parent, int connections) {}
}
