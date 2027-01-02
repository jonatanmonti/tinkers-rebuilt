package slimeknights.tconstruct.library.client.model.block;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.platform.model.ModelData;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo.TintedSprite;
import slimeknights.tconstruct.library.client.model.ModelProperties;

import java.util.function.Predicate;

/** Block model that changes the texture of some faces using the data of the block entity */
public class RetexturedBlockModel extends WrapperBlockStateModel {
  /** If true, breaking the block shows the changed texture */
  private final boolean particle;

  private RetexturedBlockModel(BlockStateModel model, boolean particle) {
    super(model);
    this.particle = particle;
  }

  /** Makes all matching blocks change textures */
  public static void register(Predicate<BlockState> blocks, Predicate<BlockState> particle) {
    ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register((model, bake) ->
      blocks.test(bake.state()) ? new RetexturedBlockModel(model, particle.test(bake.state())) : model));
  }

  @Nullable
  private static Retexture getRetexture(BlockAndTintGetter level, BlockPos pos) {
    if (level.getBlockEntityRenderData(pos) instanceof ModelData data) {
      return Retexture.of(data.get(RetexturedHelper.BLOCK_PROPERTY), data.get(ModelProperties.MATERIAL), data.get(ModelProperties.FLUID_STACK));
    }
    return null;
  }

  private static boolean transform(MutableQuadView quad, @Nullable Retexture retexture) {
    int mark = quad.tintIndex();
    if (!Retexture.isMark(mark)) {
      return true;
    }
    quad.tintIndex(-1);
    if (retexture == null) {
      return true;
    }
    TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
    TextureAtlasSprite base = atlas.spriteFinder().find(quad);
    TintedSprite found = retexture.getSprite(mark, base);
    if (found != null) {
      for (int i = 0; i < 4; i++) {
        quad.uv(i, Retexture.moveU(quad.u(i), base, found.sprite()), Retexture.moveV(quad.v(i), base, found.sprite()));
        if (found.color() != -1) {
          quad.color(i, found.color());
        }
        if (found.emissivity() > 0) {
          quad.lightmap(i, found.emissivity() << 4 | found.emissivity() << 20);
        }
      }
    }
    return true;
  }

  @Override
  public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cullTest) {
    Retexture retexture = getRetexture(level, pos);
    emitter.pushTransform(quad -> transform(quad, retexture));
    super.emitQuads(emitter, level, pos, state, random, cullTest);
    emitter.popTransform();
  }

  @Nullable
  @Override
  public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
    Object key = super.createGeometryKey(level, pos, state, random);
    return key == null ? null : new Key(key, getRetexture(level, pos));
  }

  @Override
  public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
    Material.Baked material = super.particleMaterial(level, pos, state);
    if (particle) {
      Retexture retexture = getRetexture(level, pos);
      if (retexture != null) {
        TintedSprite found = retexture.getSprite(Retexture.MATERIAL, material.sprite());
        if (found != null) {
          return new Material.Baked(found.sprite(), false);
        }
      }
    }
    return material;
  }

  private record Key(Object parent, @Nullable Retexture retexture) {}
}
