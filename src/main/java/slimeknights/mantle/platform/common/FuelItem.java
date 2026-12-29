package slimeknights.mantle.platform.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nullable;

/** Item which works as furnace fuel, added to the fuel list on load */
public interface FuelItem {
  int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType);
}
