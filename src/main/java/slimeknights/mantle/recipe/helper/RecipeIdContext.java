package slimeknights.mantle.recipe.helper;

import slimeknights.mantle.platform.Platform;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import javax.annotation.Nullable;

/** Keeps the ID of the recipe being parsed in this thread, as the game no longer passes it to the serializer */
public class RecipeIdContext {
  private static final ThreadLocal<Identifier> CURRENT = new ThreadLocal<>();
  private static final ThreadLocal<Boolean> RECEIVING = new ThreadLocal<>();

  /** Logic to run right before the recipes of a datapack start parsing */
  private static final List<Runnable> BEFORE_LOAD = new CopyOnWriteArrayList<>();

  private RecipeIdContext() {}

  /** Adds logic to run right before the recipes of a datapack start parsing */
  public static void beforeLoad(Runnable runnable) {
    BEFORE_LOAD.add(runnable);
  }

  /** Called when the recipes of a datapack start parsing */
  public static void startLoad() {
    BEFORE_LOAD.forEach(Runnable::run);
  }

  /** Sets the current ID, ignores keys from other registries */
  public static void set(@Nullable ResourceKey<?> key) {
    if (key == null) {
      CURRENT.remove();
    } else if (key.isFor(Registries.RECIPE)) {
      CURRENT.set(key.identifier());
    }
  }

  /** Marks if this thread is creating recipes received from the server */
  public static void setReceiving(boolean receiving) {
    if (receiving) {
      RECEIVING.set(true);
    } else {
      RECEIVING.remove();
    }
  }

  /** If true, the recipe being created is a copy of one from the server running in this game */
  public static boolean isCopy() {
    return RECEIVING.get() != null && Platform.getServer() != null;
  }

  @Nullable
  public static Identifier get() {
    return CURRENT.get();
  }
}
