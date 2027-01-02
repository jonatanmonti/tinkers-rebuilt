package slimeknights.mantle.plugin.jei;

import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Ingredient renderer whose tooltip only needs the flag, as the method JEI requires is not the same in each game version */
public interface SimpleIngredientRenderer<T> extends IIngredientRenderer<T> {
  /** Gets the tooltip for the ingredient */
  @Override
  List<Component> getTooltip(T ingredient, TooltipFlag flag);
}
