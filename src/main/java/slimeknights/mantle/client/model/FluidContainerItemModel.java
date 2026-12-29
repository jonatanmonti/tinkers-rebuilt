package slimeknights.mantle.client.model;

import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import slimeknights.mantle.client.FluidDisplay;
import slimeknights.mantle.client.model.util.SpriteLayer;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.legacy.FluidUtil;

import java.util.List;
import java.util.Optional;

/** Item with a fluid inside, drawn using a sprite as a mask */
public class FluidContainerItemModel extends LayeredItemModel {
  private final Unbaked data;

  private FluidContainerItemModel(BakingContext context, Matrix4fc transformation, Unbaked data) {
    super(context, data.base, transformation, null);
    this.data = data;
  }

  private FluidStack getFluid(ItemStack stack) {
    return FluidUtil.getFluidContained(stack).orElseGet(() -> data.defaultFluid.flatMap(BuiltInRegistries.FLUID::getOptional).map(fluid -> new FluidStack(fluid, 1000)).orElse(FluidStack.EMPTY));
  }

  @Override
  protected Object getKey(ItemStack stack) {
    FluidStack fluid = getFluid(stack);
    return fluid.isEmpty() ? this : List.of(fluid.getFluid(), FluidDisplay.getColor(fluid));
  }

  @Override
  protected void addLayers(ItemStack stack, boolean large, List<SpriteLayer> layers) {
    data.container.ifPresent(id -> layers.add(new SpriteLayer(-1, -1, sprites.apply(id), 0)));
    FluidStack fluid = getFluid(stack);
    if (!fluid.isEmpty()) {
      data.fluid.ifPresent(id -> {
        TextureAtlasSprite mask = sprites.apply(id);
        if (!isMissing(mask)) {
          layers.add(new SpriteLayer(FluidDisplay.getColor(fluid), -1, FluidDisplay.getStillSprite(fluid), data.fluidLight ? fluid.getFluid().getFluidType().getLightLevel(fluid) : 0, mask));
        }
      });
    }
    data.cover.ifPresent(id -> layers.add(new SpriteLayer(-1, -1, sprites.apply(id), 0)));
  }

  public record Unbaked(Identifier base, Optional<Identifier> container, Optional<Identifier> fluid, Optional<Identifier> cover, boolean fluidLight, Optional<Identifier> defaultFluid) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
      Identifier.CODEC.optionalFieldOf("container").forGetter(Unbaked::container),
      Identifier.CODEC.optionalFieldOf("fluid").forGetter(Unbaked::fluid),
      Identifier.CODEC.optionalFieldOf("cover").forGetter(Unbaked::cover),
      Codec.BOOL.optionalFieldOf("fluid_light", true).forGetter(Unbaked::fluidLight),
      Identifier.CODEC.optionalFieldOf("default_fluid").forGetter(Unbaked::defaultFluid)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      return new FluidContainerItemModel(context, transformation, this);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(base);
    }
  }
}
