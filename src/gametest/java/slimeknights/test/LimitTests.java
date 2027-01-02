package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.recipe.melting.IDisplayableMeltingRecipe;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Function;

/** What happens when something runs out, fills up, breaks or is saved in the middle */
class LimitTests extends EverythingTests {
  private static final int LAYER = 9 * 90 * 12;

  private LimitTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    LimitTests tests = new LimitTests(context, game, origin);
    tests.command("gamemode creative @a");
    tests.command("gamerule spawn_mobs false");
    tests.command("forceload add %d %d %d %d".formatted(origin.getX(), origin.getZ(), origin.getX() + 80, origin.getZ() + 80));
    context.waitTicks(20);
    boolean onlyPouring = "canillas".equals(System.getenv("TC_SOLO"));
    if (onlyPouring) {
      tests.pouring();
      game.close();
      finish();
      return;
    }
    tests.fullTank();
    tests.fuel();
    tests.broken();
    tests.size();
    tests.pouring();
    tests.hoppers();
    tests.fuels();
    tests.byproducts();
    tests = tests.reopen();
    tests.game.close();
    finish();
  }

  // helpers

  private BlockPos place(int i) {
    return origin.offset(4 + (i % 8) * 9, 0, 4 + (i / 8) * 9);
  }

  private static BlockPos controller(BlockPos min) {
    return min.offset(2, 1, 0);
  }

  private static <T> T at(MinecraftServer server, BlockPos pos) {
    @SuppressWarnings("unchecked") T be = (T)server.overworld().getBlockEntity(pos);
    check(be != null, "Nothing at " + pos);
    return be;
  }

  private static HeatingStructureBlockEntity smeltery(MinecraftServer server, BlockPos min) {
    return at(server, controller(min));
  }

  private static int amount(HeatingStructureBlockEntity be, Fluid fluid) {
    int amount = 0;
    for (int t = 0; t < be.getTank().getTanks(); t++) if (be.getTank().getFluidInTank(t).getFluid() == fluid) amount += be.getTank().getFluidInTank(t).getAmount();
    return amount;
  }

  private static int total(HeatingStructureBlockEntity be) {
    int amount = 0;
    for (int t = 0; t < be.getTank().getTanks(); t++) amount += be.getTank().getFluidInTank(t).getAmount();
    return amount;
  }

  private static int items(HeatingStructureBlockEntity be) {
    int count = 0;
    for (int i = 0; i < be.getMeltingInventory().getSlots(); i++) count += be.getMeltingInventory().getStackInSlot(i).getCount();
    return count;
  }

  private void does(java.util.function.Consumer<MinecraftServer> action) {
    game.getServer().runOnServer(action::accept);
  }

  private void test(String name, Function<MinecraftServer, String> check) {
    String error = game.getServer().computeOnServer(check::apply);
    result("limites", name, error);
    say("limite " + name + ": " + (error == null ? "bien" : error));
  }

  private static String equal(String what, Object expected, Object found) {
    return expected.equals(found) ? null : what + ": esperaba " + expected + " y hay " + found;
  }

  private static Fluid iron() {
    return TinkerFluids.moltenIron.get();
  }

  // tests

  private void fullTank() {
    clean();
    BlockPos min = place(0);
    BlockPos melter = place(1).above();
    does(server -> smeltery(server.overworld(), min));
    context.waitTicks(40);
    does(server -> {
      HeatingStructureBlockEntity be = smeltery(server, min);
      // room for one ingot and a half
      be.getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), be.getTank().getCapacity() - 135), FluidAction.EXECUTE);
      for (int i = 0; i < 4; i++) be.getMeltingInventory().setStackInSlot(i, new ItemStack(Items.IRON_INGOT));
      ServerLevel level = server.overworld();
      level.setBlock(melter.below(), BuiltInRegistries.BLOCK.getValue(id("seared_fuel_tank")).defaultBlockState(), 3);
      this.<ITankBlockEntity>tank(server, melter.below()).getTank().setFluid(new FluidStack(TinkerFluids.blazingBlood.get(), 4000));
      level.setBlock(melter, TinkerSmeltery.searedMelter.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.controller.MelterBlock.IN_STRUCTURE, true), 3);
      MelterBlockEntity small = at(server, melter);
      small.getTank().setFluid(new FluidStack(iron(), 90 * 24 - 100));
      for (int i = 0; i < 3; i++) small.getItemHandler().setStackInSlot(i, new ItemStack(Items.IRON_INGOT));
    });
    context.waitTicks(600);
    test("fundicion llena: derrite lo que entra y guarda lo demas", server -> {
      HeatingStructureBlockEntity be = smeltery(server, min);
      if (total(be) > be.getTank().getCapacity()) return "se paso del limite " + total(be);
      String error = equal("hierro", 90, amount(be, iron()));
      return error != null ? error : equal("lingotes sin derretir", 3, items(be));
    });
    test("derretidor lleno: derrite lo que entra y guarda lo demas", server -> {
      MelterBlockEntity be = at(server, melter);
      int left = 0;
      for (int i = 0; i < 3; i++) left += be.getItemHandler().getStackInSlot(i).getCount();
      String error = equal("liquido", 90 * 23 - 10 + 90, be.getTank().getFluidAmount());
      return error != null ? error : equal("lingotes", 2, left);
    });
    does(server -> smeltery(server, min).getTank().drain(new FluidStack(TinkerFluids.moltenGold.get(), 1000), FluidAction.EXECUTE));
    context.waitTicks(400);
    test("al hacer lugar sigue derritiendo", server -> equal("hierro", 360, amount(smeltery(server, min), iron())));
    test("liquido de mas no entra", server -> {
      HeatingStructureBlockEntity be = smeltery(server, min);
      int space = be.getTank().getRemainingSpace();
      return equal("aceptado", space, be.getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), space + 500), FluidAction.EXECUTE));
    });
  }

  private <T> T tank(MinecraftServer server, BlockPos pos) {
    return at(server, pos);
  }

  private static net.minecraft.resources.Identifier id(String name) {
    return slimeknights.tconstruct.TConstruct.getResource(name);
  }

  private void fuel() {
    clean();
    BlockPos none = place(0), little = place(1), cold = place(2);
    does(server -> {
      for (BlockPos min : List.of(none, little, cold)) smeltery(server.overworld(), min);
      this.<ITankBlockEntity>tank(server, none.offset(1, 1, 0)).getTank().setFluid(FluidStack.EMPTY);
      this.<ITankBlockEntity>tank(server, little.offset(1, 1, 0)).getTank().setFluid(new FluidStack(Fluids.LAVA, 50));
      this.<ITankBlockEntity>tank(server, cold.offset(1, 1, 0)).getTank().setFluid(new FluidStack(Fluids.LAVA, 4000));
    });
    context.waitTicks(40);
    does(server -> {
      for (int i = 0; i < 9; i++) smeltery(server, none).getMeltingInventory().setStackInSlot(i, new ItemStack(Items.IRON_BLOCK));
      for (int i = 0; i < 9; i++) smeltery(server, little).getMeltingInventory().setStackInSlot(i, new ItemStack(Items.IRON_BLOCK));
      smeltery(server, cold).getMeltingInventory().setStackInSlot(0, new ItemStack(Items.NETHERITE_SCRAP));
      smeltery(server, cold).getMeltingInventory().setStackInSlot(1, new ItemStack(Items.IRON_INGOT));
    });
    context.waitTicks(500);
    test("sin combustible no derrite ni pierde nada", server -> total(smeltery(server, none)) != 0 ? "derritio" : equal("bloques", 9, items(smeltery(server, none))));
    test("se acaba el combustible a mitad: frena y no pierde nada", server -> {
      HeatingStructureBlockEntity be = smeltery(server, little);
      int left = this.<ITankBlockEntity>tank(server, little.offset(1, 1, 0)).getTank().getFluidAmount();
      return left != 0 ? "queda lava " + left : equal("bloques y hierro", 9 * 810, items(be) * 810 + amount(be, iron()));
    });
    test("la lava no alcanza para la netherita", server -> {
      HeatingStructureBlockEntity be = smeltery(server, cold);
      return !be.getMeltingInventory().getStackInSlot(0).is(Items.NETHERITE_SCRAP) ? "se derritio" : equal("hierro", 90, amount(be, iron()));
    });
    does(server -> {
      for (BlockPos min : List.of(none, little)) this.<ITankBlockEntity>tank(server, min.offset(1, 1, 0)).getTank().setFluid(new FluidStack(Fluids.LAVA, 4000));
    });
    command("tick rate 100");
    context.waitTicks(1200);
    command("tick rate 20");
    test("al cargar combustible arranca", server -> equal("hierro", 9 * 810, amount(smeltery(server, none), iron())));
    test("al recargar combustible sigue", server -> equal("hierro", 9 * 810, amount(smeltery(server, little), iron())));
  }

  private void broken() {
    clean();
    BlockPos wall = place(0), tank = place(1), whole = place(2), inside = place(3);
    List<BlockPos> all = List.of(wall, tank, whole, inside);
    does(server -> all.forEach(min -> smeltery(server.overworld(), min)));
    context.waitTicks(40);
    does(server -> all.forEach(min -> {
      HeatingStructureBlockEntity be = smeltery(server, min);
      be.getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), 900), FluidAction.EXECUTE);
      for (int i = 0; i < 5; i++) be.getMeltingInventory().setStackInSlot(i, new ItemStack(Items.IRON_BLOCK));
    }));
    context.waitTicks(60);
    does(server -> {
      ServerLevel level = server.overworld();
      level.destroyBlock(wall.offset(4, 1, 2), false);
      level.destroyBlock(tank.offset(1, 1, 0), false);
      level.destroyBlock(controller(whole), true);
      level.setBlock(inside.offset(2, 1, 2), Blocks.STONE.defaultBlockState(), 3);
    });
    context.waitTicks(300);
    for (BlockPos min : List.of(wall, tank, inside)) {
      String name = min == wall ? "pared rota" : min == tank ? "tanque de combustible roto" : "piedra puesta adentro";
      test(name + " a mitad: se apaga y guarda todo", server -> {
        HeatingStructureBlockEntity be = smeltery(server, min);
        if (be.getBlockState().getValue(slimeknights.tconstruct.smeltery.block.controller.ControllerBlock.ACTIVE)) return "sigue prendida";
        return equal("oro, bloques y hierro", 900 + 5 * 810, amount(be, TinkerFluids.moltenGold.get()) + items(be) * 810 + amount(be, iron()));
      });
    }
    test("controlador roto a mitad: suelta los bloques", server -> {
      int blocks = 0, controllers = 0;
      for (ItemEntity item : server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(controller(whole)).inflate(4))) {
        if (item.getItem().is(Items.IRON_BLOCK)) blocks += item.getItem().getCount();
        if (item.getItem().is(TinkerSmeltery.smelteryController.get().asItem())) controllers++;
      }
      return controllers != 1 ? "no solto el controlador" : equal("bloques", 5, blocks);
    });
    does(server -> {
      ServerLevel level = server.overworld();
      level.setBlock(wall.offset(4, 1, 2), BuiltInRegistries.BLOCK.getValue(id("seared_bricks")).defaultBlockState(), 3);
      level.setBlock(tank.offset(1, 1, 0), BuiltInRegistries.BLOCK.getValue(id("seared_fuel_tank")).defaultBlockState(), 3);
      this.<ITankBlockEntity>tank(server, tank.offset(1, 1, 0)).getTank().setFluid(new FluidStack(TinkerFluids.blazingBlood.get(), 4000));
      level.setBlock(inside.offset(2, 1, 2), Blocks.AIR.defaultBlockState(), 3);
    });
    command("tick rate 100");
    context.waitTicks(800);
    command("tick rate 20");
    for (BlockPos min : List.of(wall, tank, inside)) {
      String name = min == wall ? "la pared" : min == tank ? "el tanque" : "el interior";
      test("al reparar " + name + " termina", server -> equal("hierro", 5 * 810, amount(smeltery(server, min), iron())));
    }
  }

  private void size() {
    clean();
    BlockPos min = place(0);
    does(server -> smeltery(server.overworld(), min));
    context.waitTicks(40);
    test("capacidad de la fundicion", server -> equal("de 3x3x2", LAYER * 2, smeltery(server, min).getTank().getCapacity()));
    ring(min, 3, true);
    context.waitTicks(400);
    test("al agrandarla crece", server -> equal("de 3x3x3", LAYER * 3, smeltery(server, min).getTank().getCapacity()));
    does(server -> {
      HeatingStructureBlockEntity be = smeltery(server, min);
      be.getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), LAYER * 3), FluidAction.EXECUTE);
      for (int i = 0; i < 27; i++) be.getMeltingInventory().setStackInSlot(i, new ItemStack(Items.NETHERITE_INGOT));
    });
    context.waitTicks(10);
    ring(min, 3, false);
    context.waitTicks(100);
    test("al achicarla suelta los objetos que no entran", server -> {
      HeatingStructureBlockEntity be = smeltery(server, min);
      int dropped = server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(controller(min)).inflate(5)).stream().filter(item -> item.getItem().is(Items.NETHERITE_INGOT)).mapToInt(item -> item.getItem().getCount()).sum();
      String error = equal("casillas", 18, be.getMeltingInventory().getSlots());
      if (error != null) return error;
      error = equal("capacidad", LAYER * 2, be.getTank().getCapacity());
      return error != null ? error : equal("lingotes adentro y afuera", 27, items(be) + dropped);
    });
  }

  private void ring(BlockPos min, int y, boolean put) {
    does(server -> {
      for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (x == 0 || x == 4 || z == 0 || z == 4) server.overworld().setBlock(min.offset(x, y, z), put ? BuiltInRegistries.BLOCK.getValue(id("seared_bricks")).defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
    });
  }

  /** Tank, faucet and table */
  private void tap(BlockPos table, String block, FluidStack fluid) {
    set(table, block);
    set(table.above().south(), "tconstruct:seared_ingot_tank");
    set(table.above(), "tconstruct:seared_faucet[facing=north]");
    does(server -> this.<ITankBlockEntity>tank(server, table.above().south()).getTank().setFluid(fluid));
  }

  private void pouring() {
    clean();
    BlockPos little = place(0), full = place(1), cut = place(2), redstone = place(3), channel = place(4), tableGone = place(5);
    does(server -> {});
    tap(little, "tconstruct:seared_basin", new FluidStack(iron(), 500));
    tap(full, "tconstruct:seared_table", new FluidStack(iron(), 1000));
    tap(cut, "tconstruct:seared_basin", new FluidStack(iron(), 2000));
    tap(redstone, "tconstruct:seared_table", new FluidStack(iron(), 1000));
    tap(tableGone, "tconstruct:seared_basin", new FluidStack(iron(), 2000));
    // faucet over a channel which goes to two tables
    tap(channel, "tconstruct:seared_channel[powered=false,down=false,north=out,west=out]", new FluidStack(iron(), 1000));
    set(channel.north(), "tconstruct:seared_channel[powered=false,down=true,south=in]");
    set(channel.west(), "tconstruct:seared_channel[powered=false,down=true,east=in]");
    set(channel.north().below(), "tconstruct:seared_table");
    set(channel.west().below(), "tconstruct:seared_table");
    // once more with everything placed, as each one closes the sides with nothing next to them
    set(channel, "tconstruct:seared_channel[powered=false,down=false,north=out,west=out]");
    set(channel.north(), "tconstruct:seared_channel[powered=false,down=true,south=in]");
    set(channel.west(), "tconstruct:seared_channel[powered=false,down=true,east=in]");
    context.waitTicks(5);
    does(server -> {
      for (BlockPos pos : List.of(channel, channel.north(), channel.west())) say("canaleta " + server.overworld().getBlockState(pos));
    });
    context.waitTicks(10);
    does(server -> {
      for (BlockPos pos : List.of(full, redstone, channel.north().below(), channel.west().below())) this.<CastingBlockEntity>tank(server, pos).setItem(0, new ItemStack(TinkerSmeltery.ingotCast.get()));
      for (BlockPos pos : List.of(little, full, cut, channel, tableGone)) this.<FaucetBlockEntity>tank(server, pos.above()).activate();
    });
    set(redstone.above().east(), "redstone_block");
    context.waitTicks(20);
    does(server -> {
      server.overworld().destroyBlock(cut.above().south(), false);
      server.overworld().destroyBlock(tableGone, false);
    });
    context.waitTicks(500);
    test("liquido que no alcanza: espera sin perderlo", server -> {
      CastingBlockEntity be = at(server, little);
      return !be.getItem(1).isEmpty() ? "hizo " + be.getItem(1) : equal("hierro en la palangana", 500, be.getTank().getFluid().getAmount());
    });
    test("canilla con la mesa llena: no tira liquido", server -> {
      CastingBlockEntity be = at(server, full);
      int left = this.<ITankBlockEntity>tank(server, full.above().south()).getTank().getFluidAmount();
      return !be.getItem(1).is(Items.IRON_INGOT) ? "no hizo el lingote" : equal("hierro que queda", 910, left);
    });
    test("tanque roto mientras vierte: lo servido queda", server -> {
      CastingBlockEntity be = at(server, cut);
      int amount = be.getTank().getFluid().getAmount();
      return amount > 0 && amount < 810 && be.getItem(1).isEmpty() ? null : "hay " + amount + " y " + be.getItem(1);
    });
    test("mesa rota mientras vierte: la canilla frena", server -> {
      int left = this.<ITankBlockEntity>tank(server, tableGone.above().south()).getTank().getFluidAmount();
      return left > 1000 ? null : "queda " + left;
    });
    test("canilla con redstone", server -> this.<CastingBlockEntity>tank(server, redstone).getItem(1).is(Items.IRON_INGOT) ? null : "no vertio");
    does(server -> this.<ITankBlockEntity>tank(server, little.above().south()).getTank().setFluid(new FluidStack(iron(), 400)));
    does(server -> this.<FaucetBlockEntity>tank(server, little.above()).activate());
    for (int i = 0; i < 6; i++) {
      does(server -> this.<FaucetBlockEntity>tank(server, channel.above()).activate());
      context.waitTicks(3);
      if (i == 0) does(server -> {
        for (BlockPos pos : List.of(channel, channel.north(), channel.west())) {
          StringBuilder power = new StringBuilder();
          for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) if (server.overworld().hasSignal(pos.relative(dir), dir)) power.append(' ').append(dir).append('=').append(server.overworld().getBlockState(pos.relative(dir)));
          say("canaleta " + server.overworld().getBlockState(pos) + " " + server.overworld().getBlockEntity(pos).saveWithFullMetadata(server.registryAccess()) + power);
        }
        say("tanque " + this.<ITankBlockEntity>tank(server, channel.above().south()).getTank().getFluidAmount() + " " + server.overworld().getBlockState(channel.above()));
      });
      context.waitTicks(100);
    }
    test("al completar el liquido sale el bloque", server -> this.<CastingBlockEntity>tank(server, little).getItem(1).is(Items.IRON_BLOCK) ? equal("sobra", 90, this.<ITankBlockEntity>tank(server, little.above().south()).getTank().getFluidAmount()) : "hay " + this.<CastingBlockEntity>tank(server, little).getItem(1));
    test("canaletas a dos mesas", server -> {
      ItemStack a = this.<CastingBlockEntity>tank(server, channel.north().below()).getItem(1), b = this.<CastingBlockEntity>tank(server, channel.west().below()).getItem(1);
      return a.is(Items.IRON_INGOT) && b.is(Items.IRON_INGOT) ? null : "hay " + a + " y " + b;
    });
  }

  private void hoppers() {
    clean();
    BlockPos chute = place(0), table = place(1);
    does(server -> {
      smeltery(server.overworld(), chute);
      server.overworld().setBlock(chute.offset(4, 1, 2), BuiltInRegistries.BLOCK.getValue(id("seared_chute")).defaultBlockState(), 3);
    });
    set(chute.offset(5, 1, 2), "hopper[facing=west]");
    tap(table, "tconstruct:seared_table", new FluidStack(iron(), 1000));
    set(table.west(), "hopper[facing=east]");
    set(table.below(), "hopper[facing=down]");
    set(table.below().below(), "chest");
    context.waitTicks(40);
    does(server -> {
      this.<HopperBlockEntity>tank(server, chute.offset(5, 1, 2)).setItem(0, new ItemStack(Items.IRON_INGOT, 10));
      this.<HopperBlockEntity>tank(server, table.west()).setItem(0, new ItemStack(TinkerSmeltery.ingotCast.get(), 1));
    });
    context.waitTicks(40);
    does(server -> this.<FaucetBlockEntity>tank(server, table.above()).activate());
    command("tick rate 100");
    context.waitTicks(900);
    command("tick rate 20");
    test("tolva a la rampa de la fundicion", server -> equal("hierro", 900, amount(smeltery(server, chute), iron())));
    test("tolvas que cargan y vacian la mesa", server -> {
      int count = this.<HopperBlockEntity>tank(server, table.below()).countItem(Items.IRON_INGOT) + this.<net.minecraft.world.level.block.entity.ChestBlockEntity>tank(server, table.below().below()).countItem(Items.IRON_INGOT);
      return equal("lingotes", 1, count);
    });
  }

  /** The three kinds of fuel, the solid one in the heater */
  private void fuels() {
    clean();
    does(server -> {
      for (int i = 0; i < 3; i++) {
        BlockPos pos = place(i);
        server.overworld().setBlock(pos, BuiltInRegistries.BLOCK.getValue(id(i == 2 ? "seared_heater" : "seared_fuel_tank")).defaultBlockState(), 3);
        server.overworld().setBlock(pos.above(), TinkerSmeltery.searedMelter.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.controller.MelterBlock.IN_STRUCTURE, true), 3);
        this.<MelterBlockEntity>tank(server, pos.above()).getItemHandler().setStackInSlot(0, new ItemStack(Items.GOLD_INGOT));
      }
      this.<ITankBlockEntity>tank(server, place(0)).getTank().setFluid(new FluidStack(Fluids.LAVA, 1000));
      this.<ITankBlockEntity>tank(server, place(1)).getTank().setFluid(new FluidStack(TinkerFluids.blazingBlood.get(), 1000));
      var heater = server.overworld().getBlockEntity(place(2)).getCapability(slimeknights.mantle.platform.legacy.ForgeCapabilities.ITEM_HANDLER).orElse(null);
      ItemStack left = heater.insertItem(0, new ItemStack(Items.COAL, 1), false);
      result("limites", "el calentador acepta carbon", left.isEmpty() ? null : "no entro");
    });
    context.waitTicks(800);
    String[] names = {"lava", "sangre ardiente", "carbon en el calentador"};
    for (int i = 0; i < 3; i++) {
      int n = i;
      test("combustible " + names[i], server -> equal("oro", 90, this.<MelterBlockEntity>tank(server, place(n).above()).getTank().getFluidAmount()));
    }
  }

  /** Recipes with more than one fluid give all of them in the foundry */
  private void byproducts() {
    TreeMap<String, List<FluidStack>> outputs = new TreeMap<>();
    TreeMap<String, ItemStack> inputs = new TreeMap<>();
    does(server -> {
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        if (!(holder.value() instanceof IDisplayableMeltingRecipe recipe) || recipe.getOutputWithByproducts().size() < 2 || recipe.getInputs().isEmpty()) continue;
        String name = holder.id().identifier().getPath();
        inputs.put(name, recipe.getInputs().getFirst().copyWithCount(1));
        outputs.put(name, recipe.getOutputWithByproducts().stream().map(list -> list.getFirst()).toList());
      }
    });
    List<String> keys = List.copyOf(inputs.keySet());
    say("recetas con subproductos " + keys.size());
    for (int start = 0; start < keys.size(); start += 64) {
      List<String> part = keys.subList(start, Math.min(keys.size(), start + 64));
      clean();
      does(server -> {
        for (int i = 0; i < part.size(); i++) foundry(server.overworld(), place(i));
      });
      context.waitTicks(40);
      does(server -> {
        for (int i = 0; i < part.size(); i++) smeltery(server, place(i)).getMeltingInventory().setStackInSlot(0, inputs.get(part.get(i)).copy());
      });
      command("tick rate 100");
      waitFor(120, server -> {
        int waiting = 0;
        for (int i = 0; i < part.size(); i++) waiting += items(smeltery(server, place(i)));
        return waiting;
      });
      command("tick rate 20");
      does(server -> {
        for (int i = 0; i < part.size(); i++) {
          HeatingStructureBlockEntity be = smeltery(server, place(i));
          List<String> missing = new ArrayList<>();
          for (FluidStack fluid : outputs.get(part.get(i))) if (amount(be, fluid.getFluid()) < fluid.getAmount()) missing.add(id(fluid.getFluid()) + " " + amount(be, fluid.getFluid()) + "/" + fluid.getAmount());
          result("subproductos en la fundicion chamuscada", part.get(i), missing.isEmpty() ? null : "falta " + missing + " de " + inputs.get(part.get(i)));
        }
      });
    }
  }

  private static void foundry(ServerLevel level, BlockPos min) {
    var bricks = BuiltInRegistries.BLOCK.getValue(id("scorched_bricks")).defaultBlockState();
    for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 0; y < 3; y++) if (y == 0 || x == 0 || x == 4 || z == 0 || z == 4) level.setBlock(min.offset(x, y, z), bricks, 3);
    level.setBlock(min.offset(1, 1, 0), BuiltInRegistries.BLOCK.getValue(id("scorched_fuel_tank")).defaultBlockState(), 3);
    ((ITankBlockEntity)level.getBlockEntity(min.offset(1, 1, 0))).getTank().setFluid(new FluidStack(TinkerFluids.blazingBlood.get(), 4000));
    level.setBlock(controller(min), BuiltInRegistries.BLOCK.getValue(id("foundry_controller")).defaultBlockState(), 3);
  }

  /** Everything half done, saved, opened again and finished */
  private LimitTests reopen() {
    clean();
    BlockPos melt = place(0), alloy = place(1), pour = place(2), cool = place(3), melter = place(4);
    does(server -> {
      smeltery(server.overworld(), melt);
      smeltery(server.overworld(), alloy);
      server.overworld().setBlock(melter, BuiltInRegistries.BLOCK.getValue(id("seared_fuel_tank")).defaultBlockState(), 3);
      this.<ITankBlockEntity>tank(server, melter).getTank().setFluid(new FluidStack(Fluids.LAVA, 4000));
      server.overworld().setBlock(melter.above(), TinkerSmeltery.searedMelter.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.controller.MelterBlock.IN_STRUCTURE, true), 3);
    });
    tap(pour, "tconstruct:seared_basin", new FluidStack(iron(), 1000));
    tap(cool, "tconstruct:seared_basin", new FluidStack(iron(), 1000));
    context.waitTicks(40);
    does(server -> {
      for (int i = 0; i < 9; i++) smeltery(server, melt).getMeltingInventory().setStackInSlot(i, new ItemStack(Items.IRON_BLOCK));
      smeltery(server, alloy).getTank().fill(new FluidStack(TinkerFluids.moltenCopper.get(), 4500), FluidAction.EXECUTE);
      smeltery(server, alloy).getTank().fill(new FluidStack(TinkerFluids.moltenGold.get(), 4500), FluidAction.EXECUTE);
      this.<MelterBlockEntity>tank(server, melter.above()).getItemHandler().setStackInSlot(0, new ItemStack(Items.IRON_BLOCK));
      this.<FaucetBlockEntity>tank(server, cool.above()).activate();
    });
    context.waitTicks(95);
    does(server -> this.<FaucetBlockEntity>tank(server, pour.above()).activate());
    context.waitTicks(15);
    Function<MinecraftServer, String> state = server -> {
      HeatingStructureBlockEntity first = smeltery(server, melt);
      MelterBlockEntity small = at(server, melter.above());
      CastingBlockEntity basin = at(server, cool), other = at(server, pour);
      return "bloques " + items(first) + " calor " + first.getMeltingInventory().getCurrentTime(0) + "/" + first.getMeltingInventory().getRequiredTime(0) + " | rosa " + amount(smeltery(server, alloy), TinkerFluids.moltenRoseGold.get()) + " | derretidor " + small.getItemHandler().getCurrentTime(0) + "/" + small.getItemHandler().getRequiredTime(0) + " | enfriando " + basin.getTimer() + "/" + basin.getCoolingTime() + " " + basin.getTank().getFluid().getAmount() + " | vertiendo " + other.getTank().getFluid().getAmount();
    };
    say("antes de salir: " + game.getServer().computeOnServer(state::apply));
    int[] before = game.getServer().computeOnServer(server -> new int[]{smeltery(server, melt).getMeltingInventory().getCurrentTime(0), amount(smeltery(server, alloy), TinkerFluids.moltenRoseGold.get()), this.<MelterBlockEntity>tank(server, melter.above()).getItemHandler().getCurrentTime(0), this.<CastingBlockEntity>tank(server, cool).getTimer(), this.<CastingBlockEntity>tank(server, pour).getTank().getFluid().getAmount()});
    var save = game.getWorldSave();
    game.close();
    LimitTests tests = new LimitTests(context, save.open(), origin);
    context.waitTicks(5);
    say("al volver: " + tests.game.getServer().computeOnServer(state::apply));
    String[] names = {"calor en la fundicion", "aleacion", "calor en el derretidor", "tiempo de enfriado", "liquido vertido"};
    tests.test("al salir estaba todo a mitad", server -> {
      for (int i = 0; i < before.length; i++) if (before[i] <= 0) return "no estaba a mitad: " + names[i] + " " + before[i];
      return null;
    });
    tests.test("al volver sigue desde donde estaba", server -> {
      int[] after = {smeltery(server, melt).getMeltingInventory().getCurrentTime(0), amount(smeltery(server, alloy), TinkerFluids.moltenRoseGold.get()), tests.<MelterBlockEntity>tank(server, melter.above()).getItemHandler().getCurrentTime(0), tests.<CastingBlockEntity>tank(server, cool).getTimer(), tests.<CastingBlockEntity>tank(server, pour).getTank().getFluid().getAmount()};
      for (int i = 0; i < before.length; i++) if (after[i] < before[i]) return names[i] + " bajo de " + before[i] + " a " + after[i];
      return null;
    });
    tests.command("tick rate 100");
    context.waitTicks(2400);
    tests.command("tick rate 20");
    tests.test("al volver termina de derretir", server -> equal("hierro", 9 * 810, amount(smeltery(server, melt), iron())));
    tests.test("al volver termina la aleacion", server -> {
      HeatingStructureBlockEntity be = smeltery(server, alloy);
      return equal("oro rosa", 9000, amount(be, TinkerFluids.moltenRoseGold.get()));
    });
    tests.test("al volver el derretidor termina", server -> equal("hierro", 810, tests.<MelterBlockEntity>tank(server, melter.above()).getTank().getFluidAmount()));
    tests.test("al volver el molde se enfria", server -> tests.<CastingBlockEntity>tank(server, cool).getItem(1).is(Items.IRON_BLOCK) ? null : "hay " + tests.<CastingBlockEntity>tank(server, cool).getItem(1));
    tests.test("al volver la canilla sigue vertiendo", server -> tests.<CastingBlockEntity>tank(server, pour).getItem(1).is(Items.IRON_BLOCK) ? null : "hay " + tests.<CastingBlockEntity>tank(server, pour).getTank().getFluid().getAmount());
    return tests;
  }
}
