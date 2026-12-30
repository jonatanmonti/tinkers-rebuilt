package slimeknights.mantle.platform.client.gui;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/** Container screen with the methods the mod was made for */
public abstract class ContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
  /** Event being handled, as the old methods only got part of it */
  @Nullable
  private MouseButtonEvent mouseEvent;
  @Nullable
  private KeyEvent keyEvent;
  private boolean doubleClick;
  private double scrollX;

  public ContainerScreen(T menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
  }

  /** Gets the running client */
  public Minecraft getMinecraft() {
    return Minecraft.getInstance();
  }


  /* Drawing */

  /** The game draws the dark background before calling the screen, so this has nothing to do */
  protected void renderBackground(GuiGraphics graphics) {}

  protected abstract void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY);

  @Override
  public final void extractRenderState(GuiGraphicsExtractor graphics) {
    render(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    GuiGraphics.setShaderColor(-1);
  }

  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    renderBg(graphics, partialTicks, mouseX, mouseY);
    GuiGraphics.setShaderColor(-1);
    super.extractRenderState(graphics.vanilla());
  }

  @Override
  protected final void extractLabels(GuiGraphicsExtractor graphics) {
    renderLabels(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY());
    GuiGraphics.setShaderColor(-1);
  }

  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    super.extractLabels(graphics.vanilla());
  }

  /** The slots draw their own tooltips, this is for any others */
  protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {}


  /* Slots */

  @Override
  protected void updateSlotWidgets() {
    setSlotWidgets(menu.slots.stream().<SlotWidget>map(MovableSlotWidget::new).toList());
  }

  /** Draws the slot, may be overridden to hide or move it */
  protected void renderSlot(GuiGraphics graphics, Slot slot) {
    if (drawing != null) {
      drawing.draw(graphics.vanilla());
    }
  }

  /** Checks if the mouse is over the slot, may be overridden to disable it */
  public boolean isHovering(Slot slot, double mouseX, double mouseY) {
    return isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY);
  }

  /** Slot groups cover the space between their slots, and slots may move later, so anything else goes first */
  @Override
  public java.util.Optional<net.minecraft.client.gui.components.events.GuiEventListener> getChildAt(double mouseX, double mouseY) {
    for (net.minecraft.client.gui.components.events.GuiEventListener child : children()) {
      if (!(child instanceof net.minecraft.client.gui.components.inventory.SlotGroup) && child.isMouseOver(mouseX, mouseY)) {
        return java.util.Optional.of(child);
      }
    }
    return super.getChildAt(mouseX, mouseY);
  }

  /** Slot being drawn */
  @Nullable
  private MovableSlotWidget drawing;

  /** Slot that asks the screen if it can be seen and used, and follows the position of the menu slot */
  private class MovableSlotWidget extends SlotWidget {
    public MovableSlotWidget(Slot slot) {
      super(slot, getMinecraft(), imageWidth, leftPos, topPos, defaultTooltip(getMinecraft()));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
      MovableSlotWidget previous = drawing;
      drawing = this;
      renderSlot(new GuiGraphics(graphics), slot());
      drawing = previous;
    }

    /** Draws the slot at its current position */
    private void draw(GuiGraphicsExtractor graphics) {
      setX(slot().x + leftPos - 1);
      setY(slot().y + topPos - 1);
      isHovered = isHovered && ContainerScreen.this.isHovering(slot(), graphics.mouseX(), graphics.mouseY());
      super.extractWidgetRenderState(graphics);
    }

    @Override
    protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
      if (ContainerScreen.this.isHovering(slot(), graphics.mouseX(), graphics.mouseY()) || isFocused()) {
        super.extractTooltipForNextRenderPass(graphics);
      }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
      return isActive() && ContainerScreen.this.isHovering(slot(), mouseX, mouseY);
    }
  }


  /* Input */

  /** Creates an event for widgets that are not part of the screen */
  public static MouseButtonEvent createEvent(double mouseX, double mouseY, int button) {
    return new MouseButtonEvent(mouseX, mouseY, MouseButtons.toInfo(button, 0));
  }

  private MouseButtonEvent event(double mouseX, double mouseY, int button) {
    return new MouseButtonEvent(mouseX, mouseY, mouseEvent != null ? MouseButtons.toInfo(button, mouseEvent.buttonInfo().modifiers()) : MouseButtons.toInfo(button, 0));
  }

  @Override
  public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    this.mouseEvent = event;
    this.doubleClick = doubleClick;
    return mouseClicked(event.x(), event.y(), MouseButtons.fromEvent(event));
  }

  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    return super.mouseClicked(event(mouseX, mouseY, button), doubleClick);
  }

  @Override
  public final boolean mouseReleased(MouseButtonEvent event) {
    this.mouseEvent = event;
    return mouseReleased(event.x(), event.y(), MouseButtons.fromEvent(event));
  }

  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    return super.mouseReleased(event(mouseX, mouseY, button));
  }

  @Override
  public final boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    this.mouseEvent = event;
    return mouseDragged(event.x(), event.y(), MouseButtons.fromEvent(event), dragX, dragY);
  }

  public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    return super.mouseDragged(event(mouseX, mouseY, button), dragX, dragY);
  }

  @Override
  public final boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
    this.scrollX = scrollX;
    return mouseScrolled(mouseX, mouseY, scrollY);
  }

  public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
    return super.mouseScrolled(mouseX, mouseY, scrollX, delta);
  }

  @Override
  public final boolean keyPressed(KeyEvent event) {
    this.keyEvent = event;
    return keyPressed(event.key(), event.keycode(), event.modifiers());
  }

  public boolean keyPressed(int key, int scanCode, int modifiers) {
    return super.keyPressed(keyEvent != null ? keyEvent : new KeyEvent(key, scanCode, modifiers, false));
  }

  @Override
  public final boolean keyReleased(KeyEvent event) {
    this.keyEvent = event;
    return keyReleased(event.key(), event.keycode(), event.modifiers());
  }

  public boolean keyReleased(int key, int scanCode, int modifiers) {
    return super.keyReleased(keyEvent != null ? keyEvent : new KeyEvent(key, scanCode, modifiers, false));
  }

  @Override
  protected final boolean hasClickedOutside(double mouseX, double mouseY) {
    return hasClickedOutside(mouseX, mouseY, leftPos, topPos, mouseEvent != null ? MouseButtons.fromEvent(mouseEvent) : 0);
  }

  protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
    return super.hasClickedOutside(mouseX, mouseY);
  }

  /** Prepares a screen that is shown inside of another */
  public void init(Minecraft minecraft, int width, int height) {
    init(width, height);
  }

  @Override
  public final void resize(int width, int height) {
    resize(getMinecraft(), width, height);
  }

  public void resize(Minecraft minecraft, int width, int height) {
    super.resize(width, height);
  }
}
