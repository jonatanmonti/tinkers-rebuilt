package slimeknights.tconstruct.plugin.jei.modifiers;

import slimeknights.mantle.plugin.jei.SimpleIngredientRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import slimeknights.mantle.platform.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.TooltipFlag;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.SlotType.SlotCount;
import slimeknights.tconstruct.tools.TinkerModifiers;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/** Renderer for modifier slot types */
public enum SlotIngredientRenderer implements SimpleIngredientRenderer<SlotCount> {
  /** Shows a slot in the ingredients view */
  INGREDIENT {
    @Override
    public List<Component> getTooltip(SlotCount slots, TooltipFlag tooltipFlag) {
      SlotType type = slots.type();
      return appendId(type, Component.translatable(KEY_INGREDIENT, type.getDisplayName()), tooltipFlag);
    }
  },
  /** Shows a slot as an input. Tooltip will discuss required slots. */
  INPUT {
    @Override
    public List<Component> getTooltip(@Nullable SlotCount slots, TooltipFlag tooltipFlag) {
      if (slots != null) {
        int count = slots.count();
        if (count > 0) {
          Component text;
          SlotType type = slots.type();
          if (count == 1) {
            text = Component.translatable(KEY_SLOT, type.getDisplayName());
          } else {
            text = Component.translatable(KEY_SLOTS, count, type.getDisplayName());
          }
          return appendId(type, text, tooltipFlag);
        }
      }
      return TEXT_FREE;
    }
  },
  /** Shows a slot as an output. Tooltip will discuss gained slots. */
  OUTPUT {
    @Override
    public List<Component> getTooltip(SlotCount slots, TooltipFlag tooltipFlag) {
      SlotType type = slots.type();
      return appendId(type, type.format(slots.count()), tooltipFlag);
    }
  };

  /** Key for a slot count of 1 */
  private static final String KEY_SLOT = TConstruct.makeTranslationKey("jei", "modifiers.slot");
  /** Key for a slot count of 2+ */
  private static final String KEY_SLOTS = TConstruct.makeTranslationKey("jei", "modifiers.slots");
  /** Key for slotless */
  public static final List<Component> TEXT_FREE = List.of(TConstruct.makeTranslation("jei", "modifiers.free"));
  /** Key for the ingredient list tooltip */
  private static final String KEY_INGREDIENT = TConstruct.makeTranslationKey("jei", "modifier_slot.ingredient");
  /** Key for the slot ID advanced tooltip */
  private static final String KEY_ID = TConstruct.makeTranslationKey("jei", "modifier_slot.id");

  /** Gets the texture for the slot type, addons may have none so it uses the default one */
  private static TextureAtlasSprite getSprite(@Nullable SlotType type) {
    Identifier name = TConstruct.getResource("item/slot/" + (type == null ? "slotless" : type.getName()));
    TextureAtlasSprite sprite = GuiGraphics.getSprite(name);
    return sprite.contents().name().equals(name) ? sprite : GuiGraphics.getSprite(TConstruct.getResource("item/slot/default"));
  }

  @Override
  public int getWidth() {
    return this == INGREDIENT ? 16 : 24;
  }

  @Override
  public void render(GuiGraphicsExtractor graphics, @Nullable SlotCount slots) {
    render(graphics, slots, 0, 0);
  }

  @Override
  public void render(GuiGraphicsExtractor graphics, @Nullable SlotCount slots, int posX, int posY) {
    if (this != INGREDIENT && slots != null && slots.count() > 0) {
      String text = Integer.toString(slots.count());
      Font fontRenderer = Minecraft.getInstance().font;
      new GuiGraphics(graphics).drawString(fontRenderer, text, posX + 9 - fontRenderer.width(text), posY + 5, Color.GRAY.getRGB(), false);
    }
    new GuiGraphics(graphics).blit(this == INGREDIENT ? posX : posX + 8, posY, 0, 16, 16, getSprite(SlotCount.type(slots)));
  }

  /** Appends the ID in advanced tooltip */
  private static List<Component> appendId(SlotType type, Component text, TooltipFlag tooltipFlag) {
    // in advanced, show the slot ID below the tooltip
    if (tooltipFlag.isAdvanced()) {
      return List.of(text, Component.translatable(KEY_ID, type.getName()).withStyle(ChatFormatting.DARK_GRAY));
    } else {
      return List.of(text);
    }
  }

}
