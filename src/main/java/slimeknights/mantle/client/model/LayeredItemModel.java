package slimeknights.mantle.client.model;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.client.model.util.LayerBaker;
import slimeknights.mantle.client.model.util.SpriteLayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** Item model made of sprites chosen from the stack */
public abstract class LayeredItemModel implements ItemModel {
  /** Layers that go in the same render layer, along with their colors */
  private record Group(ItemQuads quads, int[] colors, boolean animated, Supplier<Vector3fc[]> extents) {}
  /** Everything needed to draw a stack */
  private record Baked(Object key, List<Group> groups, TextureAtlasSprite particle) {}
  private record CacheKey(Object key, boolean large) {}

  private final ModelRenderProperties properties;
  private final Matrix4fc transformation;
  private final Matrix4fc largeTransformation;
  private final LayerBaker baker = new LayerBaker();
  private final Map<CacheKey,Baked> cache = new HashMap<>();
  /** Gets sprites by name, returning the missing sprite if there is none */
  protected final Function<Identifier,TextureAtlasSprite> sprites;

  protected LayeredItemModel(BakingContext context, Identifier base, Matrix4fc transformation, @Nullable Matrix4fc large) {
    ModelBaker modelBaker = context.blockModelBaker();
    ResolvedModel resolved = modelBaker.getModel(base);
    this.properties = ModelRenderProperties.fromResolvedModel(modelBaker, resolved, resolved.getTopTextureSlots());
    this.transformation = transformation;
    this.largeTransformation = large == null ? transformation : new Matrix4f(transformation).mul(large);
    TextureAtlasSprite missing = modelBaker.materials().get(new Material(MissingTextureAtlasSprite.getLocation()), () -> "missing").sprite();
    this.sprites = id -> {
      Material.Baked material = modelBaker.materials().bake(new Material(id));
      return material == null ? missing : material.sprite();
    };
  }

  /** If true, uses the large layers in the given context */
  protected boolean isLarge(ItemDisplayContext context) {
    return false;
  }

  /** Gets something that identifies the look of the stack */
  protected abstract Object getKey(ItemStack stack);

  /** Adds all layers from bottom to top */
  protected abstract void addLayers(ItemStack stack, boolean large, List<SpriteLayer> layers);

  @Override
  public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
    boolean large = isLarge(context);
    CacheKey key = new CacheKey(getKey(stack), large);
    Baked baked = cache.get(key);
    if (baked == null) {
      // most stacks in a world look alike, no need for something smarter than starting again
      if (cache.size() > 1000) {
        cache.clear();
      }
      List<SpriteLayer> layers = new ArrayList<>();
      addLayers(stack, large, layers);
      baked = bake(key, layers);
      cache.put(key, baked);
    }
    output.appendModelIdentityElement(this);
    output.appendModelIdentityElement(key);
    boolean foil = stack.hasFoil();
    if (foil) {
      output.setAnimated();
      output.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
    }
    for (Group group : baked.groups) {
      ItemStackRenderState.LayerRenderState layer = output.newLayer();
      if (foil) {
        layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
      }
      for (int color : group.colors) {
        layer.tintLayers().add(color);
      }
      layer.setExtents(group.extents);
      layer.setLocalTransform(large ? largeTransformation : transformation);
      properties.applyToLayer(layer, context);
      layer.setParticleMaterial(new Material.Baked(baked.particle, false));
      layer.setQuads(group.quads);
      if (group.animated) {
        output.setAnimated();
      }
    }
  }

  private Baked bake(Object key, List<SpriteLayer> layers) {
    List<Group> groups = new ArrayList<>();
    int i = 0;
    while (i < layers.size()) {
      // all quads in a render layer must be from the same atlas
      Identifier atlas = layers.get(i).sprite().atlasLocation();
      List<BakedQuad> quads = new ArrayList<>();
      List<Integer> colors = new ArrayList<>();
      boolean animated = false;
      for (; i < layers.size() && layers.get(i).sprite().atlasLocation().equals(atlas); i++) {
        SpriteLayer layer = layers.get(i);
        quads.addAll(baker.getQuads(layer, colors.size()));
        colors.add(layer.color());
        animated |= layer.sprite().contents().isAnimated();
      }
      Vector3fc[] extents = CuboidItemModelWrapper.computeExtents(quads);
      groups.add(new Group(ItemQuads.split(quads), colors.stream().mapToInt(Integer::intValue).toArray(), animated, () -> extents));
    }
    TextureAtlasSprite particle = layers.isEmpty() ? sprites.apply(MissingTextureAtlasSprite.getLocation()) : layers.getFirst().sprite();
    return new Baked(key, groups, particle);
  }

  /** Checks if the sprite is the missing sprite */
  protected static boolean isMissing(TextureAtlasSprite sprite) {
    return MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name());
  }
}
