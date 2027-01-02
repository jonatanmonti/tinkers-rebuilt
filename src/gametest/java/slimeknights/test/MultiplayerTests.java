package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.mantle.platform.legacy.RecipeLookup;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.gadgets.entity.shuriken.ShurikenEntityBase;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectManager;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.layout.StationSlotLayoutLoader;
import slimeknights.tconstruct.library.tools.leveling.ToolLeveling;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.CraftingStationBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

/** Opens a world to the network, and a second copy of the game which joins it */
class MultiplayerTests {
  private static final int PORT = 25599;
  private static final BlockPos STATION = new BlockPos(0, -60, 2);
  private static final BlockPos MELTER = new BlockPos(3, -59, 1);
  private static final BlockPos CRAFTING = new BlockPos(0, -60, -2);
  private static final BlockPos STONE = new BlockPos(-2, -60, 1);

  private MultiplayerTests() {}

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
    System.out.println("MULTI bien: " + message.replace(" not ", " "));
  }

  /** Opens the world and starts the other game */
  static void host(ClientGameTestContext context) {
    try (TestSingleplayerContext game = context.worldBuilder().create()) {
      var server = game.getServer();
      var connection = game.getConnection();
      server.runOnServer(s -> {
        // the test players have no account
        s.setUsesAuthentication(false);
        // same as opening it to LAN, but just for this computer
        s.getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), PORT);
      });
      context.setScreen(() -> null);
      Path folder = Path.of("multi").toAbsolutePath();
      Files.createDirectories(folder);
      Files.write(folder.resolve("server.txt"), server.<List<String>,RuntimeException>computeOnServer(s -> DedicatedTests.describe(s.overworld())));
      server.runCommand("fill -8 -60 -8 8 -54 8 air");
      server.runCommand("setblock 0 -60 2 tconstruct:tinker_station");
      server.runCommand("setblock 0 -60 -2 tconstruct:crafting_station");
      server.runCommand("setblock 3 -60 1 tconstruct:seared_fuel_tank");
      server.runCommand("setblock 3 -59 1 tconstruct:seared_melter[facing=west]");
      server.runCommand("setblock -2 -60 1 stone");
      server.runCommand("fill -3 -60 5 3 -58 5 tconstruct:clear_glass");
      server.runOnServer(s -> {
        ServerLevel level = s.overworld();
        CraftingStationBlockEntity crafting = (CraftingStationBlockEntity)level.getBlockEntity(CRAFTING);
        for (int i = 0; i < 9; i++) {
          if (i != 4) crafting.setItem(i, new ItemStack(Items.OAK_PLANKS));
        }
        TinkerStationBlockEntity station = (TinkerStationBlockEntity)level.getBlockEntity(STATION);
        station.setItem(1, TinkerToolParts.pickHead.get().withMaterial(MaterialIds.iron));
        station.setItem(2, TinkerToolParts.toolHandle.get().withMaterial(MaterialIds.wood));
        station.setItem(3, TinkerToolParts.toolBinding.get().withMaterial(MaterialIds.wood));
        ((ITankBlockEntity)level.getBlockEntity(MELTER.below())).getTank().fill(new FluidStack(Fluids.LAVA, 2000), FluidAction.EXECUTE);
        ((MelterBlockEntity)level.getBlockEntity(MELTER)).getItemHandler().setStackInSlot(0, new ItemStack(Items.RAW_COPPER));
      });

      Process other = start(folder);
      try {
        // the player gets its things as soon as it joins
        server.waitFor(s -> {
          if (!other.isAlive()) {
            throw new AssertionError("The other game closed with code " + other.exitValue());
          }
          return guest(s) != null;
        }, 6000);
        server.runOnServer(s -> {
          ServerPlayer player = guest(s);
          ItemStack map = MapItem.create(player.level(), 0, 0, (byte)0, true, false);
          player.setItemSlot(EquipmentSlot.HEAD, ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.HELMET), -1, null, "iron", "leather"), "minimap", map));
          player.setItemSlot(EquipmentSlot.CHEST, ClientTests.tool(TinkerTools.plateArmor.get(ArmorType.CHESTPLATE), -1, null, "cobalt", "iron"));
          player.setItemSlot(EquipmentSlot.LEGS, ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.LEGGINGS), -1, null, "iron", "leather"), "shield_strap", new ItemStack(Items.SHIELD)));
          player.getInventory().setItem(8, new ItemStack(TinkerGadgets.quartzShuriken.get(), 5));
        });
        server.runCommand("gamemode survival Player1");
        server.runCommand("tp Player1 0.5 -60 0.5 0 0");
        server.runCommand("gamemode spectator Player0");
        server.runCommand("tp Player0 0.5 -50 -3.5 0 10");
        server.waitFor(s -> Files.exists(folder.resolve("ready")) || !other.isAlive(), 6000);
        check(other.isAlive(), "the first player finished its checks, not closed");
        server.runCommand("tp Player0 0.5 -59 -3.5 0 10");
        server.runCommand("tp Player1 0.5 -60 0.5 180 0");
        context.waitTicks(20);
        connection.waitForChunksRender();
        context.takeScreenshot("multi_other_player");
        context.runOnClient(client -> {
          Player player = client.level.players().stream().filter(p -> p != client.player).findFirst().orElseThrow();
          check(player.getItemBySlot(EquipmentSlot.CHEST).is(TinkerTools.plateArmor.get(ArmorType.CHESTPLATE)), "the armor of the other player did not arrive");
        });
        Files.writeString(folder.resolve("end"), "");
        server.waitFor(s -> !other.isAlive(), 1200);
        check(other.exitValue() == 0, "the other game closed with code " + other.exitValue());
      } finally {
        other.destroy();
      }
    } catch (IOException e) {
      throw new AssertionError(e);
    }
  }

  /** Finds the player from the other game */
  @Nullable
  private static ServerPlayer guest(MinecraftServer server) {
    return server.getPlayerList().getPlayers().stream().filter(player -> !server.isSingleplayerOwner(player.nameAndId())).findFirst().orElse(null);
  }

  /** Starts another copy of this game, with the same mods but its own folder */
  private static Process start(Path folder) throws IOException {
    Path game = folder.resolve("game");
    Files.createDirectories(game);
    for (String marker : List.of("ready", "end")) {
      Files.deleteIfExists(folder.resolve(marker));
    }
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    String main = System.getProperty("sun.java.command");
    System.out.println("MULTI comando " + main);
    command.addAll(List.of(main.split(" ")));
    command.addAll(List.of("--username", "Player1"));
    ProcessBuilder builder = new ProcessBuilder(command).directory(game.toFile()).redirectErrorStream(true).redirectOutput(new File(folder.toFile(), "game.log"));
    builder.environment().put("TC_TESTS", "join");
    builder.environment().put("TC_FOLDER", folder.toString());
    return builder.start();
  }

  /** Checks that the client knows the same as the server */
  private static void compare(Path folder, List<String> client) throws IOException {
    List<String> server = Files.readAllLines(folder.resolve("server.txt"));
    List<String> missing = new ArrayList<>(server);
    missing.removeAll(new java.util.HashSet<>(client));
    List<String> extra = new ArrayList<>(client);
    extra.removeAll(new java.util.HashSet<>(server));
    System.out.println("MULTI datos servidor " + server.size() + ", jugador " + client.size() + ", distintos " + missing.size());
    missing.stream().limit(15).forEach(line -> System.out.println("MULTI servidor " + line));
    extra.stream().limit(15).forEach(line -> System.out.println("MULTI jugador  " + line));
    check(missing.isEmpty() && extra.isEmpty(), "the data of the server did not arrive");
  }

  /** Runs in the second game: joins the server and plays with only what it sends */
  /** The commands of the server and those of the client, connected to a server */
  private static void commands(ClientGameTestContext context, Path folder) throws IOException {
    Files.writeString(folder.resolve("op"), "");
    context.waitFor(client -> client.player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER), 400);
    context.waitTicks(5);
    CommandTests tests = new CommandTests(context, null);
    tests.check("tconstruct generate melting_recipes minecraft:crafting", "Successfully generated");
    tests.check("tconstruct generate hidden_fluids_tag", "Successfully added");
    tests.check("tconstruct generate part_textures all tconstruct:cobalt", "Successfully generated");
    tests.check("mantle tags view minecraft:item c:ingots", "tconstruct:cobalt_ingot");
    tests.check("mantle tags for id tconstruct:materials tconstruct:iron", "tconstruct:");
    tests.check("mantle tags dump minecraft:block", "minecraft:block");
    tests.check("mantle tags add minecraft:item c:ingots minecraft:dirt", "SlimeKnightsGenerated");
    tests.check("mantle sources data recipe tconstruct:tables/pattern", "tconstruct");
    tests.check("mantle sources assets path tconstruct:lang/es_es.json", "* tconstruct");
    tests.check("mantle hunger set @s 10 4", "10");
    tests.check("mantle hunger add @s 10 4", "+10");
    tests.check("mantle harvest_tiers list", "minecraft:wood");
    tests.check("mantle harvest_tiers save", "item_tier_ordering");
    tests.check("mantle clear_book_cache tconstruct:nada", "tconstruct:nada");
    tests.export("mantle book export_images tconstruct:materials_and_you 2", 6000);
    EverythingTests.finish();
  }

  static void join(ClientGameTestContext context) {
    Path folder = Path.of(System.getenv("TC_FOLDER"));
    context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client, ServerAddress.parseString("127.0.0.1:" + PORT), new ServerData("test", "127.0.0.1:" + PORT, ServerData.Type.OTHER), false, null));
    context.waitFor(client -> client.player != null && client.level != null && client.gui.screen() == null && client.player.getItemBySlot(EquipmentSlot.CHEST).is(TinkerTools.plateArmor.get(ArmorType.CHESTPLATE)), 2400);
    context.waitTicks(60);
    try {
      compare(folder, context.computeOnClient(client -> DedicatedTests.describe(client.level)));
      context.takeScreenshot("multi_join");

      // build the pickaxe in the station
      int slot = craft(context, STATION, TinkerTools.pickaxe.get());
      check(slot >= 0 && slot < 9, "the pickaxe was not in the hotbar, slot " + slot);

      // mine with it
      context.runOnClient(client -> client.player.getInventory().setSelectedSlot(slot));
      context.getInput().lookAt(STONE);
      context.waitTicks(20);
      context.getInput().holdKeyFor(options -> options.keyAttack, 40);
      context.waitTicks(10);
      context.takeScreenshot("multi_mine");
      check(context.computeOnClient(client -> client.level.getBlockState(STONE).isAir()), "the stone was not mined");
      context.runOnClient(client -> {
        ItemStack stack = client.player.getInventory().getItem(slot);
        System.out.println("MULTI pico " + stack + " daño " + stack.getDamageValue() + " de " + stack.getMaxDamage() + " " + stack.getComponentsPatch());
        check(stack.getDamageValue() > 0, "the pickaxe was not damaged");
        long experience = ToolLeveling.getExperience(ToolStack.from(stack).getPersistentData());
        check(experience > 0, "the experience did not arrive, " + experience);
      });

      // a vanilla recipe in our crafting table
      check(craft(context, CRAFTING, Items.CHEST) >= 0, "the chest was not crafted");

      // the tank and heat of the melter arrive
      context.getInput().lookAt(MELTER);
      context.waitTicks(3);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(20);
      context.takeScreenshot("multi_melter");
      context.runOnClient(client -> check(!((MelterBlockEntity)client.level.getBlockEntity(MELTER)).getTank().getFluid().isEmpty(), "the melted copper did not arrive"));
      context.runOnClient(client -> client.player.closeContainer());
      context.waitTicks(5);

      // throw a shuriken up
      context.runOnClient(client -> client.player.getInventory().setSelectedSlot(8));
      context.getInput().lookAt(0, -80);
      context.waitTicks(5);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(4);
      context.takeScreenshot("multi_shuriken");
      context.runOnClient(client -> {
        ShurikenEntityBase shuriken = null;
        for (var entity : client.level.entitiesForRendering()) {
          if (entity instanceof ShurikenEntityBase found) {
            shuriken = found;
          }
        }
        check(shuriken != null && shuriken.getItem().is(TinkerGadgets.quartzShuriken.get()), "the shuriken did not arrive");
      });
      commands(context, folder);
      if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("jei")) {
        JeiTests.waitForJei(context);
        context.runOnClient(client -> JeiTests.counts().forEach((type, count) -> System.out.println("MULTI JEI " + type + " " + count)));
        JeiTests.waitForJei(context);
        context.runOnClient(client -> JeiTests.show());
        context.waitTicks(10);
        context.takeScreenshot("multi_jei");
        context.setScreen(() -> null);
        context.waitTicks(3);
      } else {
        System.out.println("MULTI sin JEI");
      }
      Files.writeString(folder.resolve("ready"), "");
      context.waitFor(client -> Files.exists(folder.resolve("end")), 2400);
      context.takeScreenshot("multi_end");
      context.runOnClient(client -> client.disconnectFromWorld(net.minecraft.network.chat.Component.literal("end")));
      context.waitFor(client -> client.level == null, 200);
      context.setScreen(TitleScreen::new);
    } catch (IOException e) {
      throw new AssertionError(e);
    }
  }

  /** Takes the result from a table, returning the slot of the player that got it */
  private static int craft(ClientGameTestContext context, BlockPos pos, Item item) {
    context.getInput().lookAt(pos);
    context.waitTicks(3);
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(20);
    context.takeScreenshot("multi_craft_" + BuiltInRegistries.ITEM.getKey(item).getPath());
    context.runOnClient(client -> {
      Slot result = client.player.containerMenu.slots.stream().filter(slot -> slot.getItem().is(item)).findFirst().orElseThrow(() -> new AssertionError("no " + item + " in " + client.player.containerMenu));
      client.gameMode.handleContainerInput(client.player.containerMenu.containerId, result.index, 0, ContainerInput.QUICK_MOVE, client.player);
    });
    context.waitTicks(20);
    context.runOnClient(client -> client.player.closeContainer());
    context.waitTicks(5);
    return context.computeOnClient(client -> find(client, stack -> stack.is(item)));
  }

  private static int find(Minecraft client, java.util.function.Predicate<ItemStack> filter) {
    for (int i = 0; i < 36; i++) {
      if (filter.test(client.player.getInventory().getItem(i))) {
        return i;
      }
    }
    return -1;
  }
}
