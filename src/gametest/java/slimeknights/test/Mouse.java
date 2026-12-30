package slimeknights.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Moves the mouse and presses keys as a player would */
public class Mouse {
  static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
  static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

  protected final ClientGameTestContext context;
  protected final TestSingleplayerContext game;
  protected final BlockPos origin;

  public Mouse(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    this.context = context;
    this.game = game;
    this.origin = origin;
  }

  static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  static AbstractContainerMenu menu(Minecraft client) {
    return client.player.containerMenu;
  }

  /** Reads the corner of the screen, which is the same in every version */
  private static int corner(AbstractContainerScreen<?> screen, String name) {
    try {
      var field = AbstractContainerScreen.class.getDeclaredField(name);
      field.setAccessible(true);
      return field.getInt(screen);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  /** Corner where the slots of the menu start */
  protected double[] corner() {
    return context.computeOnClient(client -> {
      check(client.gui.screen() instanceof AbstractContainerScreen<?>, "Not a container, found " + client.gui.screen());
      if (client.gui.screen() instanceof slimeknights.mantle.client.screen.MultiModuleScreen<?> screen) {
        return new double[]{screen.cornerX, screen.cornerY};
      }
      AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
      return new double[]{corner(screen, "leftPos"), corner(screen, "topPos")};
    });
  }

  /** Corner of the main module, for screens with something at the side */
  protected double[] module() {
    return context.computeOnClient(client -> {
      var screen = (slimeknights.mantle.client.screen.MultiModuleScreen<?>) client.gui.screen();
      return new double[]{screen.cornerX, screen.cornerY};
    });
  }

  protected void move(double x, double y) {
    double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
    context.getInput().setCursorPos(x * scale, y * scale);
    context.waitTicks(2);
  }

  protected void click(double x, double y) {
    click(x, y, LEFT);
  }

  protected void click(double x, double y, int button) {
    move(x, y);
    context.getInput().holdMouseFor(button, 2);
    context.waitTicks(4);
  }

  protected void drag(double x, double y, double toX, double toY) {
    move(x, y);
    context.getInput().holdMouse(LEFT);
    context.waitTicks(2);
    for (int i = 1; i <= 8; i++) {
      move(x + (toX - x) * i / 8, y + (toY - y) * i / 8);
    }
    context.getInput().releaseMouse(LEFT);
    context.waitTicks(3);
  }

  protected void hover(Predicate<Slot> filter) {
    double[] corner = corner();
    double[] pos = context.computeOnClient(client -> menu(client).slots.stream().filter(slot -> slot.isActive() && filter.test(slot)).findFirst()
      .map(slot -> new double[]{corner[0] + slot.x + 8, corner[1] + slot.y + 8}).orElse(null));
    check(pos != null, "Slot not found, menu has " + context.computeOnClient(client -> items(menu(client))));
    move(pos[0], pos[1]);
  }

  protected void click(Predicate<Slot> filter) {
    click(filter, LEFT);
  }

  protected void click(Predicate<Slot> filter, int button) {
    hover(filter);
    context.getInput().holdMouseFor(button, 2);
    context.waitTicks(4);
  }

  /** The test input does not send shift with the mouse, so give the event to the screen */
  protected void shiftClick(Predicate<Slot> filter) {
    hover(filter);
    context.runOnClient(client -> {
      MouseButtonEvent event = new MouseButtonEvent(client.mouseHandler.getScaledXPos(client.getWindow()), client.mouseHandler.getScaledYPos(client.getWindow()), new MouseButtonInfo(LEFT, InputConstants.MOD_SHIFT));
      client.gui.screen().mouseClicked(event, false);
      client.gui.screen().mouseReleased(event);
    });
    context.waitTicks(5);
  }

  static Predicate<Slot> index(int index) {
    return slot -> slot.index == index;
  }

  static boolean isPlayer(Slot slot) {
    return slot.container instanceof Inventory && slot.getContainerSlot() < 36;
  }

  static Predicate<Slot> player(int index) {
    return slot -> isPlayer(slot) && slot.getContainerSlot() == index;
  }

  static Predicate<Slot> player(ItemLike item) {
    return slot -> isPlayer(slot) && slot.getItem().is(item.asItem());
  }

  static Predicate<Slot> has(ItemLike item) {
    return slot -> !isPlayer(slot) && slot.getItem().is(item.asItem());
  }

  /** Slot with the result, where nothing can be placed */
  static Predicate<Slot> result() {
    return slot -> slot.hasItem() && !isPlayer(slot) && !slot.mayPlace(slot.getItem());
  }

  static String items(AbstractContainerMenu menu) {
    return menu.slots.stream().filter(Slot::hasItem).map(s -> s.index + "=" + s.getItem()).toList() + " carried " + menu.getCarried();
  }

  protected ItemStack carried() {
    return context.computeOnClient(client -> menu(client).getCarried().copy());
  }

  protected <T> T onPlayer(Function<ServerPlayer, T> function) {
    return game.getServer().computeOnServer(server -> function.apply(server.getPlayerList().getPlayers().getFirst()));
  }

  protected void withPlayer(Consumer<ServerPlayer> consumer) {
    game.getServer().runOnServer(server -> consumer.accept(server.getPlayerList().getPlayers().getFirst()));
    context.waitTicks(3);
  }

  protected ItemStack inventory(int slot) {
    return onPlayer(player -> player.getInventory().getItem(slot).copy());
  }

  protected int count(ItemLike item) {
    Item value = item.asItem();
    return onPlayer(player -> player.getInventory().countItem(value));
  }

  protected void give(ItemStack stack) {
    withPlayer(player -> player.getInventory().add(stack.copy()));
  }

  protected void command(String command) {
    game.getServer().runCommand(command);
  }

  protected void set(BlockPos pos, String block) {
    ClientTests.set(game, pos, block);
  }

  protected <T> void with(BlockPos pos, Consumer<T> action) {
    ClientTests.with(game, pos, action);
    context.waitTicks(3);
  }

  protected <T, R> R read(BlockPos pos, Function<T, R> action) {
    return game.getServer().computeOnServer(server -> action.apply((T) server.overworld().getBlockEntity(pos)));
  }

  /** Looks at the block and right clicks */
  protected void open(BlockPos pos) {
    context.getInput().lookAt(pos);
    context.waitTicks(3);
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(8);
  }

  protected String screen() {
    return context.computeOnClient(client -> client.gui.screen() == null ? "none" : client.gui.screen().getClass().getSimpleName());
  }

  protected void close() {
    context.getInput().pressKey(InputConstants.KEY_ESCAPE);
    context.waitTicks(3);
    check(screen().equals("none"), "Escape did not close " + screen());
  }

  protected void shot(String name) {
    context.takeScreenshot(name);
  }
}
