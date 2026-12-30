package slimeknights.tconstruct.library.json.condition;

import net.minecraft.world.level.storage.loot.ValidationContext;
import javax.annotation.Nullable;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.MapCodec;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.mantle.platform.conditions.ICondition;
import slimeknights.mantle.util.JsonHelper;
import slimeknights.mantle.util.RegistryHelper;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.shared.TinkerCommons;

/** @deprecated use {@link slimeknights.mantle.recipe.condition.TagFilledCondition} */
@Deprecated(forRemoval = true)
@RequiredArgsConstructor
public class TagNotEmptyCondition<T> implements LootItemCondition, ICondition {
  public static final Identifier NAME = TConstruct.getResource("tag_not_empty");
  public static final MapCodec<TagNotEmptyCondition<?>> CODEC = createCodec();
  /** Codec for loot conditions, must be a different instance */
  public static final MapCodec<TagNotEmptyCondition<?>> LOOT_CODEC = createCodec();

  private static MapCodec<TagNotEmptyCondition<?>> createCodec() {
    return RecordCodecBuilder.mapCodec(instance -> instance.group(
      TagKeys.REGISTRY.forGetter(c -> TagKeys.registry(c.tag)),
      Identifier.CODEC.fieldOf("tag").forGetter(c -> c.tag.location())
    ).apply(instance, (registry, tag) -> new TagNotEmptyCondition<>(TagKey.create(registry, tag))));
  }
  private final TagKey<T> tag;

  @Override
  public MapCodec<TagNotEmptyCondition<?>> codec() {
    return CODEC;
  }

  @Override
  public boolean test(IContext context) {
    return !context.getTag(tag).isEmpty();
  }

  @Override
  public boolean test(LootContext context) {
    Registry<T> registry = RegistryHelper.getRegistry(tag.registry());
    return registry != null && registry.getTagOrEmpty(tag).iterator().hasNext();
  }

  @Nullable
  @Override
  public Boolean constantValue(ConstantConditionEvaluationContext context) {
    return null;
  }

  @Override
  public void validate(ValidationContext context) {}
}
