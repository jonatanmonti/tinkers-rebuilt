package slimeknights.tconstruct.library.recipe.ingredient;

import slimeknights.mantle.network.codec.StreamableCodec;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.common.TinkerTags;
import lombok.RequiredArgsConstructor;
import lombok.AccessLevel;
import slimeknights.mantle.data.loadable.Loadables;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.util.RegistryHelper;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.platform.legacy.IngredientLoadable;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.TConstruct;
import slimeknights.mantle.platform.legacy.AbstractIngredient;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.codec.LoadableMapCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.mojang.serialization.MapCodec;
/** Ingredient that only matches tools with a specific hook */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public class ToolHookIngredient extends AbstractIngredient {
  public static final Identifier ID = TConstruct.getResource("tool_hook");
  public static final RecordLoadable<ToolHookIngredient> LOADER = RecordLoadable.create(
    Loadables.ITEM_TAG.defaultField("tag", TinkerTags.Items.MODIFIABLE, true, i -> i.tag),
    ToolHooks.LOADER.requiredField("hook", i -> i.hook),
    ToolHookIngredient::new);
  public static final IngredientType<ToolHookIngredient> TYPE = new IngredientType<>(new LoadableMapCodec<>(LOADER), new StreamableCodec<>(LOADER));

  private final TagKey<Item> tag;
  private final ModuleHook<?> hook;

  /** Creates a new instance from a tag */
  public static Ingredient of(TagKey<Item> tag, ModuleHook<?> hook) {
    return new ToolHookIngredient(tag, hook).toVanilla();
  }

  /** Creates a new instance from the modifiable tag */
  public static Ingredient of(ModuleHook<?> hook) {
    return of(TinkerTags.Items.MODIFIABLE, hook);
  }

  @Override
  public boolean test(ItemStack stack) {
    return stack.is(tag) && stack.getItem() instanceof IModifiable modifiable && modifiable.getToolDefinition().getData().getHooks().hasHook(hook);
  }

  @Override
  public boolean isSimple() {
    return true;
  }

  @Override
  protected Stream<ItemStack> findItems() {
    return RegistryHelper.getTagValueStream(BuiltInRegistries.ITEM, tag).map(ItemStack::new).filter(this::test);
  }

  @Override
  public IngredientType<?> getType() {
    return TYPE;
  }
}
