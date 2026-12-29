package slimeknights.mantle.platform.conditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import slimeknights.mantle.platform.Platform;

import java.util.List;

/** Standard conditions */
public class Conditions {
  private Conditions() {}

  private static final MapCodec<List<ICondition>> VALUES = Codec.lazyInitialized(() -> ICondition.LIST_CODEC).fieldOf("values");

  public record True() implements ICondition {
    public static final MapCodec<True> CODEC = MapCodec.unit(new True());
    @Override
    public boolean test(IContext context) { return true; }
    @Override
    public MapCodec<True> codec() { return CODEC; }
  }

  public record False() implements ICondition {
    public static final MapCodec<False> CODEC = MapCodec.unit(new False());
    @Override
    public boolean test(IContext context) { return false; }
    @Override
    public MapCodec<False> codec() { return CODEC; }
  }

  public record Not(ICondition value) implements ICondition {
    public static final MapCodec<Not> CODEC = Codec.lazyInitialized(() -> ICondition.CODEC).fieldOf("value").xmap(Not::new, Not::value);
    @Override
    public boolean test(IContext context) { return !value.test(context); }
    @Override
    public MapCodec<Not> codec() { return CODEC; }
  }

  public record And(List<ICondition> values) implements ICondition {
    public static final MapCodec<And> CODEC = VALUES.xmap(And::new, And::values);
    @Override
    public boolean test(IContext context) { return values.stream().allMatch(c -> c.test(context)); }
    @Override
    public MapCodec<And> codec() { return CODEC; }
  }

  public record Or(List<ICondition> values) implements ICondition {
    public static final MapCodec<Or> CODEC = VALUES.xmap(Or::new, Or::values);
    @Override
    public boolean test(IContext context) { return values.stream().anyMatch(c -> c.test(context)); }
    @Override
    public MapCodec<Or> codec() { return CODEC; }
  }

  public record ModLoaded(String modid) implements ICondition {
    public static final MapCodec<ModLoaded> CODEC = Codec.STRING.fieldOf("modid").xmap(ModLoaded::new, ModLoaded::modid);
    @Override
    public boolean test(IContext context) { return Platform.isLoaded(modid); }
    @Override
    public MapCodec<ModLoaded> codec() { return CODEC; }
  }

  public record ItemExists(Identifier item) implements ICondition {
    public static final MapCodec<ItemExists> CODEC = Identifier.CODEC.fieldOf("item").xmap(ItemExists::new, ItemExists::item);
    @Override
    public boolean test(IContext context) { return BuiltInRegistries.ITEM.containsKey(item); }
    @Override
    public MapCodec<ItemExists> codec() { return CODEC; }
  }

  public record TagEmpty(TagKey<Item> tag) implements ICondition {
    public static final MapCodec<TagEmpty> CODEC = TagKey.codec(Registries.ITEM).fieldOf("tag").xmap(TagEmpty::new, TagEmpty::tag);
    @Override
    public boolean test(IContext context) { return !context.isTagLoaded(tag); }
    @Override
    public MapCodec<TagEmpty> codec() { return CODEC; }
  }

  /** Registers under the names used by the original data */
  public static void init() {
    LegacyResourceCondition.init();
    register("true", True.CODEC);
    register("false", False.CODEC);
    register("not", Not.CODEC);
    register("and", And.CODEC);
    register("or", Or.CODEC);
    register("mod_loaded", ModLoaded.CODEC);
    register("item_exists", ItemExists.CODEC);
    register("tag_empty", TagEmpty.CODEC);
  }

  private static void register(String name, MapCodec<? extends ICondition> codec) {
    ICondition.register(Identifier.fromNamespaceAndPath("forge", name), codec);
  }
}
