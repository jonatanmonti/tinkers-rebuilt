package slimeknights.mantle.platform.legacy;

import net.minecraft.core.HolderLookup;
import java.util.List;

/** Recipe which displays as several */
public interface IMultiRecipe<T> {
  List<T> getRecipes(HolderLookup.Provider access);
}
