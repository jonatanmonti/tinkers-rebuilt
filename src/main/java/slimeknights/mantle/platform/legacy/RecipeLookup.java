package slimeknights.mantle.platform.legacy;

import slimeknights.mantle.platform.Platform;
import net.minecraft.server.MinecraftServer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Recipe queries that work in both sides, returning the recipes instead of their holders */
public interface RecipeLookup {
  /** Lookup without recipes, used in the client before they are synced */
  RecipeLookup EMPTY = new RecipeLookup() {
    @Override
    public <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> holders(RecipeType<T> type) {
      return List.of();
    }

    @Override
    public Optional<RecipeHolder<?>> holder(ResourceKey<Recipe<?>> key) {
      return Optional.empty();
    }

    @Override
    public Collection<RecipeHolder<?>> getRecipes() {
      return List.of();
    }
  };

  /** Gets the recipes for the given level */
  static RecipeLookup of(Level level) {
    if (level instanceof ServerLevel server) {
      return of(server.recipeAccess());
    }
    // in a local world the server is in this game, so nothing is sent
    MinecraftServer server = Platform.getServer();
    return server != null ? of(server.getRecipeManager()) : ClientHolder.recipes;
  }

  /** Wraps a recipe manager */
  static RecipeLookup of(RecipeManager manager) {
    return new RecipeLookup() {
      @Override
      public <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> holders(RecipeType<T> type) {
        return manager.getAllOfType(type);
      }

      @Override
      public Optional<RecipeHolder<?>> holder(ResourceKey<Recipe<?>> key) {
        return manager.byKey(key);
      }

      @Override
      public Collection<RecipeHolder<?>> getRecipes() {
        return manager.getRecipes();
      }
    };
  }

  /** Creates a lookup with a copy of the recipes, used for those received from the server */
  static RecipeLookup of(Collection<RecipeHolder<?>> list) {
    Map<ResourceKey<Recipe<?>>,RecipeHolder<?>> recipes = new LinkedHashMap<>();
    Map<RecipeType<?>,List<RecipeHolder<?>>> byType = new HashMap<>();
    for (RecipeHolder<?> holder : list) {
      recipes.put(holder.id(), holder);
      byType.computeIfAbsent(holder.value().getType(), type -> new ArrayList<>()).add(holder);
    }
    return new RecipeLookup() {
      @SuppressWarnings({"unchecked", "rawtypes"})
      @Override
      public <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> holders(RecipeType<T> type) {
        return (List)byType.getOrDefault(type, List.of());
      }

      @Override
      public Optional<RecipeHolder<?>> holder(ResourceKey<Recipe<?>> key) {
        return Optional.ofNullable(recipes.get(key));
      }

      @Override
      public Collection<RecipeHolder<?>> getRecipes() {
        return recipes.values();
      }
    };
  }

  /** Sets the recipes received from the server */
  static void setClientRecipes(RecipeLookup recipes) {
    ClientHolder.recipes = recipes;
  }

  <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> holders(RecipeType<T> type);

  Optional<RecipeHolder<?>> holder(ResourceKey<Recipe<?>> key);

  Collection<RecipeHolder<?>> getRecipes();

  default Optional<Recipe<?>> byKey(Identifier id) {
    return holder(ResourceKey.create(Registries.RECIPE, id)).map(RecipeHolder::value);
  }

  private <I extends RecipeInput, T extends Recipe<I>> Stream<T> matching(RecipeType<T> type, I input, Level level) {
    // do not check if the input is empty as vanilla does, some of our recipes only have fluids
    return holders(type).stream().map(RecipeHolder::value).filter(recipe -> recipe.matches(input, level));
  }

  default <I extends RecipeInput, T extends Recipe<I>> Optional<T> getRecipeFor(RecipeType<T> type, I input, Level level) {
    return matching(type, input, level).findFirst();
  }

  /** Gets all recipes matching the input. The list can be changed by the caller, the smeltery removes the alloys that no longer match */
  default <I extends RecipeInput, T extends Recipe<I>> List<T> getRecipesFor(RecipeType<T> type, I input, Level level) {
    return matching(type, input, level).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
  }

  default <I extends RecipeInput, T extends Recipe<I>> List<T> getAllRecipesFor(RecipeType<T> type) {
    return holders(type).stream().map(RecipeHolder::value).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
  }

  /** Mutable holder for the client recipes */
  class ClientHolder {
    private static volatile RecipeLookup recipes = EMPTY;
    private ClientHolder() {}
  }
}
