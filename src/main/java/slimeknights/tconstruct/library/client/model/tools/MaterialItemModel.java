package slimeknights.tconstruct.library.client.model.tools;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.client.model.LayeredItemModel;
import slimeknights.mantle.client.model.util.SpriteLayer;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo.TintedSprite;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;

import java.util.List;
import java.util.Optional;

/** Model for an item made of a single material, such as tool parts */
public class MaterialItemModel extends LayeredItemModel {
  private final Identifier texture;
  @Nullable
  private final MaterialVariantId material;

  private MaterialItemModel(BakingContext context, Matrix4fc transformation, Unbaked data) {
    super(context, data.base, new Matrix4f(transformation).translate(data.offsetX / 16, -data.offsetY / 16, 0), null);
    this.texture = data.texture;
    this.material = data.material.map(MaterialVariantId::parse).orElse(null);
  }

  @Override
  protected Object getKey(ItemStack stack) {
    return material != null ? material : IMaterialItem.getMaterialFromStack(stack);
  }

  @Override
  protected void addLayers(ItemStack stack, boolean large, List<SpriteLayer> layers) {
    TintedSprite sprite = MaterialRenderInfoLoader.getMaterialSprite(sprites, texture, (MaterialVariantId)getKey(stack));
    layers.add(new SpriteLayer(sprite.color(), -1, sprite.sprite(), sprite.emissivity()));
  }

  public record Unbaked(Identifier base, Identifier texture, float offsetX, float offsetY, Optional<String> material) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
      Identifier.CODEC.fieldOf("texture").forGetter(Unbaked::texture),
      Codec.FLOAT.optionalFieldOf("offset_x", 0f).forGetter(Unbaked::offsetX),
      Codec.FLOAT.optionalFieldOf("offset_y", 0f).forGetter(Unbaked::offsetY),
      Codec.STRING.optionalFieldOf("material").forGetter(Unbaked::material)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      return new MaterialItemModel(context, transformation, this);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(base);
    }
  }
}
