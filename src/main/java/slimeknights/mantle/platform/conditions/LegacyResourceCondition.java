package slimeknights.mantle.platform.conditions;

import net.minecraft.core.HolderGetter;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.Holder;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.Mantle;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;

/** Lets vanilla resources such as recipes use our conditions. All of them must match */
public record LegacyResourceCondition(List<ICondition> values) implements ResourceCondition {
  public static final MapCodec<LegacyResourceCondition> CODEC = ICondition.LIST_CODEC.fieldOf("values").xmap(LegacyResourceCondition::new, LegacyResourceCondition::values);
  public static final ResourceConditionType<LegacyResourceCondition> TYPE = ResourceConditionType.create(Mantle.getResource("conditions"), CODEC);

  public static void init() {
    ResourceConditions.register(TYPE);
  }

  @Override
  public ResourceConditionType<?> getType() {
    return TYPE;
  }

  @Override
  public boolean test(@Nullable HolderGetter.Provider lookup) {
    ICondition.IContext context = lookup == null ? ICondition.IContext.EMPTY : new ICondition.IContext() {
      @Override
      public <T> Collection<Holder<T>> getTag(TagKey<T> key) {
        return PendingTagContents.get(lookup, key);
      }
    };
    for (ICondition condition : values) {
      if (!condition.test(context)) {
        return false;
      }
    }
    return true;
  }
}
