package slimeknights.tconstruct.plugin.jei.modifiers;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import slimeknights.mantle.plugin.jei.SimpleIngredientRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import slimeknights.mantle.platform.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import slimeknights.tconstruct.library.client.modifiers.ModifierIconManager;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Special modifier ingredient renderer used for ingredients in the bookmark menu */
public enum ModifierBookmarkIngredientRenderer implements SimpleIngredientRenderer<ModifierEntry> {
  INSTANCE;

  private static final String WRAPPER_KEY = "jei.tconstruct.modifier_ingredient";

  @Override
  public void render(GuiGraphicsExtractor graphics, @Nullable ModifierEntry entry) {
    render(graphics, entry, 0, 0);
  }

  @Override
  public void render(GuiGraphicsExtractor graphics, @Nullable ModifierEntry entry, int posX, int posY) {
    if (entry != null) {
      ModifierIconManager.renderIcon(new GuiGraphics(graphics), entry.getModifier(), posX, posY, 100, 16);
    }
  }

  @Override
  public List<Component> getTooltip(ModifierEntry entry, TooltipFlag flag) {
    List<Component> list = new ArrayList<>();
    // not using the main method as that applies color
    list.add(Component.translatable(WRAPPER_KEY, Component.translatable(entry.getModifier().getTranslationKey())));
    list.addAll(entry.getModifier().getDescriptionList());
    if (flag.isAdvanced()) {
      list.add((Component.literal(entry.getId().toString())).withStyle(ChatFormatting.DARK_GRAY));
    }
    return list;
  }

}
