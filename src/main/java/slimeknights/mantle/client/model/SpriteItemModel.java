package slimeknights.mantle.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import slimeknights.mantle.client.model.util.SpriteLayer;

import java.util.List;

/** Fixed list of layers, unlike vanilla each can glow or have a color */
public class SpriteItemModel extends LayeredItemModel {
  private final List<Layer> layers;

  private SpriteItemModel(BakingContext context, Identifier base, Matrix4fc transformation, List<Layer> layers) {
    super(context, base, transformation, null);
    this.layers = layers;
  }

  @Override
  protected Object getKey(ItemStack stack) {
    return this;
  }

  @Override
  protected void addLayers(ItemStack stack, boolean large, List<SpriteLayer> layers) {
    for (Layer layer : this.layers) {
      TextureAtlasSprite sprite = sprites.apply(layer.texture);
      layers.add(new SpriteLayer(layer.color, -1, sprite, layer.luminosity));
    }
  }

  public record Layer(Identifier texture, int color, int luminosity) {
    private static final Codec<Layer> CODEC = RecordCodecBuilder.create(inst -> inst.group(
      Identifier.CODEC.fieldOf("texture").forGetter(Layer::texture),
      Codec.INT.optionalFieldOf("color", -1).forGetter(Layer::color),
      Codec.intRange(0, 15).optionalFieldOf("luminosity", 0).forGetter(Layer::luminosity)
    ).apply(inst, Layer::new));
  }

  public record Unbaked(Identifier base, List<Layer> layers) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
      Layer.CODEC.listOf().fieldOf("layers").forGetter(Unbaked::layers)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      return new SpriteItemModel(context, base, transformation, layers);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(base);
    }
  }
}
