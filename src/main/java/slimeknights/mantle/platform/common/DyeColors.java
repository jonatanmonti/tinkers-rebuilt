package slimeknights.mantle.platform.common;

import net.minecraft.util.CommonColors;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.MapColor;

/** Colors that used to be part of the dyes */
public class DyeColors {
  private static final int[] TEXT = {
    0xFFFFFF, 0xFF681F, 0xFF00FF, 0x9AC0CD, 0xFFFF00, 0xBFFF00, 0xFF69B4, 0x808080,
    0xD3D3D3, 0x00FFFF, 0xA020F0, 0x0000FF, 0x8B4513, 0x00FF00, 0xFF0000, 0x000000
  };

  private DyeColors() {}

  /** Color for tinting textures */
  public static int getTexture(DyeColor color) {
    return CommonColors.TEXTURE_TINT_COLORS.pick(color);
  }

  /** Color for text */
  public static int getText(DyeColor color) {
    return TEXT[color.getId()];
  }

  /** Color on maps */
  public static MapColor getMap(DyeColor color) {
    return switch (color) {
      case WHITE -> MapColor.SNOW;
      case ORANGE -> MapColor.COLOR_ORANGE;
      case MAGENTA -> MapColor.COLOR_MAGENTA;
      case LIGHT_BLUE -> MapColor.COLOR_LIGHT_BLUE;
      case YELLOW -> MapColor.COLOR_YELLOW;
      case LIME -> MapColor.COLOR_LIGHT_GREEN;
      case PINK -> MapColor.COLOR_PINK;
      case GRAY -> MapColor.COLOR_GRAY;
      case LIGHT_GRAY -> MapColor.COLOR_LIGHT_GRAY;
      case CYAN -> MapColor.COLOR_CYAN;
      case PURPLE -> MapColor.COLOR_PURPLE;
      case BLUE -> MapColor.COLOR_BLUE;
      case BROWN -> MapColor.COLOR_BROWN;
      case GREEN -> MapColor.COLOR_GREEN;
      case RED -> MapColor.COLOR_RED;
      case BLACK -> MapColor.COLOR_BLACK;
    };
  }
}
