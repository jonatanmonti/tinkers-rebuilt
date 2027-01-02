package slimeknights.test;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity;
import slimeknights.tconstruct.tables.client.inventory.TinkerStationScreen;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.LinkedHashSet;

/** Plays from the first table to the smeltery with the mouse and items from Minecraft only, then saves the world and opens it again */
public class SurvivalTests extends Mouse {
  private final BlockPos table, builder, station, melter, casting;

  public SurvivalTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
    table = origin.offset(0, 0, 2);
    builder = origin.offset(2, 0, 2);
    station = origin.offset(-2, 0, 2);
    melter = origin.offset(2, 1, -2);
    casting = origin.offset(1, 0, -2);
  }

  public static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    {
      BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
      SurvivalTests tests = new SurvivalTests(context, game, origin);
      tests.play();
      var save = game.getWorldSave();
      String before = tests.state();
      game.close();
      try (TestSingleplayerContext again = save.open()) {
        context.waitTicks(40);
        SurvivalTests loaded = new SurvivalTests(context, again, origin);
        String after = loaded.state();
        System.out.println("[mouse] saved  " + before);
        System.out.println("[mouse] loaded " + after);
        check(before.equals(after), "World changed after opening it again");
        loaded.shot("survival_reopened");
        // and it still works
        loaded.open(loaded.station);
        check(loaded.screen().equals("TinkerStationScreen"), "Station does not open again, " + loaded.screen());
        loaded.close();
      }
    }
  }

  /** Every block that shows its fluid, with little and a lot of it, seen from the front and from above */
  public static void tanks(ClientGameTestContext context) {
    try (TestSingleplayerContext game = context.worldBuilder().create()) {
      BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
      SurvivalTests tests = new SurvivalTests(context, game, origin);
      tests.command("time set noon");
      String[] blocks = {"seared_melter", "scorched_alloyer", "seared_fuel_tank", "seared_fuel_gauge", "seared_ingot_tank", "scorched_ingot_gauge", "seared_casting_tank", "seared_fluid_cannon", "scorched_proxy_tank"};
      for (int i = 0; i < blocks.length; i++) {
        for (int row = 0; row < 2; row++) {
          BlockPos pos = origin.offset(i - 4, row, -4 - row);
          if (row == 1) tests.set(pos.below(), "minecraft:stone");
          tests.set(pos, "tconstruct:" + blocks[i]);
          int part = row == 0 ? 3 : 1;
          String name = blocks[i];
          game.getServer().runOnServer(server -> {
            var be = server.overworld().getBlockEntity(pos);
            if (be instanceof ITankBlockEntity tank) {
              tank.getTank().fill(new slimeknights.mantle.platform.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenGold.get(), tank.getTank().getCapacity() / part), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE);
              be.setChanged();
              server.overworld().sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 3);
            } else System.out.println("[mouse] no tank in " + name + " " + be);
          });
        }
      }
      context.waitTicks(40);
      for (int i = 0; i < blocks.length; i++) {
        BlockPos pos = origin.offset(i - 4, 0, -4);
        String name = blocks[i];
        System.out.println("[mouse] tank " + name + " " + context.computeOnClient(client -> client.level.getBlockEntity(pos) instanceof ITankBlockEntity tank ? tank.getTank().getFluidAmount() + "/" + tank.getTank().getCapacity() + " model " + slimeknights.mantle.client.render.FluidModel.getFluids(client.level.getBlockState(pos)).size() : "none"));
      }
      tests.command("tp @a %d %d %d 180 20".formatted(origin.getX(), origin.getY(), origin.getZ()));
      context.waitTicks(20);
      tests.shot("tanks_front");
      tests.tankItems();
      tests.command("gamemode spectator @a");
      tests.command("tp @a %d %d %d 180 55".formatted(origin.getX(), origin.getY() + 3, origin.getZ() - 1));
      context.waitTicks(20);
      tests.shot("tanks_above");
    }
  }

  /** Items with different fluids and amounts, and lanterns in the world */
  private void tankItems() {
    String[] items = {"seared_fuel_tank", "seared_fuel_gauge", "seared_ingot_tank", "seared_ingot_gauge", "seared_casting_tank", "seared_lantern", "scorched_fuel_tank", "scorched_ingot_gauge", "scorched_lantern"};
    String[] fluids = {"minecraft:water", "minecraft:lava", "tconstruct:molten_gold", "tconstruct:molten_diamond", "tconstruct:molten_ender", "tconstruct:molten_iron"};
    int[] parts = {1, 2, 4, 1, 3, 10};
    game.getServer().runOnServer(server -> {
      var player = server.getPlayerList().getPlayers().getFirst();
      var chest = new net.minecraft.world.SimpleContainer(54);
      for (int row = 0; row < 6; row++) {
        for (int i = 0; i < 9; i++) {
          ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("tconstruct:" + items[i])));
          int capacity = slimeknights.tconstruct.smeltery.item.TankItem.getTank(stack, 1).getCapacity();
          chest.setItem(row * 9 + i, slimeknights.tconstruct.smeltery.item.TankItem.setTank(stack, new slimeknights.mantle.platform.fluids.FluidStack(BuiltInRegistries.FLUID.getValue(Identifier.parse(fluids[row])), Math.max(1, capacity / parts[row]))));
        }
      }
      for (int i = 0; i < 9; i++) player.getInventory().setItem(i, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("tconstruct:" + items[i]))));
      player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) -> net.minecraft.world.inventory.ChestMenu.sixRows(id, inventory, chest), net.minecraft.network.chat.Component.literal("Tanks")));
      for (int i = 0; i < 6; i++) {
        BlockPos pos = origin.offset(i - 1, i < 3 ? 0 : 2, 3);
        if (i >= 3) server.overworld().setBlockAndUpdate(pos.above(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var state = (i % 2 == 0 ? slimeknights.tconstruct.smeltery.TinkerSmeltery.searedLantern : slimeknights.tconstruct.smeltery.TinkerSmeltery.scorchedLantern).get().defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, i >= 3);
        server.overworld().setBlockAndUpdate(pos, state);
        var tank = ((ITankBlockEntity)server.overworld().getBlockEntity(pos)).getTank();
        tank.fill(new slimeknights.mantle.platform.fluids.FluidStack(BuiltInRegistries.FLUID.getValue(Identifier.parse(fluids[i])), tank.getCapacity() / (i % 3 + 1)), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE);
        server.overworld().sendBlockUpdated(pos, state, state, 3);
      }
    });
    context.waitTicks(20);
    shot("tank_items");
    game.getServer().runOnServer(server -> {
      var player = server.getPlayerList().getPlayers().getFirst();
      ItemStack held = player.containerMenu.getSlot(18).getItem().copy();
      player.closeContainer();
      player.getInventory().clearContent();
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
    });
    command("tp @a %d %d %d 0 5".formatted(origin.getX(), origin.getY(), origin.getZ()));
    context.waitTicks(20);
    shot("lanterns");
    command("clear @a");
  }

  /** Entities that stay in the world have to be there after opening it again */
  public static void frames(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    SurvivalTests tests = new SurvivalTests(context, game, origin);
    for (int i = -4; i < 5; i++) tests.set(origin.offset(i, 1, 3), "minecraft:stone");
    context.waitTicks(5);
    int i = -4;
    for (var type : slimeknights.tconstruct.gadgets.entity.FrameType.values()) {
      BlockPos wall = origin.offset(i++, 1, 3);
      tests.command("tp @a %d %d %d 0 0".formatted(wall.getX(), origin.getY(), origin.getZ()));
      tests.withPlayer(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.itemFrame.get(type), 1)));
      context.waitTicks(5);
      tests.aim(wall.getX() + 0.5, wall.getY() + 0.5, wall.getZ());
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(5);
      tests.withPlayer(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.DIAMOND)));
      context.waitTicks(5);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(5);
    }
    String before = frameList(game);
    tests.shot("frames");
    var save = game.getWorldSave();
    game.close();
    try (TestSingleplayerContext again = save.open()) {
      context.waitTicks(40);
      String after = frameList(again);
      System.out.println("[mouse] frames " + before);
      System.out.println("[mouse] frames " + after);
      check(before.equals(after) && before.split("diamond").length > 6, "Frames changed");
      new SurvivalTests(context, again, origin).shot("frames_reopened");
    }
  }

  private static String frameList(TestSingleplayerContext game) {
    return game.getServer().computeOnServer(server -> {
      java.util.List<String> list = new java.util.ArrayList<>();
      server.overworld().getAllEntities().forEach(e -> { if (e instanceof net.minecraft.world.entity.decoration.ItemFrame f) list.add(f.getPos().toShortString() + " " + f.getPickResult() + " " + f.getItem()); });
      return list.stream().sorted().toList().toString();
    });
  }

  /** What has to be the same after opening the world again */
  private String state() {
    String player = onPlayer(p -> p.getInventory().getNonEquipmentItems().stream().filter(s -> !s.isEmpty()).map(s -> s + (s.is(TinkerTools.pickaxe.get()) ? " " + s.getHoverName().getString() + ToolStack.from(s).getMaterials().getList() + ToolStack.from(s).getDamage() + ToolStack.from(s).getStats() : "")).toList().toString());
    String tank = this.<ITankBlockEntity, String>read(melter, be -> be.getTank().getFluid().getFluid().builtInRegistryHolder().key().identifier() + " " + be.getTank().getFluidAmount());
    String structure = this.<HeatingStructureBlockEntity, String>read(origin.offset(-7, 1, 0), be -> be.getStructure() == null ? "none" : be.getMeltingInventory().getSlots() + " slots " + be.getTank().getFluids().stream().map(f -> f.getFluid().builtInRegistryHolder().key().identifier() + " " + f.getAmount()).toList());
    return player + " | " + tank + " | " + structure;
  }

  /** Puts items in the grid with right clicks, following the pattern, and takes the result */
  private void craft(ItemLike result, int amount, String pattern, Object... keys) {
    int before = count(result);
    int width = onClient3x3() ? 3 : 2;
    LinkedHashSet<Character> chars = new LinkedHashSet<>();
    for (char c : pattern.toCharArray()) if (c != ' ' && c != '/') chars.add(c);
    int first = firstGrid();
    String[] rows = pattern.split("/");
    for (char c : chars) {
      ItemLike item = null;
      for (int i = 0; i < keys.length; i += 2) if ((char) keys[i] == c) item = (ItemLike) keys[i + 1];
      click(player(item));
      for (int row = 0; row < rows.length; row++) {
        for (int col = 0; col < rows[row].length(); col++) {
          if (rows[row].charAt(col) == c) click(index(first + row * width + col), RIGHT);
        }
      }
      if (!carried().isEmpty()) click(slot -> isPlayer(slot) && slot.getItem().isEmpty());
    }
    context.waitTicks(3);
    shiftClick(slot -> !isPlayer(slot) && slot.getItem().is(result.asItem()));
    int made = count(result) - before;
    String name = context.computeOnClient(client -> menu(client).slots.stream().filter(player(result)).findFirst().map(s -> s.getItem().getHoverName().getString()).orElse("?"));
    System.out.println("[mouse] craft " + name + " x" + made);
    check(!name.contains("tconstruct"), "Item without a name: " + name);
    check(made >= amount, "Made " + made + " of " + result + " with " + context.computeOnClient(client -> items(menu(client))));
    // what is left goes back
    context.waitTicks(3);
  }

  private boolean onClient3x3() {
    return !screen().equals("InventoryScreen");
  }

  /** Slot where the grid starts, the result is before in the vanilla menus and after in ours */
  private int firstGrid() {
    return screen().equals("CraftingStationScreen") ? 0 : 1;
  }

  /** Puts a block from the hotbar in the world with a click */
  private void place(ItemLike item, BlockPos on) {
    int slot = onPlayer(p -> {
      for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(item.asItem())) return i;
      return -1;
    });
    check(slot >= 0, "No " + item + " to place");
    if (slot != 0) {
      // number key in the inventory, as a player would
      context.getInput().pressKey(options -> options.keyInventory);
      context.waitTicks(4);
      hover(player(item));
      context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
      context.waitTicks(4);
      close();
    }
    context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
    context.waitTicks(3);
    // some blocks open a screen unless sneaking
    context.getInput().holdKey(options -> options.keyShift);
    context.waitTicks(8);
    double[] eye = context.computeOnClient(client -> new double[]{client.player.getX(), client.player.getEyeY(), client.player.getZ()});
    double dx = on.getX() + 0.5 - eye[0], dy = on.getY() + 0.99 - eye[1], dz = on.getZ() + 0.5 - eye[2];
    context.getInput().lookAt((float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    context.waitTicks(3);
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(3);
    context.getInput().releaseKey(options -> options.keyShift);
    context.waitTicks(4);
    boolean placed = game.getServer().computeOnServer(server -> server.overworld().getBlockState(on.above()).is(((net.minecraft.world.item.BlockItem) item.asItem()).getBlock()));
    check(placed, item + " was not placed on " + on + ", screen " + screen());
  }

  private void aim(double x, double y, double z) {
    double[] eye = context.computeOnClient(client -> new double[]{client.player.getX(), client.player.getEyeY(), client.player.getZ()});
    double dx = x - eye[0], dy = y - eye[1], dz = z - eye[2];
    context.getInput().lookAt((float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    context.waitTicks(3);
  }

  private void part(ItemLike material, IMaterialItem part) {
    shiftClick(player(material));
    if (context.computeOnClient(client -> menu(client).slots.stream().noneMatch(has(TinkerTables.pattern.get())))) {
      shiftClick(player(TinkerTables.pattern.get()));
    }
    context.waitTicks(4);
    String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(part.asItem()).getPath();
    int index = this.<PartBuilderBlockEntity, Integer>read(builder, be -> {
      for (int i = 0; i < be.getSortedButtons().size(); i++) if (be.getSortedButtons().get(i).getPath().equals(name)) return i;
      return -1;
    });
    check(index >= 0, "No button for " + name + ", found " + this.<PartBuilderBlockEntity, String>read(builder, be -> be.getSortedButtons().toString()));
    double[] corner = corner();
    click(corner[0] + 51 + 18 * (index % 4) + 9, corner[1] + 15 + 18 * (index / 4) + 9);
    context.waitTicks(3);
    shot("survival_part");
    // shift would make as many as possible
    click(result());
    click(slot -> isPlayer(slot) && slot.getItem().isEmpty());
    check(count(part) == 1, "Part " + name + " was not made");
    // the material that is left goes back
    shiftClick(has(material));
  }

  private String layout() {
    return context.computeOnClient(client -> ((TinkerStationScreen) client.gui.screen()).getCurrentLayout().getDisplayName().getString());
  }

  private void play() {
    command("time set 1000");
    command("gamerule minecraft:advance_time false");
    command("gamerule minecraft:spawn_mobs false");
    command("kill @e[type=!player]");
    command("gamemode survival @a");
    command("tp @a %d %d %d 0 30".formatted(origin.getX(), origin.getY(), origin.getZ()));
    for (ItemStack stack : new ItemStack[]{new ItemStack(Items.OAK_LOG, 20), new ItemStack(Items.COBBLESTONE, 40), new ItemStack(Items.CLAY_BALL, 40), new ItemStack(Items.SAND, 60), new ItemStack(Items.GRAVEL, 40), new ItemStack(Items.COAL, 30), new ItemStack(Items.RAW_COPPER, 12)}) {
      give(stack);
    }
    context.waitTicks(20);
    // inventory: planks and a crafting table
    context.getInput().pressKey(options -> options.keyInventory);
    context.waitTicks(4);
    for (int i = 0; i < 10; i++) craft(Items.OAK_PLANKS, 4, "l", 'l', Items.OAK_LOG);
    craft(Items.CRAFTING_TABLE, 1, "pp/pp", 'p', Items.OAK_PLANKS);
    craft(Items.STICK, 4, "p/p", 'p', Items.OAK_PLANKS);
    craft(TinkerTables.pattern.get(), 6, "ps/sp", 'p', Items.OAK_PLANKS, 's', Items.STICK);
    craft(Items.STICK, 4, "p/p", 'p', Items.OAK_PLANKS);
    craft(TinkerTables.pattern.get(), 6, "ps/sp", 'p', Items.OAK_PLANKS, 's', Items.STICK);
    craft(TinkerTables.craftingStation.get(), 1, "p/w", 'p', TinkerTables.pattern.get(), 'w', Items.CRAFTING_TABLE);
    close();
    place(TinkerTables.craftingStation.get(), table.below());
    selectEmpty();
    open(table);
    craft(TinkerTables.partBuilder.get(), 1, "pp/ww", 'p', TinkerTables.pattern.get(), 'w', Items.OAK_PLANKS);
    craft(TinkerTables.tinkerStation.get(), 1, "ppp/w w/w w", 'p', TinkerTables.pattern.get(), 'w', Items.OAK_PLANKS);
    shot("survival_station");
    close();
    place(TinkerTables.partBuilder.get(), builder.below());
    place(TinkerTables.tinkerStation.get(), station.below());
    selectEmpty();

    // first tool
    open(builder);
    part(Items.COBBLESTONE, TinkerToolParts.pickHead.get());
    part(Items.OAK_PLANKS, TinkerToolParts.toolHandle.get());
    part(Items.OAK_PLANKS, TinkerToolParts.toolBinding.get());
    close();
    open(station);
    double[] corner = corner();
    for (int row = 0; row < 7 && !layout().equals("Pickaxe"); row++) {
      for (int col = 0; col < 5 && !layout().equals("Pickaxe"); col++) {
        click(corner[0] - 12 - 22 * col, corner[1] + 14 + 22 * row);
      }
    }
    check(layout().equals("Pickaxe"), "Pickaxe button was not found, " + layout());
    for (IMaterialItem part : new IMaterialItem[]{TinkerToolParts.pickHead.get(), TinkerToolParts.toolHandle.get(), TinkerToolParts.toolBinding.get()}) {
      shiftClick(player(part));
    }
    context.waitTicks(4);
    shot("survival_pickaxe");
    shiftClick(result());
    check(count(TinkerTools.pickaxe.get()) == 1, "Pickaxe was not made");
    close();
    // mine with it
    int pick = onPlayer(p -> {
      for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).is(TinkerTools.pickaxe.get())) return i;
      return -1;
    });
    check(pick >= 0, "Pickaxe is not in the hotbar");
    context.getInput().pressKey(options -> options.keyHotbarSlots[pick]);
    BlockPos stone = origin.offset(0, 1, -2);
    set(stone, "iron_ore");
    context.getInput().lookAt(stone);
    context.waitTicks(3);
    context.getInput().holdKeyFor(options -> options.keyAttack, 80);
    context.waitTicks(20);
    int damage = onPlayer(p -> ToolStack.from(p.getMainHandItem()).getDamage());
    System.out.println("[mouse] mined, tool damage " + damage + " raw iron " + game.getServer().computeOnServer(server -> server.overworld().getBlockState(stone).isAir()));
    check(damage == 1 && game.getServer().computeOnServer(server -> server.overworld().getBlockState(stone).isAir()), "Block was not mined");
    selectEmpty();

    // grout, then a real furnace for the first brick
    open(table);
    for (int i = 0; i < 2; i++) craft(TinkerSmeltery.grout.get(), 2, "csg", 'c', Items.CLAY_BALL, 's', Items.SAND, 'g', Items.GRAVEL);
    craft(Items.FURNACE, 1, "ccc/c c/ccc", 'c', Items.COBBLESTONE);
    close();
    BlockPos furnace = origin.offset(3, 0, 0);
    place(Items.FURNACE, furnace.below());
    selectEmpty();
    open(furnace);
    shiftClick(player(TinkerSmeltery.grout.get()));
    shiftClick(player(Items.COAL));
    context.waitTicks(210);
    shiftClick(slot -> slot.index == 2);
    int bricks = count(TinkerSmeltery.searedBrick.get());
    check(bricks >= 1, "Furnace made " + bricks + " bricks");
    // the rest takes minutes
    click(index(1));
    click(slot -> isPlayer(slot) && slot.getItem().isEmpty());
    close();
    // the ones left would fill the inventory
    for (String name : new String[]{"clay_ball", "sand", "gravel", "cobblestone", "oak_log", "oak_planks", "stick", "raw_iron", "tconstruct:seared_brick"}) command("clear @a " + name);
    give(new ItemStack(TinkerSmeltery.searedBrick.get(), 64));

    open(table);
    craft(TinkerSmeltery.searedHeater.get(), 1, "bbb/b b/bbb", 'b', TinkerSmeltery.searedBrick.get());
    give(new ItemStack(TinkerSmeltery.searedTank.get(TankType.FUEL_GAUGE)));
    craft(TinkerSmeltery.searedMelter.get(), 1, "bgb/bbb", 'b', TinkerSmeltery.searedBrick.get(), 'g', TinkerSmeltery.searedTank.get(TankType.FUEL_GAUGE));
    craft(TinkerSmeltery.searedTable.get(), 1, "bbb/b b/b b", 'b', TinkerSmeltery.searedBrick.get());
    craft(TinkerSmeltery.searedFaucet.get(), 1, "b b/ b ", 'b', TinkerSmeltery.searedBrick.get());
    close();
    command("tp @a %d %d %d 180 30".formatted(origin.getX() + 1, origin.getY(), origin.getZ()));
    context.waitTicks(10);
    place(TinkerSmeltery.searedHeater.get(), melter.below(2));
    place(TinkerSmeltery.searedMelter.get(), melter.below());
    place(TinkerSmeltery.searedTable.get(), casting.below());
    // the faucet goes at the side of the melter
    set(casting.above(), "tconstruct:seared_faucet[facing=west]");
    selectEmpty();
    open(melter.below());
    shiftClick(player(Items.COAL));
    close();
    open(melter);
    shot("survival_melter");
    shiftClick(player(Items.RAW_COPPER));
    close();
    for (int i = 0; i < 60 && this.<ITankBlockEntity, Integer>read(melter, be -> be.getTank().getFluidAmount()) < 90; i++) context.waitTicks(20);
    int copper = this.<ITankBlockEntity, Integer>read(melter, be -> be.getTank().getFluidAmount());
    System.out.println("[mouse] melted copper " + copper);
    shot("survival_melted");
    check(copper >= 90, "Copper was not melted");
    // cast in the hand, one click for the table and another for the faucet
    withPlayer(p -> p.getInventory().setItem(8, new ItemStack(TinkerSmeltery.ingotCast.get())));
    context.getInput().pressKey(options -> options.keyHotbarSlots[8]);
    open(casting);
    check(count(TinkerSmeltery.ingotCast.get()) == 0, "Cast is still in the hand");
    // the faucet is small and next to the melter
    context.getInput().lookAt(casting.above());
    aim(casting.getX() + 0.85, casting.getY() + 1.45, casting.getZ() + 0.5);
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(10);
    shot("survival_pouring");
    System.out.println("[mouse] melter client " + context.computeOnClient(client -> ((ITankBlockEntity) client.level.getBlockEntity(melter)).getTank().getFluidAmount()) + " server " + this.<ITankBlockEntity, Integer>read(melter, be -> be.getTank().getFluidAmount()));
    context.waitTicks(160);
    shot("survival_casting");
    check(this.<CastingBlockEntity, Boolean>read(casting, be -> be.getItem(CastingBlockEntity.OUTPUT).is(Items.COPPER_INGOT)), "Ingot was not cast");
    open(casting);
    check(count(Items.COPPER_INGOT) == 1, "Ingot was not taken");
    // a smeltery, with something inside to save
    BlockPos min = origin.offset(-9, 0, 0);
    command("fill %d %d %d %d %d %d tconstruct:seared_bricks hollow".formatted(min.getX(), min.getY(), min.getZ(), min.getX() + 4, min.getY() + 2, min.getZ() + 4));
    command("fill %d %d %d %d %d %d air".formatted(min.getX() + 1, min.getY() + 2, min.getZ() + 1, min.getX() + 3, min.getY() + 2, min.getZ() + 3));
    set(min.offset(1, 1, 0), "tconstruct:seared_fuel_tank");
    set(min.offset(2, 1, 0), "tconstruct:smeltery_controller[facing=north]");
    this.<ITankBlockEntity>with(min.offset(1, 1, 0), be -> be.getTank().fill(new slimeknights.mantle.platform.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 4000), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE));
    context.waitTicks(20);
    this.<HeatingStructureBlockEntity>with(min.offset(2, 1, 0), be -> {
      check(be.getStructure() != null, "Smeltery is not valid");
      be.getMeltingInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
      be.getMeltingInventory().setStackInSlot(1, new ItemStack(Items.GOLD_INGOT));
    });
    context.waitTicks(300);
    System.out.println("[mouse] survival " + state());
    check(state().contains("molten_iron 90") && state().contains("molten_gold 90"), "Smeltery did not melt");
  }

  private void selectEmpty() {
    int slot = onPlayer(p -> {
      for (int i = 0; i < 9; i++) if (p.getInventory().getItem(i).isEmpty()) return i;
      return -1;
    });
    if (slot < 0) {
      withPlayer(p -> {
        ItemStack stack = p.getInventory().removeItemNoUpdate(8);
        p.getInventory().setItem(35, stack);
      });
    }
    int select = slot < 0 ? 8 : slot;
    context.getInput().pressKey(options -> options.keyHotbarSlots[select]);
    context.waitTicks(3);
  }
}
