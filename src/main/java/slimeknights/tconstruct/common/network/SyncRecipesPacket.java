package slimeknights.tconstruct.common.network;

import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import slimeknights.mantle.network.codec.MantleStreamCodecs;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.event.OnDatapackSyncEvent;
import slimeknights.mantle.platform.legacy.IThreadsafePacket;
import slimeknights.mantle.platform.network.IPayloadContext;
import slimeknights.mantle.util.JsonHelper;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.ClientHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends the recipes of the mod to the client, as the game only keeps them in the server and our tables and lookups use them on both sides.
 * They are sent in several packets as there are too many for a single one.
 */
public class SyncRecipesPacket implements IThreadsafePacket {
  private static final int PACKET_SIZE = 200;

  private final boolean first;
  private final boolean last;
  private final List<RecipeHolder<?>> recipes;

  private SyncRecipesPacket(boolean first, boolean last, List<RecipeHolder<?>> recipes) {
    this.first = first;
    this.last = last;
    this.recipes = recipes;
  }

  public SyncRecipesPacket(RegistryFriendlyByteBuf buffer) {
    this.first = buffer.readBoolean();
    this.last = buffer.readBoolean();
    int size = buffer.readVarInt();
    this.recipes = new ArrayList<>(Math.min(size, PACKET_SIZE));
    for (int i = 0; i < size; i++) {
      recipes.add(MantleStreamCodecs.RECIPE.decode(buffer));
    }
  }

  @Override
  public void encode(RegistryFriendlyByteBuf buffer) {
    buffer.writeBoolean(first);
    buffer.writeBoolean(last);
    buffer.writeVarInt(recipes.size());
    for (RecipeHolder<?> recipe : recipes) {
      MantleStreamCodecs.RECIPE.encode(buffer, recipe);
    }
  }

  @Override
  public void handleThreadsafe(IPayloadContext context) {
    ClientHooks.receiveRecipes.accept(first, last, recipes);
  }

  /** If true, the client needs the recipe: those with our logic, and the vanilla ones shown in our books */
  public static boolean shouldSync(RecipeHolder<?> recipe) {
    if (recipe.id().identifier().getNamespace().equals(TConstruct.MOD_ID) && (recipe.value() instanceof CraftingRecipe || recipe.value() instanceof AbstractCookingRecipe)) {
      return true;
    }
    String namespace = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.value().getSerializer()).getNamespace();
    return namespace.equals(TConstruct.MOD_ID) || namespace.equals(Mantle.modId);
  }

  /** Called when datapacks are sent to a player */
  public static void sync(OnDatapackSyncEvent event) {
    MinecraftServer server = Platform.getServer();
    if (server == null) {
      return;
    }
    List<RecipeHolder<?>> all = new ArrayList<>();
    for (RecipeHolder<?> recipe : server.getRecipeManager().getRecipes()) {
      if (shouldSync(recipe)) {
        all.add(recipe);
      }
    }
    int start = 0;
    do {
      int end = Math.min(start + PACKET_SIZE, all.size());
      JsonHelper.syncPackets(event, TinkerNetwork.getInstance(), new SyncRecipesPacket(start == 0, end == all.size(), List.copyOf(all.subList(start, end))));
      start = end;
    } while (start < all.size());
  }
}
