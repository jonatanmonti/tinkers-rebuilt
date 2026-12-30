package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

import java.util.function.Predicate;

/** Uses the screens as a player would, with the mouse and the keyboard */
public class MouseTests extends Mouse {
  public MouseTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  public void run() {
    game.getServer().runCommand("clear @a");
    BlockPos pos = origin.offset(0, 0, 2);
    station(pos);
    partBuilder(pos);
    craftingStation(pos);
    set(pos, "air");
    game.getServer().runCommand("clear @a");
  }

  private void station(BlockPos pos) {
    set(pos, "tconstruct:tinkers_anvil");
    context.waitTicks(3);
    with(pos, (TinkerStationBlockEntity be) -> {
      be.setItem(0, ToolBuildHandler.createSingleMaterial(TinkerTools.pickaxe.get(), MaterialVariant.of((MaterialVariantId) MaterialIds.iron)));
      be.setItem(1, new ItemStack(Items.DIAMOND));
    });
    context.waitTicks(3);
    open(pos);
    // name on top of the screen, 176 wide and 80 from the left
    double[] center = context.computeOnClient(client -> new double[]{client.gui.screen().width / 2d, client.gui.screen().children().stream()
      .filter(c -> c instanceof net.minecraft.client.gui.components.EditBox).mapToDouble(c -> ((net.minecraft.client.gui.components.EditBox) c).getY()).findFirst().orElse(-1)});
    check(center[1] >= 0, "No name field");
    click(center[0] + 10, center[1] + 4);
    // the letter E would close the screen if the field did not have the focus
    context.getInput().typeChars("Pico de E");
    context.waitTicks(5);
    context.takeScreenshot("mouse_name");
    hover(slot -> !slot.mayPlace(new ItemStack(Items.STONE)) && slot.hasItem() && slot.getItem().is(TinkerTools.pickaxe.get()) && slot.index != 0);
    context.takeScreenshot("mouse_result_tooltip");
    context.getInput().holdMouseFor(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 2);
    context.waitTicks(4);
    context.takeScreenshot("mouse_carried");
    ItemStack carried = context.computeOnClient(client -> menu(client).getCarried().copy());
    check(carried.is(TinkerTools.pickaxe.get()), "Carried " + carried);
    click(player(12));
    ItemStack made = inventory(12);
    check(made.is(TinkerTools.pickaxe.get()), "Inventory has " + made);
    System.out.println("[mouse] made " + made.getHoverName().getString() + " " + ToolStack.from(made).getUpgrades());
    check(made.getHoverName().getString().contains("Pico de E"), "Name is " + made.getHoverName().getString());
    check(ToolStack.from(made).getUpgrades().getModifiers().size() == 1, "Diamond was not added");
    // back to the table
    shiftClick(player(12));
    check(inventory(12).isEmpty(), "Shift click did not move the tool");
    context.takeScreenshot("mouse_shift");
    shiftClick(slot -> slot.index < 7 && slot.hasItem());
    // buttons at the left, the right column has the pickaxe
    String before = layout();
    click(center[0] - 88 - 12, center[1] + 14);
    context.takeScreenshot("mouse_layout");
    System.out.println("[mouse] layout " + before + " -> " + layout());
    check(!layout().equals(before), "Tool button did nothing");
    context.setScreen(() -> null);
    game.getServer().runCommand("clear @a");
    context.waitTicks(3);
  }

  private String layout() {
    return context.computeOnClient(client -> String.valueOf(((slimeknights.tconstruct.tables.client.inventory.TinkerStationScreen) client.gui.screen()).getCurrentLayout().getDisplayName().getString()));
  }

  private void partBuilder(BlockPos pos) {
    set(pos, "air");
    set(pos, "tconstruct:part_builder");
    context.waitTicks(3);
    game.getServer().runCommand("give @a tconstruct:pattern 4");
    game.getServer().runCommand("give @a oak_planks 16");
    context.waitTicks(3);
    open(pos);
    shiftClick(slot -> slot.container instanceof net.minecraft.world.entity.player.Inventory && slot.getItem().is(TinkerTables.pattern.get()));
    shiftClick(slot -> slot.container instanceof net.minecraft.world.entity.player.Inventory && slot.getItem().is(Items.OAK_PLANKS));
    context.waitTicks(5);
    double[] corner = module();
    // third pattern of the first row
    click(corner[0] + 51 + 18 * 2 + 9, corner[1] + 24);
    context.waitTicks(5);
    context.takeScreenshot("mouse_part");
    int selected = game.getServer().computeOnServer(server -> ((PartBuilderBlockEntity) server.overworld().getBlockEntity(pos)).getSelectedIndex());
    check(selected == 2, "Selected part " + selected);
    // result is the only slot nothing can be placed in
    shiftClick(slot -> slot.hasItem() && !slot.mayPlace(slot.getItem()));
    int planks = game.getServer().computeOnServer(server -> ((PartBuilderBlockEntity) server.overworld().getBlockEntity(pos)).getItem(PartBuilderBlockEntity.MATERIAL_SLOT).getCount());
    context.takeScreenshot("mouse_part_made");
    check(planks < 16, "Part was not made, planks " + planks);
    context.setScreen(() -> null);
    game.getServer().runCommand("clear @a");
    context.waitTicks(3);
  }

  /** Takes and returns fluid with a bucket in the screen */
  void melter(BlockPos pos) {
    set(pos, "air");
    set(pos.below(), "tconstruct:seared_fuel_tank");
    set(pos, "tconstruct:seared_melter[in_structure=true]");
    context.waitTicks(3);
    with(pos, (slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity be) ->
      be.getTank().fill(new slimeknights.mantle.platform.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(), 1000), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE));
    game.getServer().runCommand("give @a bucket");
    context.waitTicks(3);
    open(pos);
    click(slot -> slot.getItem().is(Items.BUCKET));
    double[] corner = corner();
    click(corner[0] + 100, corner[1] + 62);
    ItemStack carried = context.computeOnClient(client -> menu(client).getCarried().copy());
    context.takeScreenshot("mouse_melter");
    check(carried.is(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.asItem()), "Bucket was not filled, carried " + carried);
    move(corner[0] + 100, corner[1] + 20);
    context.getInput().holdMouseFor(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT, 2);
    context.waitTicks(4);
    carried = context.computeOnClient(client -> menu(client).getCarried().copy());
    check(carried.is(Items.BUCKET), "Bucket was not emptied, carried " + carried);
    move(corner[0] + 100, corner[1] + 62);
    context.takeScreenshot("mouse_melter_back");
    context.setScreen(() -> null);
    set(pos, "air");
    set(pos.below(), "grass_block");
    game.getServer().runCommand("clear @a");
  }

  private void craftingStation(BlockPos pos) {
    set(pos, "air");
    set(pos, "tconstruct:crafting_station");
    set(pos.east(), "barrel");
    set(pos.west(), "tconstruct:part_builder");
    context.waitTicks(3);
    with(pos.east(), (BarrelBlockEntity be) -> {
      be.setItem(0, new ItemStack(Items.OAK_LOG, 8));
      be.setItem(26, new ItemStack(Items.EMERALD, 3));
    });
    open(pos);
    context.takeScreenshot("mouse_side");
    click(slot -> slot.getItem().is(Items.OAK_LOG));
    click(index(4));
    // the result is not an item yet in the server until it answers
    context.waitTicks(4);
    shiftClick(slot -> slot.hasItem() && slot.getItem().is(Items.OAK_PLANKS));
    context.takeScreenshot("mouse_side_crafted");
    int planks = count(Items.OAK_PLANKS);
    check(planks == 32, "Made " + planks + " planks");
    // it is in the last row, so drag the scroll bar
    double[] bar = module();
    move(bar[0] - 14, bar[1] + 12);
    context.getInput().holdMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
    for (int i = 1; i <= 10; i++) {
      move(bar[0] - 14, bar[1] + 12 + i * 14);
    }
    context.getInput().releaseMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(2);
    context.takeScreenshot("mouse_side_scrolled");
    shiftClick(slot -> slot.getItem().is(Items.EMERALD));
    // from the side it goes to the grid first
    check(game.getServer().computeOnServer(server -> ((BarrelBlockEntity) server.overworld().getBlockEntity(pos.east())).isEmpty()), "Emeralds did not move from the side");
    shiftClick(slot -> slot.getItem().is(Items.EMERALD));
    context.takeScreenshot("mouse_side_emerald");
    // tab of the other table
    double[] tab = module();
    String first = context.computeOnClient(client -> client.gui.screen().getClass().getSimpleName());
    click(tab[0] + 14, tab[1] - 12);
    context.waitTicks(8);
    String second = context.computeOnClient(client -> client.gui.screen() == null ? "none" : client.gui.screen().getClass().getSimpleName());
    context.takeScreenshot("mouse_tab");
    System.out.println("[mouse] tab " + first + " -> " + second);
    check(!first.equals(second) && !second.equals("none"), "Tab did not change from " + first + " to " + second);
    context.setScreen(() -> null);
    set(pos.east(), "air");
    set(pos.west(), "air");
  }
}
