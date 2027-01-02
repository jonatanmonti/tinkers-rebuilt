package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.alloying.AlloyRecipe;
import slimeknights.tconstruct.library.recipe.melting.MeltingRecipeLookup;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Makes every alloy like a player does: melts the items in a smeltery, waits for them to mix and casts the result. Then all again in the alloyer */
public class AlloyTests extends Mouse {
  private static final int COLUMNS = 6;
  private final List<AlloyRecipe> recipes;
  private final List<String> problems = new ArrayList<>();

  private AlloyTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
    TreeMap<String, AlloyRecipe> sorted = new TreeMap<>();
    game.getServer().runOnServer(server -> server.overworld().getRecipeManager().getAllRecipesFor(TinkerRecipeTypes.ALLOYING.get()).forEach(recipe -> sorted.put(recipe.getId().getPath(), recipe)));
    recipes = List.copyOf(sorted.values());
  }

  private static void say(String text) {
    System.out.println("ALEACION " + text);
  }

  private static String name(AlloyRecipe recipe) {
    return recipe.getId().getPath().replaceAll(".*/", "");
  }

  private void problem(String text) {
    problems.add(text);
    say("MAL " + text);
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    AlloyTests tests = new AlloyTests(context, game, origin);
    say("recetas " + tests.recipes.size());
    tests.command("gamemode creative @a");
    tests.command("gamerule spawn_mobs false");
    tests.command("time set noon");
    tests.command("forceload add %d %d %d %d".formatted(origin.getX(), origin.getZ(), origin.getX() + 64, origin.getZ() + 80));
    tests.smelteries();
    tests.alloyers();
    String before = tests.state();
    var save = game.getWorldSave();
    game.close();
    game = save.open();
    tests = new AlloyTests(context, game, origin).with(tests.problems);
    context.waitTicks(40);
    String after = tests.state();
    say("reabierto " + (before.equals(after) ? "igual" : "DISTINTO"));
    if (!before.equals(after)) tests.problem("mundo reabierto\n" + before + "\n" + after);
    context.waitTicks(100);
    game.close();
    say("fin, problemas " + tests.problems.size());
    check(tests.problems.isEmpty(), "Alloys: " + tests.problems);
  }

  private AlloyTests with(List<String> old) {
    problems.addAll(old);
    return this;
  }

  private BlockPos min(int i) {
    return origin.offset(6 + (i % COLUMNS) * 8, 0, 6 + (i / COLUMNS) * 8);
  }

  private BlockPos alloyer(int i) {
    return origin.offset(6 + (i % COLUMNS) * 5, 1, 56 + (i / COLUMNS) * 4);
  }

  private static <T> T at(MinecraftServer server, BlockPos pos) {
    @SuppressWarnings("unchecked") T be = (T)server.overworld().getBlockEntity(pos);
    check(be != null, "Nothing at " + pos);
    return be;
  }

  private static String fluids(HeatingStructureBlockEntity be) {
    StringBuilder text = new StringBuilder();
    for (int t = 0; t < be.getTank().getTanks(); t++) {
      FluidStack fluid = be.getTank().getFluidInTank(t);
      if (!fluid.isEmpty()) text.append(BuiltInRegistries.FLUID.getKey(fluid.getFluid()).getPath()).append(' ').append(fluid.getAmount()).append(' ');
    }
    return text.toString().trim();
  }

  private static int amount(HeatingStructureBlockEntity be, Fluid fluid) {
    int amount = 0;
    for (int t = 0; t < be.getTank().getTanks(); t++) {
      if (be.getTank().getFluidInTank(t).getFluid() == fluid) amount += be.getTank().getFluidInTank(t).getAmount();
    }
    return amount;
  }

  /** Items that give the fluid with the least waste, null if nothing melts into it */
  private static ItemStack find(AlloyRecipe.AlloyIngredient input, int scale) {
    ItemStack best = null;
    int waste = Integer.MAX_VALUE;
    for (Item item : BuiltInRegistries.ITEM) {
      var melting = MeltingRecipeLookup.findFluid(item);
      if (melting.isEmpty()) continue;
      FluidStack result = melting.result().get();
      if (result.isEmpty() || !input.fluid().test(result.getFluid())) continue;
      int needed = input.fluid().getAmount(result.getFluid()) * scale;
      int count = Math.ceilDiv(needed, result.getAmount());
      if (count > 9) continue;
      int score = (count * result.getAmount() - needed) * 10 + count;
      if (score < waste) {
        waste = score;
        best = new ItemStack(item, count);
      }
    }
    return best;
  }

  /** Times to make the alloy so there is enough to cast */
  private static int scale(AlloyRecipe recipe) {
    return Math.ceilDiv(isBlock(recipe) ? 1000 : 90, recipe.getOutput().getAmount());
  }

  /** Obsidian has no ingot */
  private static boolean isBlock(AlloyRecipe recipe) {
    return recipe.getOutput().getFluid() == TinkerFluids.moltenObsidian.get();
  }

  private void build(BlockPos min) {
    int x = min.getX(), y = min.getY(), z = min.getZ();
    command("fill %d %d %d %d %d %d tconstruct:seared_bricks hollow".formatted(x, y, z, x + 4, y + 2, z + 4));
    command("fill %d %d %d %d %d %d air".formatted(x + 1, y + 2, z + 1, x + 3, y + 2, z + 3));
    set(min.offset(1, 1, 0), "tconstruct:seared_fuel_tank");
    set(min.offset(3, 1, 0), "tconstruct:seared_drain[facing=north]");
    set(min.offset(3, 1, -1), "tconstruct:seared_faucet[facing=north]");
    set(min.offset(3, 0, -1), "tconstruct:seared_table[facing=north]");
    set(min.offset(2, 1, 0), "tconstruct:smeltery_controller[facing=north]");
  }

  private void smelteries() {
    for (int i = 0; i < recipes.size(); i++) {
      build(min(i));
      if (isBlock(recipes.get(i))) set(min(i).offset(3, 0, -1), "tconstruct:seared_basin");
    }
    context.waitTicks(40);
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < recipes.size(); i++) {
        AlloyRecipe recipe = recipes.get(i);
        HeatingStructureBlockEntity be = at(server, min(i).offset(2, 1, 0));
        check(be.getStructure() != null, "Smeltery is not valid");
        ITankBlockEntity fuel = at(server, min(i).offset(1, 1, 0));
        fuel.getTank().fill(new FluidStack(TinkerFluids.blazingBlood.get(), 4000), FluidAction.EXECUTE);
        StringBuilder text = new StringBuilder();
        int slot = 0;
        for (var input : recipe.getInputs()) {
          ItemStack items = find(input, scale(recipe));
          if (items == null) {
            // nothing melts into it, a player would use a bucket
            Fluid fluid = input.fluid().getFluids().getFirst().getFluid();
            be.getTank().fill(new FluidStack(fluid, input.fluid().getAmount(fluid) * scale(recipe)), FluidAction.EXECUTE);
            text.append("[liquido] ").append(BuiltInRegistries.FLUID.getKey(fluid)).append(", ");
          } else {
            for (int n = 0; n < items.getCount(); n++) be.getMeltingInventory().setStackInSlot(slot++, items.copyWithCount(1));
            text.append(items.getCount()).append(' ').append(BuiltInRegistries.ITEM.getKey(items.getItem()).getPath()).append(", ");
          }
        }
        say(name(recipe) + " <- " + text);
      }
    });
    command("tick rate 100");
    boolean shown = false;
    List<Integer> missing = new ArrayList<>();
    for (int time = 0; time < 120; time++) {
      context.waitTicks(20);
      missing = missing();
      if (!shown && missing.size() < recipes.size()) {
        shown = true;
        command("tp @a %d %d %d 0 35".formatted(origin.getX() + 26, origin.getY() + 8, origin.getZ() - 4));
        context.waitTicks(20);
        shot("alloys_smelteries");
      }
      if (missing.isEmpty()) break;
    }
    context.waitTicks(40);
    for (int i : missing) problem(name(recipes.get(i)) + " no se mezclo: " + this.<HeatingStructureBlockEntity, String>read(min(i).offset(2, 1, 0), AlloyTests::fluids) + " temperatura " + recipes.get(i).getTemperature());
    // take the result out with the faucet
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < recipes.size(); i++) {
        HeatingStructureBlockEntity be = at(server, min(i).offset(2, 1, 0));
        say(name(recipes.get(i)) + " -> " + fluids(be));
        for (int t = 0; t < be.getTank().getTanks(); t++) {
          if (be.getTank().getFluidInTank(t).getFluid() == recipes.get(i).getOutput().getFluid()) be.getTank().moveFluidToBottom(t);
        }
        CastingBlockEntity table = at(server, min(i).offset(3, 0, -1));
        if (!isBlock(recipes.get(i))) table.setItem(CastingBlockEntity.INPUT, new ItemStack(TinkerSmeltery.ingotCast.get()));
        FaucetBlockEntity faucet = at(server, min(i).offset(3, 1, -1));
        faucet.activate();
      }
    });
    context.waitTicks(400);
    List<String> cast = new ArrayList<>();
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < recipes.size(); i++) {
        CastingBlockEntity table = at(server, min(i).offset(3, 0, -1));
        ItemStack out = table.getItem(CastingBlockEntity.OUTPUT);
        cast.add(name(recipes.get(i)) + " = " + (out.isEmpty() ? "NADA" : BuiltInRegistries.ITEM.getKey(out.getItem())));
      }
    });
    cast.forEach(line -> {
      say("lingote " + line);
      if (line.endsWith("NADA")) problem("sin lingote " + line);
    });
    open(min(0).offset(2, 1, 0));
    shot("alloys_screen");
    close();
    command("tick rate 20");
  }

  private List<Integer> missing() {
    return game.getServer().computeOnServer(server -> {
      List<Integer> list = new ArrayList<>();
      for (int i = 0; i < recipes.size(); i++) {
        FluidStack output = recipes.get(i).getOutput();
        if (amount(at(server, min(i).offset(2, 1, 0)), output.getFluid()) < output.getAmount() * scale(recipes.get(i))) list.add(i);
      }
      return list;
    });
  }

  /** All alloys in the alloyer, with one tank for each input */
  private void alloyers() {
    Direction[] sides = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.UP};
    for (int i = 0; i < recipes.size(); i++) {
      set(alloyer(i).below(), "tconstruct:scorched_fuel_tank");
      set(alloyer(i), "tconstruct:scorched_alloyer[in_structure=true]");
      for (int n = 0; n < recipes.get(i).getInputs().size(); n++) set(alloyer(i).relative(sides[n]), "tconstruct:scorched_ingot_tank");
    }
    context.waitTicks(10);
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < recipes.size(); i++) {
        ITankBlockEntity fuel = at(server, alloyer(i).below());
        fuel.getTank().fill(new FluidStack(TinkerFluids.blazingBlood.get(), 4000), FluidAction.EXECUTE);
        int n = 0;
        for (var input : recipes.get(i).getInputs()) {
          Fluid fluid = input.fluid().getFluids().getFirst().getFluid();
          ITankBlockEntity tank = at(server, alloyer(i).relative(sides[n++]));
          // twice, so it runs until the inputs are gone
          tank.getTank().fill(new FluidStack(fluid, input.fluid().getAmount(fluid) * 2), FluidAction.EXECUTE);
        }
      }
    });
    command("tick rate 100");
    context.waitTicks(300);
    command("tick rate 20");
    List<String> made = new ArrayList<>();
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < recipes.size(); i++) {
        ITankBlockEntity be = at(server, alloyer(i));
        FluidStack output = recipes.get(i).getOutput();
        FluidStack fluid = be.getTank().getFluid();
        boolean fine = fluid.getFluid() == output.getFluid() && fluid.getAmount() >= output.getAmount() * 2;
        made.add((fine ? "" : "MAL ") + name(recipes.get(i)) + " " + BuiltInRegistries.FLUID.getKey(fluid.getFluid()).getPath() + " " + fluid.getAmount() + " de " + output.getAmount() * 2);
      }
    });
    for (String line : made) {
      if (line.startsWith("MAL ")) problem("aleadora " + line.substring(4));
      else say("aleadora " + line);
    }
  }

  private String state() {
    return game.getServer().computeOnServer(server -> {
      StringBuilder text = new StringBuilder();
      for (int i = 0; i < recipes.size(); i++) {
        text.append(name(recipes.get(i))).append(": ").append(fluids(at(server, min(i).offset(2, 1, 0))));
        CastingBlockEntity table = at(server, min(i).offset(3, 0, -1));
        text.append(" | ").append(table.getItem(CastingBlockEntity.OUTPUT));
        ITankBlockEntity be = at(server, alloyer(i));
        text.append(" | ").append(be.getTank().getFluidAmount()).append('\n');
      }
      return text.toString();
    });
  }
}
