package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.tables.block.entity.chest.AbstractChestBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.ModifierWorktableBlockEntity;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.ModifierIds;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

/** Uses the rest of the screens with the mouse */
public class ScreenTests extends Mouse {
  public ScreenTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  public void run() {
    int x = origin.getX(), y = origin.getY(), z = origin.getZ();
    command("time set 6000");
    command("kill @e[type=!player]");
    command("fill %d %d %d %d %d %d air".formatted(x - 10, y, z - 4, x + 14, y + 6, z + 14));
    smeltery();
    command("fill %d %d %d %d %d %d air".formatted(x - 10, y, z - 4, x + 14, y + 6, z + 14));
    command("gamemode survival @a");
    command("tp @a %d %d %d 0 30".formatted(x, y, z));
    context.waitTicks(20);
    chests(origin.offset(0, 0, 2));
    worktable(origin.offset(0, 0, 2));
    heater(origin.offset(0, 0, 2));
    alloyer(origin.offset(0, 1, 2));
    command("gamemode creative @a");
  }

  private String fluids(BlockPos controller) {
    return this.<HeatingStructureBlockEntity, String>read(controller, be -> be.getTank().getFluids().stream().map(f -> f.getFluid().builtInRegistryHolder().key().identifier().getPath() + " " + f.getAmount()).toList().toString());
  }

  private void smeltery() {
    ClientTests.smeltery(context, game, origin);
    BlockPos controller = origin.offset(8, 1, 6);
    command("clear @a");
    command("gamemode survival @a");
    command("tp @a %d %d %d 0 20".formatted(origin.getX() + 8, origin.getY(), origin.getZ() + 3));
    give(new ItemStack(Items.BUCKET, 2));
    give(new ItemStack(Items.IRON_BLOCK, 4));
    context.waitTicks(20);
    open(controller);
    shot("clicks_smeltery");
    double[] corner = corner();
    String before = fluids(controller);
    // click in the fluid at the top moves it to the bottom
    double tankY = corner[1] + 16 + 106 - 25;
    for (int i = 0; i < 6 && fluids(controller).equals(before); i++) {
      click(corner[0] + 60, tankY + 20 - i * 10);
    }
    String after = fluids(controller);
    System.out.println("[mouse] smeltery order " + before + " -> " + after);
    check(!before.split(" ")[0].equals(after.split(" ")[0]), "Order of the fluids did not change " + after);
    // take a bucket
    click(player(Items.BUCKET), RIGHT);
    check(carried().is(Items.BUCKET) && carried().getCount() == 1, "Carried " + carried());
    click(corner[0] + 60, corner[1] + 16 + 106 - 5);
    ItemStack filled = carried();
    shot("clicks_smeltery_bucket");
    System.out.println("[mouse] smeltery bucket " + filled + " " + fluids(controller));
    check(!filled.is(Items.BUCKET) && !filled.isEmpty(), "Bucket was not filled from the smeltery");
    // and give it back
    click(corner[0] + 60, corner[1] + 16 + 50, RIGHT);
    check(carried().is(Items.BUCKET), "Bucket was not emptied in the smeltery, " + carried());
    // the button changes what the bucket slot does
    String mode = context.computeOnClient(client -> client.level.getBlockEntity(controller) == null ? "" : menu(client).slots.get(0).getItem().toString());
    click(corner[0] + 133, corner[1] + 78);
    shot("clicks_smeltery_button");
    System.out.println("[mouse] smeltery slot " + mode);
    // back to the inventory, then melt more
    click(slot -> isPlayer(slot) && slot.getItem().isEmpty());
    int solid = this.<HeatingStructureBlockEntity, Integer>read(controller, be -> solids(be));
    shiftClick(player(Items.IRON_BLOCK));
    int more = this.<HeatingStructureBlockEntity, Integer>read(controller, be -> solids(be));
    System.out.println("[mouse] smeltery slots used " + solid + " -> " + more);
    check(more > solid, "Iron did not enter the smeltery");
    // fuel tank with a lava bucket
    give(new ItemStack(Items.LAVA_BUCKET));
    BlockPos tank = origin.offset(7, 1, 6);
    int lava = this.<ITankBlockEntity, Integer>read(tank, be -> be.getTank().getFluidAmount());
    click(player(Items.LAVA_BUCKET));
    click(corner[0] + 160, corner[1] + 80, RIGHT);
    int filledLava = this.<ITankBlockEntity, Integer>read(tank, be -> be.getTank().getFluidAmount());
    System.out.println("[mouse] smeltery fuel " + lava + " -> " + filledLava + " carried " + carried());
    shot("clicks_smeltery_fuel");
    check(filledLava > lava, "Fuel tank did not take the lava");
    close();
    command("clear @a");
  }

  private static int solids(HeatingStructureBlockEntity be) {
    int count = 0;
    for (int i = 0; i < be.getMeltingInventory().getSlots(); i++) {
      if (!be.getMeltingInventory().getStackInSlot(i).isEmpty()) {
        count++;
      }
    }
    return count;
  }

  private void chests(BlockPos pos) {
    for (String name : new String[]{"tinkers_chest", "part_chest", "cast_chest"}) {
      set(pos, "air");
      set(pos, "tconstruct:" + name);
      command("clear @a");
      ItemStack item = switch (name) {
        case "part_chest" -> TinkerToolParts.pickHead.get().withMaterial(MaterialIds.iron);
        case "cast_chest" -> new ItemStack(TinkerSmeltery.ingotCast.get());
        default -> new ItemStack(Items.DIAMOND);
      };
      if (!name.equals("tinkers_chest")) {
        // clicking with a part or a cast puts it in the chest without opening it
        give(item);
        open(pos);
        check(count(item.getItem()) == 0 && screen().equals("none"), name + " did not take the held item");
        open(pos);
        shiftClick(slot -> !isPlayer(slot) && slot.hasItem());
        check(count(item.getItem()) == 1, name + " did not give back the held item");
        close();
        command("clear @a");
      }
      withPlayer(player -> player.getInventory().setItem(3, item.copy()));
      context.waitTicks(5);
      open(pos);
      shiftClick(slot -> isPlayer(slot) && slot.hasItem());
      check(count(item.getItem()) == 0, name + " did not take " + item + ", screen " + screen());
      shot("clicks_" + name);
      click(slot -> !isPlayer(slot) && slot.hasItem());
      check(carried().is(item.getItem()), name + " did not give the item back");
      click(player(5));
      check(inventory(5).is(item.getItem()), name + ": item did not reach the inventory");
      // number key sends it back
      hover(slot -> !isPlayer(slot));
      context.getInput().pressKey(options -> options.keyHotbarSlots[5]);
      context.waitTicks(5);
      check(inventory(5).isEmpty(), name + ": number key did not move the item");
      close();
    }
    set(pos, "air");
    command("kill @e[type=item]");
    command("clear @a");
  }

  /** Picks a modifier with the mouse and takes it out of the tool */
  private void worktable(BlockPos pos) {
    java.util.List<String> missing = context.computeOnClient(client -> {
      java.util.List<String> list = new java.util.ArrayList<>();
      try (var reader = client.getResourceManager().openAsReader(slimeknights.tconstruct.TConstruct.getResource("tinkering/modifier_icons.json"))) {
        for (var entry : com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
          for (var icon : entry.getValue().isJsonArray() ? entry.getValue().getAsJsonArray().asList() : java.util.List.of(entry.getValue())) {
            var id = net.minecraft.resources.Identifier.parse(icon.getAsString());
            // the rest are icons for other mods
            if (java.util.Set.of("minecraft", "tconstruct").contains(id.getNamespace()) && !slimeknights.mantle.platform.client.gui.GuiGraphics.getSprite(id).contents().name().equals(id)) list.add(entry.getKey() + " " + id);
          }
        }
      } catch (java.io.IOException e) {
        throw new AssertionError(e);
      }
      return list;
    });
    System.out.println("[mouse] icons missing " + missing);
    check(missing.isEmpty(), "Icons missing " + missing);
    set(pos, "tconstruct:modifier_worktable");
    ItemStack pickaxe = ClientTests.tool(TinkerTools.pickaxe.get(), -1, null, "iron", "wood", "wood");
    ToolStack tool = ToolStack.copyFrom(pickaxe);
    for (var id : new slimeknights.tconstruct.library.modifiers.ModifierId[]{ModifierIds.haste, ModifierIds.diamond, ModifierIds.reinforced}) {
      tool.addModifier(id, 1);
    }
    give(tool.createStack());
    give(new ItemStack(Items.WET_SPONGE, 2));
    context.waitTicks(3);
    open(pos);
    shiftClick(player(TinkerTools.pickaxe.get()));
    shiftClick(player(Items.WET_SPONGE));
    shot("clicks_worktable");
    double[] corner = corner();
    click(corner[0] + 28 + 27, corner[1] + 15 + 9);
    shot("clicks_worktable_selected");
    int selected = this.<ModifierWorktableBlockEntity, Integer>read(pos, ModifierWorktableBlockEntity::getSelectedIndex);
    check(selected == 1, "Selected modifier " + selected);
    context.waitTicks(5);
    shiftClick(result());
    ItemStack result = onPlayer(player -> player.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(TinkerTools.pickaxe.get())).findFirst().orElse(ItemStack.EMPTY).copy());
    System.out.println("[mouse] worktable " + (result.isEmpty() ? "nothing" : ToolStack.from(result).getUpgrades().toString()));
    check(!result.isEmpty() && ToolStack.from(result).getUpgrades().getModifiers().size() == 2, "Modifier was not removed");
    check(count(Items.SPONGE) == 1, "Sponge was not returned");
    close();
    set(pos, "air");
    command("kill @e[type=item]");
    command("clear @a");
  }

  private void heater(BlockPos pos) {
    set(pos, "tconstruct:seared_heater");
    give(new ItemStack(Items.COAL, 5));
    context.waitTicks(3);
    open(pos);
    shiftClick(player(Items.COAL));
    shot("clicks_heater");
    check(count(Items.COAL) == 0, "Heater did not take coal, screen " + screen());
    click(has(Items.COAL), RIGHT);
    check(carried().getCount() == 3, "Half of the coal should be carried, " + carried());
    click(has(Items.COAL));
    check(carried().isEmpty(), "Coal was not placed back");
    close();
    set(pos, "air");
    command("kill @e[type=item]");
    command("clear @a");
  }

  private void alloyer(BlockPos pos) {
    set(pos.below(), "tconstruct:scorched_fuel_tank");
    set(pos, "tconstruct:scorched_alloyer[in_structure=true]");
    set(pos.west(), "tconstruct:scorched_fuel_tank");
    set(pos.east(), "tconstruct:scorched_fuel_tank");
    context.waitTicks(3);
    with(pos.below(), (ITankBlockEntity be) -> be.getTank().fill(new FluidStack(Fluids.LAVA, 2000), FluidAction.EXECUTE));
    with(pos.west(), (ITankBlockEntity be) -> be.getTank().fill(new FluidStack(TinkerFluids.moltenCopper.get(), 2700), FluidAction.EXECUTE));
    with(pos.east(), (ITankBlockEntity be) -> be.getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), 2700), FluidAction.EXECUTE));
    // with the bucket in the hand it would be filled without opening the screen
    withPlayer(player -> player.getInventory().setItem(2, new ItemStack(Items.BUCKET)));
    context.waitTicks(10);
    open(pos);
    for (int i = 0; i < 30 && this.<ITankBlockEntity, Integer>read(pos, be -> be.getTank().getFluidAmount()) < 1000; i++) {
      context.waitTicks(10);
    }
    int amount = this.<ITankBlockEntity, Integer>read(pos, be -> be.getTank().getFluidAmount());
    shot("clicks_alloyer");
    System.out.println("[mouse] alloyer made " + amount);
    check(amount >= 1000, "Alloyer made " + amount + " on " + screen());
    click(player(Items.BUCKET));
    double[] corner = corner();
    click(corner[0] + 130, corner[1] + 62);
    shot("clicks_alloyer_bucket");
    System.out.println("[mouse] alloyer bucket " + carried());
    check(carried().is(TinkerFluids.moltenRoseGold.asItem()), "Alloy bucket was not filled, " + carried());
    click(corner[0] + 130, corner[1] + 40, RIGHT);
    check(carried().is(Items.BUCKET), "Alloy bucket was not emptied, " + carried());
    click(player(3));
    close();
    command("fill %d %d %d %d %d %d air".formatted(pos.getX() - 1, pos.getY() - 1, pos.getZ(), pos.getX() + 1, pos.getY(), pos.getZ()));
    command("clear @a");
  }
}
