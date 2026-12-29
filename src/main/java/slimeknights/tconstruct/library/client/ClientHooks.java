package slimeknights.tconstruct.library.client;

import net.minecraft.world.item.crafting.RecipeHolder;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.tconstruct.library.fluid.FluidTankAnimated;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationRecipe;
import net.minecraft.core.BlockPos;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Actions common code needs from the client. The client entrypoint fills them, they do nothing on a dedicated server. */
public class ClientHooks {
  private ClientHooks() {}

  /** Updates the open station screen */
  public static Runnable updateStationScreen = () -> {};
  /** Shows an error in the open station screen */
  public static Consumer<MutableComponent> stationError = message -> {};
  /** Shows a warning in the open station screen */
  public static Consumer<MutableComponent> stationWarning = message -> {};
  /** Updates the recipe in the tinker station at the position */
  public static BiConsumer<BlockPos,ITinkerStationRecipe> updateStationRecipe = (pos, recipe) -> {};
  /** Updates the fluid in a block model */
  public static FluidModelUpdater updateFluidModel = (be, tank, oldAmount, newAmount) -> {};

  /** Receives part of the recipes from the server */
  public static RecipeReceiver receiveRecipes = (first, last, recipes) -> {};

  @FunctionalInterface
  public interface RecipeReceiver {
    void accept(boolean first, boolean last, List<RecipeHolder<?>> recipes);
  }

  @FunctionalInterface
  public interface FluidModelUpdater {
    void update(BlockEntity be, FluidTankAnimated tank, int oldAmount, int newAmount);
  }
}
