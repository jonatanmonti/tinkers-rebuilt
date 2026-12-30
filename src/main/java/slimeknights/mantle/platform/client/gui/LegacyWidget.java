package slimeknights.mantle.platform.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;

/** Part of a screen with the methods the mod was made for */
public interface LegacyWidget extends Renderable, GuiEventListener {
  void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks);

  @Override
  default void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
    render(new GuiGraphics(graphics), mouseX, mouseY, partialTicks);
    GuiGraphics.setShaderColor(-1);
  }

  default boolean mouseClicked(double mouseX, double mouseY, int button) {
    return false;
  }

  @Override
  default boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    return mouseClicked(event.x(), event.y(), MouseButtons.fromEvent(event));
  }

  default boolean mouseReleased(double mouseX, double mouseY, int button) {
    return false;
  }

  @Override
  default boolean mouseReleased(MouseButtonEvent event) {
    return mouseReleased(event.x(), event.y(), MouseButtons.fromEvent(event));
  }
}
