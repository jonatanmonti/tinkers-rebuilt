package slimeknights.mantle.platform.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

/** Mouse buttons in the screens are 0 for left, 1 for right and 2 for middle, but the game starts at 1 and has the middle second */
public final class MouseButtons {
  private MouseButtons() {}

  /** Gets the button of an event from the game, as used in the screens */
  public static int fromEvent(MouseButtonEvent event) {
    return switch (event.button()) {
      case InputConstants.MOUSE_BUTTON_LEFT -> 0;
      case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
      case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
      default -> event.button() - 1;
    };
  }

  /** Creates the button info for the game, from a button used in the screens */
  public static MouseButtonInfo toInfo(int button, int modifiers) {
    return new MouseButtonInfo(switch (button) {
      case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
      case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
      case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
      default -> button + 1;
    }, modifiers);
  }
}
