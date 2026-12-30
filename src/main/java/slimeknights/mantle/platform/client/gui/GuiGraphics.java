package slimeknights.mantle.platform.client.gui;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Draws screens using the methods the mod was made for */
@RequiredArgsConstructor
public class GuiGraphics {
  /** Color for the textures drawn next. Screens are drawn by a single thread, so it is fine to share it */
  private static int color = -1;

  private final GuiGraphicsExtractor graphics;

  /** Gets the object from the game */
  public GuiGraphicsExtractor vanilla() {
    return graphics;
  }

  public static void setShaderColor(float red, float green, float blue, float alpha) {
    color = ARGB.colorFromFloat(alpha, red, green, blue);
  }

  public static void setShaderColor(int argb) {
    color = argb;
  }

  public void setColor(float red, float green, float blue, float alpha) {
    setShaderColor(red, green, blue, alpha);
  }

  public GuiPose pose() {
    return new GuiPose(graphics.pose());
  }

  public int guiWidth() {
    return graphics.guiWidth();
  }

  public int guiHeight() {
    return graphics.guiHeight();
  }

  /** Anything drawn after this goes above what was drawn before */
  public void nextLayer() {
    graphics.nextStratum();
  }


  /* Textures */

  public void blit(Identifier texture, int x, int y, int u, int v, int width, int height) {
    blit(texture, x, y, (float)u, (float)v, width, height, 256, 256);
  }

  public void blit(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
    graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight, color);
  }

  public void blit(Identifier texture, int x, int y, int z, float u, float v, int width, int height, int textureWidth, int textureHeight) {
    blit(texture, x, y, u, v, width, height, textureWidth, textureHeight);
  }

  public void blit(Identifier texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
    graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight, color);
  }

  public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite) {
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, color);
  }

  /** Draws part of a sprite, starting from its top left corner */
  public void blitPart(TextureAtlasSprite sprite, int x, int y, int width, int height, int spriteWidth, int spriteHeight) {
    graphics.innerBlit(RenderPipelines.GUI_TEXTURED, sprite.atlasLocation(), x, x + width, y, y + height,
      sprite.getU0(), sprite.getU((float)width / spriteWidth), sprite.getV0(), sprite.getV((float)height / spriteHeight), color);
  }

  /** Gets a sprite from the atlas for screens */
  private static final Identifier[] SPRITE_ATLASES = {AtlasIds.GUI, AtlasIds.ITEMS, AtlasIds.BLOCKS};

  public static TextureAtlasSprite getSprite(Identifier name) {
    // icons may be items or blocks, which are in other atlases
    TextureAtlasSprite sprite = null;
    for (Identifier atlas : SPRITE_ATLASES) {
      sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(atlas).getSprite(name);
      if (sprite.contents().name().equals(name)) {
        break;
      }
    }
    return sprite;
  }

  public void fill(int x1, int y1, int x2, int y2, int color) {
    graphics.fill(x1, y1, x2, y2, color);
  }

  public void fill(int x1, int y1, int x2, int y2, int z, int color) {
    graphics.fill(x1, y1, x2, y2, color);
  }

  public void enableScissor(int x1, int y1, int x2, int y2) {
    graphics.enableScissor(x1, y1, x2, y2);
  }

  public void disableScissor() {
    graphics.disableScissor();
  }


  /* Text */

  /** Colors used to be opaque if they had no alpha */
  private static int opaque(int color) {
    return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
  }

  public void drawString(Font font, String text, int x, int y, int color) {
    drawString(font, text, x, y, color, true);
  }

  public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
    graphics.text(font, text, x, y, opaque(color), shadow);
  }

  public void drawString(Font font, Component text, int x, int y, int color) {
    drawString(font, text, x, y, color, true);
  }

  public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
    graphics.text(font, text, x, y, opaque(color), shadow);
  }

  public void drawString(Font font, FormattedCharSequence text, int x, int y, int color) {
    drawString(font, text, x, y, color, true);
  }

  public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
    graphics.text(font, text, x, y, opaque(color), shadow);
  }

  public void drawString(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow) {
    graphics.pose().pushMatrix();
    graphics.pose().translate(x, y);
    graphics.text(font, text, 0, 0, opaque(color), shadow);
    graphics.pose().popMatrix();
  }

  public void drawString(Font font, String text, float x, float y, int color, boolean shadow) {
    drawString(font, Component.literal(text).getVisualOrderText(), x, y, color, shadow);
  }


  /* Items */

  public void renderItem(ItemStack stack, int x, int y) {
    graphics.item(stack, x, y);
  }

  public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
    graphics.itemDecorations(font, stack, x, y);
  }


  /* Tooltips */

  public void renderTooltip(Font font, Component text, int x, int y) {
    graphics.setTooltipForNextFrame(font, text, x, y);
  }

  public void renderTooltip(Font font, ItemStack stack, int x, int y) {
    graphics.setTooltipForNextFrame(font, stack, x, y);
  }

  public void renderTooltip(Font font, List<? extends FormattedCharSequence> lines, int x, int y) {
    graphics.setTooltipForNextFrame(font, lines, x, y);
  }

  public void renderTooltip(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
    graphics.setTooltipForNextFrame(font, lines, image, x, y);
  }

  public void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {
    graphics.setComponentTooltipForNextFrame(font, lines, x, y);
  }
}
