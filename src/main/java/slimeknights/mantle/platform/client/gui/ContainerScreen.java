package slimeknights.mantle.platform.client.gui;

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
  private int slotMouseX, slotMouseY;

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
  public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
    render(new GuiGraphics(graphics), mouseX, mouseY, partialTicks);
    GuiGraphics.setShaderColor(-1);
  }

  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    renderBg(graphics, partialTicks, mouseX, mouseY);
    GuiGraphics.setShaderColor(-1);
    super.extractRenderState(graphics.vanilla(), mouseX, mouseY, partialTicks);
  }

  @Override
  protected final void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    renderLabels(new GuiGraphics(graphics), mouseX, mouseY);
    GuiGraphics.setShaderColor(-1);
  }

  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    super.extractLabels(graphics.vanilla(), mouseX, mouseY);
  }

  @Override
  protected final void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
    slotMouseX = mouseX;
    slotMouseY = mouseY;
    renderSlot(new GuiGraphics(graphics), slot);
  }

  protected void renderSlot(GuiGraphics graphics, Slot slot) {
    super.extractSlot(graphics.vanilla(), slot, slotMouseX, slotMouseY);
  }

  /** Screens call {@link #renderTooltip(GuiGraphics, int, int)} themselves */
  @Override
  protected final void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

  protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
    super.extractTooltip(graphics.vanilla(), mouseX, mouseY);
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
    return super.keyPressed(keyEvent != null ? keyEvent : new KeyEvent(key, scanCode, modifiers));
  }

  @Override
  public final boolean keyReleased(KeyEvent event) {
    this.keyEvent = event;
    return keyReleased(event.key(), event.keycode(), event.modifiers());
  }

  public boolean keyReleased(int key, int scanCode, int modifiers) {
    return super.keyReleased(keyEvent != null ? keyEvent : new KeyEvent(key, scanCode, modifiers));
  }

  @Override
  protected final boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop) {
    return hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseEvent != null ? MouseButtons.fromEvent(mouseEvent) : 0);
  }

  protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
    return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop);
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
