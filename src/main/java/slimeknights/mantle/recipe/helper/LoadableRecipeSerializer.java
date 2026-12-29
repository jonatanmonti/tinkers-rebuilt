package slimeknights.mantle.recipe.helper;

import java.util.IdentityHashMap;
import java.util.Collections;
import java.util.Map;
import javax.annotation.Nullable;
import java.util.concurrent.atomic.AtomicReference;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import slimeknights.mantle.data.codec.LoadableMapCodec;
import slimeknights.mantle.data.loadable.field.ContextKey;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.primitive.StringLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.network.codec.StreamableCodec;
import slimeknights.mantle.util.typed.TypedMapBuilder;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Recipe serializer instance using loadables. Use {@link ContextKey#ID} to get the recipe ID.
 * @param <T>  Recipe type
 */
public class LoadableRecipeSerializer {
  /** Context key to use if you want the recipe serializer passed into your recipe */
  public static final ContextKey<RecipeSerializer<?>> SERIALIZER = new ContextKey<>("serializer");
  /** Context key to use if you want the recipe type passed into your recipe, requires {@link #of(RecordLoadable, Supplier)} for your serializer. */
  public static final ContextKey<RecipeType<?>> TYPE = new ContextKey<>("type");
  /** Field for a group key in a recipe (common requirement) */
  public static final LoadableField<String,Recipe<?>> RECIPE_GROUP = StringLoadable.DEFAULT.defaultField("group", "", Recipe::group);

  /** Recipe types of the serializers created with one */
  private static final Map<RecipeSerializer<?>,Supplier<? extends RecipeType<?>>> TYPES = Collections.synchronizedMap(new IdentityHashMap<>());

  private LoadableRecipeSerializer() {}

  /** Gets the recipe type for a serializer created with {@link #of(RecordLoadable, Supplier)} */
  @SuppressWarnings("rawtypes")
  public static RecipeType typeOf(RecipeSerializer<?> serializer) {
    Supplier<? extends RecipeType<?>> type = TYPES.get(serializer);
    if (type == null) {
      throw new IllegalArgumentException("Serializer has no type: " + BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer));
    }
    return type.get();
  }

  /** Creates a serializer for the given loadable */
  public static <T extends Recipe<?>> RecipeSerializer<T> of(RecordLoadable<T> loadable) {
    return create(loadable, null);
  }

  /** Creates a serializer for the given loadable, passing the recipe type in the context */
  public static <T extends R, R extends Recipe<?>> RecipeSerializer<T> of(RecordLoadable<T> loadable, Supplier<? extends RecipeType<R>> type) {
    return create(loadable, type);
  }

  private static <T extends Recipe<?>> RecipeSerializer<T> create(RecordLoadable<T> loadable, @Nullable Supplier<? extends RecipeType<?>> type) {
    // the serializer is a record holding the codecs, but the codecs need the serializer for context
    AtomicReference<RecipeSerializer<T>> self = new AtomicReference<>();
    Consumer<TypedMapBuilder> context = builder -> {
      RecipeSerializer<T> serializer = self.get();
      builder.put(SERIALIZER, serializer);
      Identifier recipe = RecipeIdContext.get();
      if (recipe != null) {
        builder.put(ContextKey.ID, recipe);
      }
      Identifier id = BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer);
      builder.put(ContextKey.DEBUG, id != null ? "Recipe " + recipe + " of type " + id : "Recipe of unregistered serializer " + serializer);
      if (type != null) {
        builder.put(TYPE, type.get());
      }
    };
    self.set(new RecipeSerializer<>(new LoadableMapCodec<>(loadable, context), receiving(new StreamableCodec<>(loadable, context))));
    if (type != null) {
      TYPES.put(self.get(), type);
    }
    return self.get();
  }

  /** Marks the recipes read from the network, as in a local world they are copies */
  private static <T> StreamCodec<RegistryFriendlyByteBuf,T> receiving(StreamCodec<RegistryFriendlyByteBuf,T> codec) {
    return StreamCodec.of(codec, buffer -> {
      RecipeIdContext.setReceiving(true);
      try {
        return codec.decode(buffer);
      } finally {
        RecipeIdContext.setReceiving(false);
      }
    });
  }
}
