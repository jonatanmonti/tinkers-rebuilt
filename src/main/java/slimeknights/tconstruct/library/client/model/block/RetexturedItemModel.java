package slimeknights.tconstruct.library.client.model.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo.TintedSprite;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Item model that changes the texture of some faces using the block or material in the stack */
public class RetexturedItemModel implements ItemModel {
  private record Baked(ItemQuads quads, int[] colors) {}

  private final List<BakedQuad> quads;
  private final Vector3fc[] extents;
  private final ModelRenderProperties properties;
  private final Matrix4fc transformation;
  private final Map<Object,Baked> cache = new HashMap<>();

  private RetexturedItemModel(List<BakedQuad> quads, ModelRenderProperties properties, Matrix4fc transformation) {
    this.quads = quads;
    this.extents = CuboidItemModelWrapper.computeExtents(quads);
    this.properties = properties;
    this.transformation = transformation;
  }

  @Override
  public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
    MaterialVariantId material = stack.hasTag() ? IMaterialItem.getMaterialFromStack(stack) : null;
    Retexture retexture = Retexture.of(RetexturedHelper.getTexture(stack), IMaterial.UNKNOWN_ID.equals(material) ? null : material, null);
    Object key = retexture == null ? "" : retexture;
    Baked baked = cache.get(key);
    if (baked == null) {
      if (cache.size() > 1000) {
        cache.clear();
      }
      baked = bake(retexture);
      cache.put(key, baked);
    }
    output.appendModelIdentityElement(this);
    output.appendModelIdentityElement(key);
    ItemStackRenderState.LayerRenderState layer = output.newLayer();
    for (int color : baked.colors) {
      layer.tintLayers().add(color);
    }
    layer.setExtents(() -> extents);
    layer.setLocalTransform(transformation);
    properties.applyToLayer(layer, context);
    layer.setQuads(baked.quads);
  }

  private Baked bake(@Nullable Retexture retexture) {
    List<BakedQuad> result = new ArrayList<>(quads.size());
    List<Integer> colors = new ArrayList<>();
    for (BakedQuad quad : quads) {
      BakedQuad.MaterialInfo info = quad.materialInfo();
      if (!Retexture.isMark(info.tintIndex())) {
        result.add(quad);
        continue;
      }
      TextureAtlasSprite base = info.sprite();
      TintedSprite found = retexture == null ? null : retexture.getSprite(info.tintIndex(), base);
      TextureAtlasSprite sprite = found == null ? base : found.sprite();
      int tint = -1;
      if (found != null && found.color() != -1) {
        tint = colors.indexOf(found.color());
        if (tint == -1) {
          tint = colors.size();
          colors.add(found.color());
        }
      }
      int light = Math.max(info.lightEmission(), found == null ? 0 : found.emissivity());
      result.add(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
        move(quad.packedUV0(), base, sprite), move(quad.packedUV1(), base, sprite), move(quad.packedUV2(), base, sprite), move(quad.packedUV3(), base, sprite),
        quad.direction(), BakedQuad.MaterialInfo.of(new Material.Baked(sprite, false), sprite.transparency(), tint, info.shadeDirectionOverride(), light)));
    }
    return new Baked(ItemQuads.split(result), colors.stream().mapToInt(Integer::intValue).toArray());
  }

  private static long move(long uv, TextureAtlasSprite from, TextureAtlasSprite to) {
    return from == to ? uv : UVPair.pack(Retexture.moveU(UVPair.unpackU(uv), from, to), Retexture.moveV(UVPair.unpackV(uv), from, to));
  }

  /** @param model  Block or item model to change */
  public record Unbaked(Identifier model) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      ModelBaker baker = context.blockModelBaker();
      ResolvedModel resolved = baker.getModel(model);
      TextureSlots textures = resolved.getTopTextureSlots();
      List<BakedQuad> quads = resolved.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY).getAll();
      return new RetexturedItemModel(quads, ModelRenderProperties.fromResolvedModel(baker, resolved, textures), transformation);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(model);
    }
  }
}
