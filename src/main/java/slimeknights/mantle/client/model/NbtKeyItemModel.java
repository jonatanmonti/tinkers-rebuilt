package slimeknights.mantle.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import slimeknights.mantle.client.model.util.SpriteLayer;

import java.util.List;
import java.util.Map;

/** Item whose sprite depends on a string in its data */
public class NbtKeyItemModel extends LayeredItemModel {
  private final Unbaked data;

  private NbtKeyItemModel(BakingContext context, Matrix4fc transformation, Unbaked data) {
    super(context, data.base, transformation, null);
    this.data = data;
  }

  @Override
  protected Object getKey(ItemStack stack) {
    CompoundTag tag = stack.getTag();
    return tag == null ? "" : tag.getStringOr(data.key, "");
  }

  @Override
  protected void addLayers(ItemStack stack, boolean large, List<SpriteLayer> layers) {
    Identifier texture = data.textures.get((String)getKey(stack));
    layers.add(new SpriteLayer(-1, -1, sprites.apply(texture == null ? data.fallback : texture), 0));
  }

  public record Unbaked(Identifier base, String key, Identifier fallback, Map<String,Identifier> textures) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
      Codec.STRING.fieldOf("key").forGetter(Unbaked::key),
      Identifier.CODEC.fieldOf("fallback").forGetter(Unbaked::fallback),
      Codec.unboundedMap(Codec.STRING, Identifier.CODEC).optionalFieldOf("textures", Map.of()).forGetter(Unbaked::textures)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      return new NbtKeyItemModel(context, transformation, this);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(base);
    }
  }
}
