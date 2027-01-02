package slimeknights.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorType;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.Arrays;
import java.util.List;

/** Presses the keys of the mod */
public class KeyTests extends Mouse {
  public KeyTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  public void run() {
    int x = origin.getX(), y = origin.getY(), z = origin.getZ();
    command("time set 6000");
    command("kill @e[type=!player]");
    command("fill %d %d %d %d %d %d air".formatted(x - 10, y, z - 4, x + 14, y + 12, z + 14));
    command("gamemode survival @a");
    command("clear @a");
    command("tp @a %d %d %d 0 0".formatted(x, y, z));
    context.waitTicks(20);
    conflicts();
    leggings();
    helmet();
    jump();
    rebind();
    command("clear @a");
    command("gamemode creative @a");
  }

  private void conflicts() {
    List<String> problems = context.computeOnClient(client -> {
      KeyMapping[] all = client.options.keyMappings;
      List<KeyMapping> ours = Arrays.stream(all).filter(key -> key.getName().contains("tconstruct")).toList();
      List<String> list = new java.util.ArrayList<>();
      if (ours.size() != 2) list.add("Found keys " + ours.size());
      for (KeyMapping key : ours) {
        System.out.println("[mouse] key " + key.getTranslatedKeyMessage().getString() + " = " + net.minecraft.network.chat.Component.translatable(key.getName()).getString());
        for (KeyMapping other : all) {
          // keys from other mods are listed in TogetherTests
          if (!List.of("minecraft", "tconstruct").contains(other.getCategory().id().getNamespace())) continue;
          // debug keys only work while holding F3
          if (other != key && !other.getName().startsWith("key.debug.") && !other.isUnbound() && other.same(key)) list.add(key.getName() + " is the same as " + other.getName());
        }
      }
      return list;
    });
    check(problems.isEmpty(), problems.toString());
  }

  private void equip(EquipmentSlot slot, java.util.function.Supplier<ItemStack> stack) {
    withPlayer(player -> player.setItemSlot(slot, stack.get()));
    context.waitTicks(5);
  }

  private void leggings() {
    equip(EquipmentSlot.LEGS, () -> ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.LEGGINGS), -1, null, "iron", "leather"), "tool_belt", new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.TORCH, 5)));
    give(new ItemStack(Items.STONE_AXE));
    context.getInput().pressKey(InputConstants.KEY_I);
    context.waitTicks(8);
    System.out.println("[mouse] belt gave " + inventory(0) + ", " + inventory(1));
    check(inventory(0).is(Items.DIAMOND_PICKAXE), "Tool belt did not swap, holding " + inventory(0));
    // with shift it opens the inventory
    context.getInput().holdKey(options -> options.keyShift);
    context.waitTicks(3);
    context.getInput().pressKey(InputConstants.KEY_I);
    context.waitTicks(3);
    context.getInput().releaseKey(options -> options.keyShift);
    context.waitTicks(5);
    shot("keys_belt");
    check(screen().equals("ToolContainerScreen"), "Shift did not open the inventory of the leggings: " + screen());
    shiftClick(has(Items.STONE_AXE));
    check(count(Items.STONE_AXE) == 1, "Item did not leave the leggings");
    click(player(Items.STONE_AXE));
    click(slot -> !isPlayer(slot) && !slot.hasItem() && slot.isActive());
    check(count(Items.STONE_AXE) == 0 && carried().isEmpty(), "Item did not enter the leggings");
    shot("keys_belt_placed");
    close();
  }

  private void helmet() {
    equip(EquipmentSlot.HEAD, () -> ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.HELMET), -1, null, "iron", "leather"), "zoom"));
    double before = context.computeOnClient(client -> (double) client.gameRenderer.mainCamera().getFov());
    context.getInput().holdKey(InputConstants.KEY_Z);
    context.waitTicks(15);
    double zoom = context.computeOnClient(client -> (double) client.gameRenderer.mainCamera().getFov());
    shot("keys_zoom");
    context.getInput().releaseKey(InputConstants.KEY_Z);
    context.waitTicks(15);
    double after = context.computeOnClient(client -> (double) client.gameRenderer.mainCamera().getFov());
    System.out.println("[mouse] zoom " + before + " " + zoom + " " + after);
    check(zoom < before / 2 && Math.abs(after - before) < 1, "Zoom with the helmet " + before + " " + zoom + " " + after);
  }

  private void jump() {
    equip(EquipmentSlot.FEET, () -> ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.BOOTS), -1, null, "iron", "leather"), "double_jump"));
    double ground = onPlayer(player -> player.getY());
    double single = jumpHeight(ground, false);
    double both = jumpHeight(ground, true);
    System.out.println("[mouse] jump " + single + " double " + both);
    check(both > single + 0.5, "Double jump reached " + both + ", a single one " + single);
  }

  private double jumpHeight(double ground, boolean twice) {
    double max = 0;
    context.getInput().holdKeyFor(options -> options.keyJump, 2);
    for (int i = 0; i < 30; i++) {
      if (twice && i == 4) {
        context.getInput().holdKeyFor(options -> options.keyJump, 2);
      }
      context.waitTick();
      max = Math.max(max, context.computeOnClient(client -> client.player.getY()) - ground);
    }
    context.waitTicks(20);
    return max;
  }

  /** Changes the key in the options with the mouse, then uses it */
  private void rebind() {
    context.setScreen(() -> new KeyBindsScreen(null, net.minecraft.client.Minecraft.getInstance().options));
    context.waitTicks(3);
    // the mod is at the end of the list
    double[] size = context.computeOnClient(client -> new double[]{client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight()});
    move(size[0] / 2, size[1] / 2);
    for (int i = 0; i < 120; i++) {
      context.getInput().scroll(-5);
    }
    context.waitTicks(3);
    shot("keys_options");
    double[] button = context.computeOnClient(client -> {
      // a debug key uses the same one, ours is the last
      double[] last = null;
      for (var row : ((KeyBindsScreen) client.gui.screen()).children().stream().filter(c -> c instanceof net.minecraft.client.gui.screens.options.controls.KeyBindsList).flatMap(c -> ((net.minecraft.client.gui.screens.options.controls.KeyBindsList) c).children().stream()).toList()) {
        for (var child : row.children()) {
          if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("I")) {
            last = new double[]{b.getX() + 5, b.getY() + 5};
          }
        }
      }
      return last;
    });
    check(button != null, "Key was not found in the options");
    click(button[0], button[1]);
    context.getInput().pressKey(InputConstants.KEY_K);
    context.waitTicks(3);
    shot("keys_changed");
    context.setScreen(() -> null);
    ItemStack held = inventory(0);
    context.getInput().pressKey(InputConstants.KEY_I);
    context.waitTicks(8);
    check(ItemStack.isSameItem(held, inventory(0)), "The old key still works");
    context.getInput().pressKey(InputConstants.KEY_K);
    context.waitTicks(8);
    System.out.println("[mouse] key changed, " + held + " -> " + inventory(0));
    check(!ItemStack.isSameItem(held, inventory(0)), "The new key does not work");
    context.runOnClient(client -> {
      for (KeyMapping key : client.options.keyMappings) {
        if (key.getName().contains("tconstruct")) key.setKey(key.getDefaultKey());
      }
      KeyMapping.resetMapping();
      client.options.save();
    });
  }
}
