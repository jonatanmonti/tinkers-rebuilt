package slimeknights.mantle.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Chooses a model from numeric properties. The last case with all properties at or over the requested values wins */
public class OverridesItemModel implements ItemModel {
  /** Property of a stack */
  @FunctionalInterface
  public interface Property {
    float get(ItemStack stack, @Nullable LivingEntity entity);
  }

  /** Properties usable by the models */
  public static final Map<Identifier,Property> PROPERTIES = new HashMap<>();

  private record Case(Map<Identifier,Float> predicate, ItemModel model) {}

  private final List<Case> cases;
  private final ItemModel fallback;

  private OverridesItemModel(List<Case> cases, ItemModel fallback) {
    this.cases = cases;
    this.fallback = fallback;
  }

  @Override
  public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
    output.appendModelIdentityElement(this);
    find(stack, owner == null ? null : owner.asLivingEntity()).update(output, stack, resolver, context, level, owner, seed);
  }

  private ItemModel find(ItemStack stack, @Nullable LivingEntity entity) {
    Map<Identifier,Float> values = new HashMap<>();
    for (int i = cases.size() - 1; i >= 0; i--) {
      Case option = cases.get(i);
      boolean matches = true;
      for (Map.Entry<Identifier,Float> entry : option.predicate.entrySet()) {
        Property property = PROPERTIES.get(entry.getKey());
        if (property == null || values.computeIfAbsent(entry.getKey(), id -> property.get(stack, entity)) < entry.getValue()) {
          matches = false;
          break;
        }
      }
      if (matches) {
        return option.model;
      }
    }
    return fallback;
  }

  public record UnbakedCase(Map<Identifier,Float> predicate, ItemModel.Unbaked model) {
    private static final Codec<UnbakedCase> CODEC = RecordCodecBuilder.create(inst -> inst.group(
      Codec.unboundedMap(Identifier.CODEC, Codec.FLOAT).fieldOf("predicate").forGetter(UnbakedCase::predicate),
      ItemModels.CODEC.fieldOf("model").forGetter(UnbakedCase::model)
    ).apply(inst, UnbakedCase::new));
  }

  public record Unbaked(List<UnbakedCase> cases, ItemModel.Unbaked fallback) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      UnbakedCase.CODEC.listOf().fieldOf("cases").forGetter(Unbaked::cases),
      ItemModels.CODEC.fieldOf("fallback").forGetter(Unbaked::fallback)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      return new OverridesItemModel(cases.stream().map(option -> new Case(option.predicate, option.model.bake(context, transformation))).toList(), fallback.bake(context, transformation));
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      cases.forEach(option -> option.model.resolveDependencies(resolver));
      fallback.resolveDependencies(resolver);
    }
  }
}
