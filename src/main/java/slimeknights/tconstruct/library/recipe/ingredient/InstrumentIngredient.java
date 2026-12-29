package slimeknights.tconstruct.library.recipe.ingredient;

import slimeknights.mantle.network.codec.StreamableCodec;
import slimeknights.mantle.client.SafeClientAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.InstrumentComponent;
import javax.annotation.Nullable;
import slimeknights.tconstruct.library.json.TinkerLoadables;
import slimeknights.mantle.data.loadable.Loadable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Instrument;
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
/** Ingredient matching an {@link net.minecraft.world.item.InstrumentItem} with a particular instrument. */
public class InstrumentIngredient extends AbstractIngredient {
  public static final Identifier ID = TConstruct.getResource("instrument");
  private static final Loadable<ResourceKey<Instrument>> INSTRUMENT_KEY = Loadables.resourceKey(Registries.INSTRUMENT);
  public static final RecordLoadable<InstrumentIngredient> LOADER = RecordLoadable.create(
    Loadables.ITEM.requiredField("item", i -> i.item),
    INSTRUMENT_KEY.nullableField("instrument", i -> i.instrument),
    TinkerLoadables.INSTRUMENT_TAGS.nullableField("ignore", i -> i.ignore),
    InstrumentIngredient::new);
  public static final IngredientType<InstrumentIngredient> TYPE = new IngredientType<>(new LoadableMapCodec<>(LOADER), new StreamableCodec<>(LOADER));

  private final Item item;
  /** Instrument to match, only used if ignore is null */
  @Nullable
  private final ResourceKey<Instrument> instrument;
  /** Tag to ignore, only used if instrument is null */
  @Nullable
  private final TagKey<Instrument> ignore;

  protected InstrumentIngredient(Item item, @Nullable ResourceKey<Instrument> instrument, @Nullable TagKey<Instrument> ignore) {
    if ((instrument == null) == (ignore == null)) {
      throw new IllegalArgumentException("Invalid InstrumentIngredient: must set exactly one of 'instrument' or 'ignore'");
    }
    this.item = item;
    this.instrument = instrument;
    this.ignore = ignore;
  }

  /** Creates an ingredient matching an item with the given instrument */
  public static Ingredient of(ItemLike item, ResourceKey<Instrument> instrument) {
    return new InstrumentIngredient(item.asItem(), instrument, null).toVanilla();
  }

  /** Creates an ingredient matching an item without the given instrument tag */
  public static Ingredient of(ItemLike item, TagKey<Instrument> ignore) {
    return new InstrumentIngredient(item.asItem(), null, ignore).toVanilla();
  }

  @Override
  public boolean isSimple() {
    return false;
  }

  @Override
  public boolean test(ItemStack stack) {
    if (!stack.is(item)) {
      return false;
    }
    InstrumentComponent component = stack.get(DataComponents.INSTRUMENT);
    if (component != null) {
      return this.instrument != null ? component.instrument().is(this.instrument) : !component.instrument().is(ignore);
    }
    // if no instrument, its fine as long as we don't have a specific instrument
    return this.instrument == null;
  }

  @Override
  protected Stream<ItemStack> findItems() {
    ItemStack stack = new ItemStack(item);
    if (instrument != null) {
      SafeClientAccess.getRegistryAccess().lookup(Registries.INSTRUMENT).flatMap(registry -> registry.get(instrument))
                      .ifPresent(holder -> stack.set(DataComponents.INSTRUMENT, new InstrumentComponent(holder)));
    }
    return Stream.of(stack);
  }

  @Override
  public IngredientType<?> getType() {
    return TYPE;
  }
}
