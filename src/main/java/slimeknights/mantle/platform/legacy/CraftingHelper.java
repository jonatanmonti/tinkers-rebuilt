package slimeknights.mantle.platform.legacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.platform.conditions.ICondition;
import slimeknights.mantle.platform.conditions.ICondition.IContext;
import slimeknights.mantle.platform.crafting.IngredientType;
import slimeknights.mantle.platform.registries.PlatformRegistries;

/** Conditions, ingredients and stacks in JSON */
public class CraftingHelper {
  private CraftingHelper() {}

  /** Registers an ingredient type */
  public static void register(Identifier id, IngredientType<?> type) {
    Registry.register(PlatformRegistries.INGREDIENT_TYPES, id, type);
  }

  /** Registers a condition */
  public static void register(Identifier id, MapCodec<? extends ICondition> codec) {
    ICondition.register(id, codec);
  }

  public static JsonObject serialize(ICondition condition) {
    return ICondition.CODEC.encodeStart(JsonOps.INSTANCE, condition).getOrThrow(JsonSyntaxException::new).getAsJsonObject();
  }

  public static ICondition getCondition(JsonObject json) {
    return ICondition.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(JsonSyntaxException::new);
  }

  /** Returns true if all conditions pass */
  public static boolean processConditions(JsonObject json, String key, IContext context) {
    if (json.has(key)) {
      for (JsonElement element : GsonHelper.getAsJsonArray(json, key)) {
        if (!getCondition(GsonHelper.convertToJsonObject(element, key)).test(context)) {
          return false;
        }
      }
    }
    return true;
  }

  /** Reads a stack, with either components or a tag */
  public static ItemStack getItemStack(JsonObject json, boolean readNBT) {
    ItemStack stack = new ItemStack(Loadables.ITEM.getIfPresent(json, json.has("id") ? "id" : "item"), GsonHelper.getAsInt(json, "count", 1));
    if (readNBT && json.has("components")) {
      Provider registries = SafeClientAccess.getRegistryAccess();
      stack.applyComponents(net.minecraft.core.component.DataComponentPatch.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), json.get("components")).getOrThrow(JsonSyntaxException::new));
    }
    if (readNBT && json.has("nbt")) {
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(getNBT(json.get("nbt"))));
    }
    return stack;
  }

  /** Reads a tag from either an object or a string */
  public static CompoundTag getNBT(JsonElement element) {
    try {
      return TagParser.parseCompoundFully(element.isJsonObject() ? element.toString() : GsonHelper.convertToString(element, "nbt"));
    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
      throw new JsonSyntaxException("Invalid NBT", e);
    }
  }
}
