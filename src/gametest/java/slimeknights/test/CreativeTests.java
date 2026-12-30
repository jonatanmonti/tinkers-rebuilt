package slimeknights.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Opens the creative inventory with its key and goes over every tab, including the ones from other mods */
final class CreativeTests {
  private CreativeTests() {}

  static void run(ClientGameTestContext context) {
    context.getInput().pressKey(InputConstants.KEY_E);
    context.waitTicks(5);
    context.waitForScreen(CreativeModeInventoryScreen.class);
    List<CreativeModeTab> tabs = context.computeOnClient(client -> List.copyOf(CreativeModeTabs.tabs()));
    Set<String> failed = new LinkedHashSet<>();
    for (CreativeModeTab tab : tabs) {
      String id = String.valueOf(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
      int size = context.computeOnClient(client -> {
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) client.gui.screen();
        screen.switchToPage(screen.getPage(tab));
        screen.setSelectedTab(tab);
        for (ItemStack stack : tab.getDisplayItems()) {
          try {
            stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.ADVANCED);
          } catch (RuntimeException e) {
            failed.add(id + " " + stack.typeHolder().getRegisteredName() + ": " + e);
          }
        }
        return tab.getDisplayItems().size();
      });
      System.out.println("[creative] " + id + ": " + size);
      if (size == 0 && id.startsWith("tconstruct:")) {
        throw new AssertionError("Empty creative tab " + id);
      }
      context.waitTicks(2);
      if (!id.startsWith("minecraft:")) {
        context.takeScreenshot("creative_" + id.replace(':', '_').replace('/', '_'));
      }
      // draw everything at least once
      int steps = size / 45 + 1;
      for (int i = 0; i <= steps; i++) {
        float scroll = (float) i / steps;
        context.runOnClient(client -> ((CreativeModeInventoryScreen) client.gui.screen()).getMenu().scrollTo(scroll));
        context.waitTick();
      }
    }
    if (!failed.isEmpty()) {
      throw new AssertionError("Items that would crash the game: " + failed);
    }
    // search
    context.runOnClient(client -> ((CreativeModeInventoryScreen) client.gui.screen()).setSelectedTab(CreativeModeTabs.getDefaultTab()));
    context.waitTicks(2);
    // same as a player, the chat key moves to the search and leaves it ready to type
    context.getInput().pressKey(options -> options.keyChat);
    context.waitTicks(2);
    for (String text : new String[]{"pattern", "catapult", "spitfire"}) {
      context.getInput().typeChars(text);
      context.waitTicks(5);
      int found = context.computeOnClient(client -> ((CreativeModeInventoryScreen) client.gui.screen()).getMenu().items.size());
      System.out.println("[creative] search " + text + ": " + found);
      context.takeScreenshot("creative_search_" + text);
      if (text.equals("pattern") && (found == 0 || found > 100)) {
        throw new AssertionError("Wrong search, found " + found);
      }
      for (int i = 0; i < text.length(); i++) {
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
      }
    }
    context.setScreen(() -> null);
    context.waitTicks(5);
  }
}
