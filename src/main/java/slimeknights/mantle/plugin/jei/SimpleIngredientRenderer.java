package slimeknights.mantle.plugin.jei;

import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Ingredient renderer whose tooltip only needs the flag, as the method JEI requires is not the same in each game version */
public interface SimpleIngredientRenderer<T> extends IIngredientRenderer<T> {
  /** Gets the tooltip for the ingredient */
  List<Component> getTooltip(T ingredient, TooltipFlag flag);

  @Override
  default List<Component> getTooltip(T ingredient, Item.TooltipContext context, @Nullable Player player, TooltipFlag flag) {
    return getTooltip(ingredient, flag);
  }
}
