package slimeknights.tconstruct.plugin.jei.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.platform.legacy.RecipeLookup;

import java.util.IdentityHashMap;
import java.util.Map;

/** Recipes no longer know their ID, so this keeps them for those we show directly */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeIds {
  private static volatile Map<Object,Identifier> ids = Map.of();

  /** Updates the IDs, called each time JEI starts */
  public static void load(RecipeLookup recipes) {
    Map<Object,Identifier> newIds = new IdentityHashMap<>();
    for (RecipeHolder<?> holder : recipes.getRecipes()) {
      newIds.put(holder.value(), holder.id().identifier());
    }
    ids = newIds;
  }

  /** Gets the ID for the recipe, or null if it is not from a datapack */
  @Nullable
  public static Identifier get(Object recipe) {
    return ids.get(recipe);
  }
}
