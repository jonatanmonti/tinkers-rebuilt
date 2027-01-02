package slimeknights.tconstruct.library.client.model.block;

import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.client.FluidDisplay;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.FluidTank;
import slimeknights.tconstruct.smeltery.item.TankItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tank item that shows the fluid it has inside, scaled to the amount */
public class TankItemModel implements ItemModel {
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

  /** Everything that changes the look of the fluid */
  private record Key(Fluid fluid, int color, int amount) {}
  private record Baked(ItemQuads quads, Vector3fc[] extents, Material.Baked particle, boolean animated) {}

  private final ItemModel model;
  private final ModelRenderProperties properties;
  private final Matrix4fc transformation;
  private final Unbaked data;
  private final Map<Key,Baked> cache = new HashMap<>();

  private TankItemModel(ItemModel model, ModelRenderProperties properties, Matrix4fc transformation, Unbaked data) {
    this.model = model;
    this.properties = properties;
    this.transformation = transformation;
    this.data = data;
  }

  @Override
  public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
    model.update(output, stack, resolver, context, level, owner, seed);
    if (!stack.hasTag()) {
      return;
    }
    FluidTank tank = TankItem.getTank(stack, 1);
    if (tank.isEmpty() || tank.getCapacity() <= 0) {
      return;
    }
    FluidStack fluid = tank.getFluid();
    int amount = Math.clamp((long)fluid.getAmount() * data.increments / tank.getCapacity(), 1, data.increments);
    Key key = new Key(fluid.getFluid(), FluidDisplay.getColor(fluid), amount);
    Baked baked = cache.get(key);
    if (baked == null) {
      if (cache.size() > 1000) {
        cache.clear();
      }
      baked = bake(fluid, amount);
      cache.put(key, baked);
    }
    output.appendModelIdentityElement(this);
    output.appendModelIdentityElement(key);
    if (baked.animated) {
      output.setAnimated();
    }
    ItemStackRenderState.LayerRenderState layer = output.newLayer();
    layer.tintLayers().add(key.color);
    Vector3fc[] extents = baked.extents;
    layer.setExtents(() -> extents);
    layer.setLocalTransform(transformation);
    properties.applyToLayer(layer, context);
    layer.setParticleMaterial(baked.particle);
    layer.setQuads(baked.quads);
  }

  private Baked bake(FluidStack fluid, int amount) {
    TextureAtlasSprite sprite = FluidDisplay.getStillSprite(fluid);
    Vector3f from = new Vector3f(data.from);
    Vector3f to = new Vector3f(data.to);
    float height = amount * (to.y - from.y) / data.increments;
    // gas goes on the top
    if (fluid.getFluid().getFluidType().isLighterThanAir()) {
      from.y = to.y - height;
    } else {
      to.y = from.y + height;
    }
    Material.Baked material = new Material.Baked(sprite, false);
    BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(material, sprite.transparency(), 0, null, fluid.getFluid().getFluidType().getLightLevel(fluid));
    List<BakedQuad> quads = new ArrayList<>();
    for (Direction side : Direction.values()) {
      quads.add(FaceBakery.bakeQuad(INTERNER, from, to, getUVs(from, to, side), Quadrant.R0, info, side, BlockModelRotation.IDENTITY, null));
    }
    return new Baked(ItemQuads.split(quads), CuboidItemModelWrapper.computeExtents(quads), material, sprite.contents().isAnimated());
  }

  /** Part of the texture for a side, from the position in the block */
  private static CuboidFace.UVs getUVs(Vector3f from, Vector3f to, Direction side) {
    return switch (side) {
      case DOWN -> new CuboidFace.UVs(from.x, 16 - to.z, to.x, 16 - from.z);
      case UP -> new CuboidFace.UVs(from.x, from.z, to.x, to.z);
      case NORTH -> new CuboidFace.UVs(16 - to.x, 16 - to.y, 16 - from.x, 16 - from.y);
      case SOUTH -> new CuboidFace.UVs(from.x, 16 - to.y, to.x, 16 - from.y);
      case WEST -> new CuboidFace.UVs(from.z, 16 - to.y, to.z, 16 - from.y);
      case EAST -> new CuboidFace.UVs(16 - to.z, 16 - to.y, 16 - from.z, 16 - from.y);
    };
  }

  /**
   * @param model       Model of the tank
   * @param base        Block model with the display properties
   * @param from        Fluid start
   * @param to          Fluid end when full
   * @param increments  Number of different heights for the fluid
   */
  public record Unbaked(ItemModel.Unbaked model, Identifier base, Vector3fc from, Vector3fc to, int increments) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      ItemModels.CODEC.fieldOf("model").forGetter(Unbaked::model),
      Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
      ExtraCodecs.VECTOR3F.fieldOf("from").forGetter(Unbaked::from),
      ExtraCodecs.VECTOR3F.fieldOf("to").forGetter(Unbaked::to),
      ExtraCodecs.POSITIVE_INT.fieldOf("increments").forGetter(Unbaked::increments)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      ModelBaker baker = context.blockModelBaker();
      ResolvedModel resolved = baker.getModel(base);
      return new TankItemModel(model.bake(context, transformation), ModelRenderProperties.fromResolvedModel(baker, resolved, resolved.getTopTextureSlots()), transformation, this);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      model.resolveDependencies(resolver);
      resolver.markDependency(base);
    }
  }
}
