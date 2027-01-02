package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.mantle.platform.legacy.IMultiRecipe;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.casting.IDisplayableCastingRecipe;
import slimeknights.tconstruct.library.recipe.entitymelting.EntityMeltingRecipe;
import slimeknights.tconstruct.library.recipe.melting.IDisplayableMeltingRecipe;
import slimeknights.tconstruct.library.recipe.molding.MoldingRecipe;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/** Does everything in the lists of the mod one by one in the world, and counts it. Nothing here is a sample */
public class EverythingTests extends Mouse {
  static final Map<String, int[]> COUNTS = new LinkedHashMap<>();
  static final Map<String, String> PROBLEMS = new TreeMap<>();
  static final int SIDE = 20;

  EverythingTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  /** If true, the death of the player is part of the test */
  static boolean deathExpected = false;

  /** What is tested with a dead player is not valid, so any death which is not part of the test is a problem */
  static void watchDeaths() {
    net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
      if (entity instanceof ServerPlayer) {
        say("muere el personaje por " + source.getMsgId() + (deathExpected ? ", esperado" : ""));
        result("muertes del personaje que no son parte de la prueba", source.getMsgId() + " " + System.nanoTime(), deathExpected ? null : "murio en " + entity.blockPosition());
      }
    });
  }

  static void say(String text) {
    System.out.println("TODO " + text);
  }

  /** Counts one thing as tested, error is null if it is fine */
  static void result(String kind, String name, String error) {
    int[] count = COUNTS.computeIfAbsent(kind, k -> new int[2]);
    count[0]++;
    if (error == null) {
      count[1]++;
    } else {
      PROBLEMS.put(kind + " / " + name, error);
    }
  }

  static String id(Item item) {
    return BuiltInRegistries.ITEM.getKey(item).toString().replace("tconstruct:", "");
  }

  static String id(Fluid fluid) {
    return BuiltInRegistries.FLUID.getKey(fluid).toString().replace("tconstruct:", "");
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    EverythingTests tests = new EverythingTests(context, game, origin);
    tests.command("gamemode creative @a");
    tests.command("gamerule spawn_mobs false");
    tests.command("forceload add %d %d %d %d".formatted(origin.getX(), origin.getZ(), origin.getX() + 80, origin.getZ() + 80));
    tests.command("tick rate 200");
    context.waitTicks(20);
    tests.casting();
    tests.molding();
    tests.melting();
    tests.entityMelting();
    game.close();
    finish();
  }

  static void finish() {
    COUNTS.forEach((kind, count) -> say("%s: %d de %d".formatted(kind, count[1], count[0])));
    PROBLEMS.forEach((name, error) -> say("MAL " + name + ": " + error));
    say("fin, problemas " + PROBLEMS.size());
  }

  BlockPos spot(int i, int space) {
    return origin.offset(4 + (i % SIDE) * space, 0, 4 + (i / SIDE) * space);
  }

  void clean() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      for (BlockPos pos : BlockPos.betweenClosed(origin.offset(1, 0, 1), origin.offset(80, 5, 80))) {
        if (!level.getBlockState(pos).isAir()) {
          level.removeBlockEntity(pos);
          level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
      }
      List<net.minecraft.world.entity.Entity> entities = new ArrayList<>();
      server.overworld().getAllEntities().forEach(entities::add);
      for (var entity : entities) {
        if (entity != null && !(entity instanceof ServerPlayer)) entity.discard();
      }
    });
    context.waitTicks(5);
  }

  /** Waits while the check returns something pending */
  void waitFor(int times, Function<MinecraftServer, Integer> pending) {
    for (int i = 0; i < times; i++) {
      context.waitTicks(20);
      if (game.getServer().computeOnServer(pending::apply) == 0) return;
    }
  }

  private record Casting(String name, boolean basin, IDisplayableCastingRecipe recipe) {}

  /** Every recipe of the casting table and basin, pouring with a faucet */
  private void casting() {
    List<Casting> all = new ArrayList<>();
    game.getServer().runOnServer(server -> {
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        var recipe = holder.value();
        boolean table = recipe.getType() == TinkerRecipeTypes.CASTING_TABLE.get();
        if (!table && recipe.getType() != TinkerRecipeTypes.CASTING_BASIN.get()) continue;
        String name = holder.id().identifier().getPath();
        List<IDisplayableCastingRecipe> list = new ArrayList<>();
        if (recipe instanceof IMultiRecipe<?> multi) multi.getRecipes(server.registryAccess()).forEach(display -> list.add((IDisplayableCastingRecipe)display));
        else if (recipe instanceof IDisplayableCastingRecipe display) list.add(display);
        if (list.isEmpty()) say("sin mostrar " + (table ? "table " : "basin ") + name + " " + recipe.getClass().getSimpleName());
        for (int i = 0; i < list.size(); i++) all.add(new Casting(name + (list.size() > 1 ? "#" + i : ""), !table, list.get(i)));
      }
    });
    say("moldes a probar " + all.size());
    int batch = SIDE * SIDE;
    for (int start = 0; start < all.size(); start += batch) {
      List<Casting> part = all.subList(start, Math.min(all.size(), start + batch));
      clean();
      game.getServer().runOnServer(server -> {
        ServerLevel level = server.overworld();
        for (int i = 0; i < part.size(); i++) {
          Casting casting = part.get(i);
          BlockPos pos = spot(i, 3);
          level.setBlock(pos, (casting.basin ? TinkerSmeltery.searedBasin : TinkerSmeltery.searedTable).get().defaultBlockState(), 3);
          level.setBlock(pos.above().south(), TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).defaultBlockState(), 3);
          level.setBlock(pos.above(), TinkerSmeltery.searedFaucet.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.FaucetBlock.FACING, Direction.NORTH), 3);
          if (casting.recipe.hasCast()) ((CastingBlockEntity)level.getBlockEntity(pos)).setItem(CastingBlockEntity.INPUT, casting.recipe.getCastItems().getFirst().copyWithCount(1));
          FluidStack fluid = casting.recipe.getFluids().getFirst().copy();
          ((ITankBlockEntity)level.getBlockEntity(pos.above().south())).getTank().setFluid(fluid);
          ((FaucetBlockEntity)level.getBlockEntity(pos.above())).activate();
        }
      });
      Function<MinecraftServer, Integer> pending = server -> {
        int waiting = 0;
        for (int i = 0; i < part.size(); i++) if (error(server, part.get(i), spot(i, 3)) != null) waiting++;
        return waiting;
      };
      waitFor(400, pending);
      if (start == 0) shot("all_casting");
      game.getServer().runOnServer(server -> {
        for (int i = 0; i < part.size(); i++) result(part.get(i).basin ? "moldes en la palangana" : "moldes en la mesa", part.get(i).name, error(server, part.get(i), spot(i, 3)));
      });
    }
  }

  private static String error(MinecraftServer server, Casting casting, BlockPos pos) {
    CastingBlockEntity be = (CastingBlockEntity)server.overworld().getBlockEntity(pos);
    ItemStack input = be.getItem(CastingBlockEntity.INPUT);
    ItemStack output = be.getItem(CastingBlockEntity.OUTPUT);
    List<ItemStack> expected = casting.recipe.getOutputs();
    for (ItemStack stack : expected) {
      if (same(stack, output) || same(stack, input)) return null;
    }
    String inside = be.getTank().getFluid().isEmpty() ? "" : " con " + id(be.getTank().getFluid().getFluid()) + " " + be.getTank().getFluid().getAmount() + "/" + be.getTank().getCapacity() + " tiempo " + be.getTimer() + "/" + be.getCoolingTime();
    ItemStack first = expected.getFirst();
    return "esperaba " + first + first.getComponentsPatch() + " y hay [" + input + input.getComponentsPatch() + ", " + output + output.getComponentsPatch() + "]" + inside + ", vertiendo " + id(casting.recipe.getFluids().getFirst().getFluid()) + " " + casting.recipe.getFluids().getFirst().getAmount();
  }

  /** Same item, with the same materials and upgrades. Displays do not have the damage, and some show a generic tool or no texture */
  static boolean same(ItemStack expected, ItemStack found) {
    if (ItemStack.matches(expected, found)) return true;
    if (!ItemStack.isSameItem(expected, found) || expected.getCount() != found.getCount()) return false;
    if (expected.getComponentsPatch().isEmpty()) return true;
    String shown = expected.getComponentsPatch().toString();
    if (shown.contains("ui_render")) return true;
    ItemStack first = expected.copy();
    ItemStack second = found.copy();
    for (ItemStack stack : List.of(first, second)) {
      net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, tag -> tag.remove("Damage"));
    }
    return ItemStack.matches(first, second);
  }

  /** Every molding recipe, clicking the table with the pattern */
  private void molding() {
    clean();
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      BlockPos pos = spot(0, 3);
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        if (!(holder.value() instanceof MoldingRecipe recipe)) continue;
        boolean table = recipe.getType() == TinkerRecipeTypes.MOLDING_TABLE.get();
        ItemStack[] patterns = recipe.getPattern().getItems();
        if (patterns.length == 0) patterns = new ItemStack[]{ItemStack.EMPTY};
        for (ItemStack material : recipe.getMaterial().getItems()) {
          for (ItemStack pattern : patterns) {
            String error = null;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(pos, (table ? TinkerSmeltery.searedTable : TinkerSmeltery.searedBasin).get().defaultBlockState(), 3);
            CastingBlockEntity be = (CastingBlockEntity)level.getBlockEntity(pos);
            try {
              be.setItem(CastingBlockEntity.INPUT, material.copyWithCount(1));
              player.getInventory().clearContent();
              player.setItemInHand(InteractionHand.MAIN_HAND, pattern.isEmpty() ? ItemStack.EMPTY : pattern.copyWithCount(2));
              be.interact(player, InteractionHand.MAIN_HAND);
              ItemStack expected = recipe.getResultItem(server.registryAccess());
              ItemStack found = pattern.isEmpty() ? player.getMainHandItem() : be.getItem(CastingBlockEntity.INPUT);
              if (!ItemStack.matches(expected, found)) error = "esperaba " + expected + " y hay " + found;
              else if (!pattern.isEmpty() && !recipe.isPatternConsumed() && be.getItem(CastingBlockEntity.OUTPUT).isEmpty()) error = "no devuelve el molde";
            } catch (Throwable e) {
              error = e.toString();
            }
            result("moldes de arena y otros", holder.id().identifier().getPath() + " " + material + " " + pattern, error);
          }
        }
      }
      player.getInventory().clearContent();
    });
  }

  /** Every item that melts, in a melter */
  private void melting() {
    Map<String, ItemStack> items = new TreeMap<>();
    Map<String, List<FluidStack>> outputs = new TreeMap<>();
    game.getServer().runOnServer(server -> {
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        if (holder.value().getType() != TinkerRecipeTypes.MELTING.get()) continue;
        List<IDisplayableMeltingRecipe> list = new ArrayList<>();
        if (holder.value() instanceof IMultiRecipe<?> multi) multi.getRecipes(server.registryAccess()).forEach(display -> list.add((IDisplayableMeltingRecipe)display));
        else if (holder.value() instanceof IDisplayableMeltingRecipe display) list.add(display);
        if (list.isEmpty()) say("sin mostrar derretido " + holder.id().identifier() + " " + holder.value().getClass().getSimpleName());
        for (IDisplayableMeltingRecipe display : list) {
          for (ItemStack stack : display.getInputs()) {
            String key = id(stack.getItem()) + (stack.getComponentsPatch().isEmpty() ? "" : " " + stack.getComponentsPatch());
            items.put(key, stack.copyWithCount(1));
            outputs.computeIfAbsent(key, k -> new ArrayList<>()).addAll(display.getOutputs());
          }
        }
      }
    });
    say("objetos que se derriten " + items.size());
    List<String> keys = List.copyOf(items.keySet());
    Map<String, ItemStack> big = new TreeMap<>();
    int batch = SIDE * SIDE;
    for (int start = 0; start < keys.size(); start += batch) {
      List<String> part = keys.subList(start, Math.min(keys.size(), start + batch));
      clean();
      game.getServer().runOnServer(server -> {
        ServerLevel level = server.overworld();
        BlockState melter = TinkerSmeltery.searedMelter.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.controller.MelterBlock.IN_STRUCTURE, true);
        for (int i = 0; i < part.size(); i++) {
          BlockPos pos = spot(i, 3);
          level.setBlock(pos, TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).defaultBlockState(), 3);
          ((ITankBlockEntity)level.getBlockEntity(pos)).getTank().setFluid(new FluidStack(TinkerFluids.blazingBlood.get(), 4000));
          level.setBlock(pos.above(), melter, 3);
          ((MelterBlockEntity)level.getBlockEntity(pos.above())).getItemHandler().setStackInSlot(0, items.get(part.get(i)).copy());
        }
      });
      Function<MinecraftServer, Integer> pending = server -> {
        int waiting = 0;
        for (int i = 0; i < part.size(); i++) if (error(server, outputs.get(part.get(i)), spot(i, 3).above()) != null && !tooBig(outputs.get(part.get(i)))) waiting++;
        return waiting;
      };
      waitFor(400, pending);
      game.getServer().runOnServer(server -> {
        for (int i = 0; i < part.size(); i++) {
          List<FluidStack> expected = outputs.get(part.get(i));
          if (!tooBig(expected)) {
            result("objetos derretidos", part.get(i), error(server, expected, spot(i, 3).above()));
          } else {
            // more fluid than the melter holds, so it must stay as an item without losing it
            boolean kept = !((MelterBlockEntity)server.overworld().getBlockEntity(spot(i, 3).above())).getItemHandler().getStackInSlot(0).isEmpty();
            result("objetos que no entran en el derretidor y no se pierden", part.get(i), kept ? null : "se perdio");
            big.put(part.get(i), items.get(part.get(i)));
          }
        }
      });
    }
    bigMelting(big, outputs);
  }

  private static boolean tooBig(List<FluidStack> expected) {
    return expected.stream().allMatch(fluid -> fluid.getAmount() > 90 * 24);
  }

  /** Items which need a smeltery, in one of 5x5x4 inside */
  private void bigMelting(Map<String, ItemStack> big, Map<String, List<FluidStack>> outputs) {
    clean();
    List<String> keys = List.copyOf(big.keySet());
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < keys.size(); i++) smeltery(server.overworld(), origin.offset(4 + (i % 6) * 10, 0, 4 + (i / 6) * 10), 5, 4);
    });
    context.waitTicks(40);
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < keys.size(); i++) {
        HeatingStructureBlockEntity be = (HeatingStructureBlockEntity)server.overworld().getBlockEntity(origin.offset(4 + (i % 6) * 10 + 2, 1, 4 + (i / 6) * 10));
        if (be.getMeltingInventory().getSlots() > 0) be.getMeltingInventory().setStackInSlot(0, big.get(keys.get(i)).copy());
      }
    });
    Function<MinecraftServer, Integer> pending = server -> {
      int waiting = 0;
      for (int i = 0; i < keys.size(); i++) if (inSmeltery(server, outputs.get(keys.get(i)), i) != null) waiting++;
      return waiting;
    };
    waitFor(400, pending);
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < keys.size(); i++) result("objetos grandes derretidos en la fundicion", keys.get(i), inSmeltery(server, outputs.get(keys.get(i)), i));
    });
  }

  private String inSmeltery(MinecraftServer server, List<FluidStack> expected, int i) {
    HeatingStructureBlockEntity be = (HeatingStructureBlockEntity)server.overworld().getBlockEntity(origin.offset(4 + (i % 6) * 10 + 2, 1, 4 + (i / 6) * 10));
    StringBuilder found = new StringBuilder();
    for (int t = 0; t < be.getTank().getTanks(); t++) {
      FluidStack fluid = be.getTank().getFluidInTank(t);
      for (FluidStack wanted : expected) if (fluid.getFluid() == wanted.getFluid() && fluid.getAmount() >= wanted.getAmount()) return null;
      found.append(id(fluid.getFluid())).append(' ').append(fluid.getAmount()).append(' ');
    }
    return "esperaba " + id(expected.getFirst().getFluid()) + " " + expected.getFirst().getAmount() + " y hay " + found + "de " + be.getTank().getCapacity();
  }

  private static String error(MinecraftServer server, List<FluidStack> expected, BlockPos pos) {
    MelterBlockEntity be = (MelterBlockEntity)server.overworld().getBlockEntity(pos);
    FluidStack found = be.getTank().getFluid();
    for (FluidStack fluid : expected) {
      if (found.getFluid() == fluid.getFluid() && found.getAmount() >= fluid.getAmount()) return null;
    }
    var slots = be.getItemHandler();
    return "esperaba " + id(expected.getFirst().getFluid()) + " " + expected.getFirst().getAmount() + " y hay " + (found.isEmpty() ? "nada" : id(found.getFluid()) + " " + found.getAmount()) + ", tiempo " + slots.getCurrentTime(0) + "/" + slots.getRequiredTime(0) + " temperatura " + slots.getRequiredTemp(0);
  }

  /** Every mob that melts, inside a smeltery */
  private void entityMelting() {
    clean();
    // snow of the snow golem fills the inside, as in the original
    command("gamerule mob_griefing false");
    Map<EntityType<?>, FluidStack> types = new LinkedHashMap<>();
    game.getServer().runOnServer(server -> {
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        if (!(holder.value() instanceof EntityMeltingRecipe recipe)) continue;
        for (EntityType<?> type : recipe.getInputs()) types.putIfAbsent(type, recipe.getOutput());
      }
    });
    List<EntityType<?>> list = List.copyOf(types.keySet());
    int columns = 9;
    int batch = 72;
    for (int start = 0; start < list.size(); start += batch) {
      List<EntityType<?>> part = list.subList(start, Math.min(list.size(), start + batch));
      clean();
      game.getServer().runOnServer(server -> {
        for (int i = 0; i < part.size(); i++) smeltery(server.overworld(), origin.offset(4 + (i % columns) * 8, 0, 4 + (i / columns) * 8));
      });
      context.waitTicks(20);
      List<Entity> spawned = new ArrayList<>();
      game.getServer().runOnServer(server -> {
        ServerLevel level = server.overworld();
        for (int i = 0; i < part.size(); i++) {
          BlockPos min = origin.offset(4 + (i % columns) * 8, 0, 4 + (i / columns) * 8);
          HeatingStructureBlockEntity be = (HeatingStructureBlockEntity)level.getBlockEntity(min.offset(2, 1, 0));
          be.getTank().fill(new FluidStack(TinkerFluids.moltenTin.get(), 100), FluidAction.EXECUTE);
          Entity entity = part.get(i).create(level, EntitySpawnReason.COMMAND);
          if (entity != null) {
            if (entity instanceof Mob mob) {
              mob.setNoAi(true);
              mob.setPersistenceRequired();
            }
            entity.snapTo(min.getX() + 2.5, min.getY() + 1.1, min.getZ() + 2.5);
            level.addFreshEntity(entity);
          }
          spawned.add(entity);
        }
      });
      Function<MinecraftServer, Integer> pending = server -> {
        int waiting = 0;
        for (int i = 0; i < part.size(); i++) if (melted(server, types.get(part.get(i)), i, columns) == 0) waiting++;
        return waiting;
      };
      waitFor(20, pending);
      if (start == 0) shot("all_entity_melting");
      game.getServer().runOnServer(server -> {
        for (int i = 0; i < part.size(); i++) {
          Entity entity = spawned.get(i);
          String error = null;
          // the game says these two were not hurt without an attacker, so in the original they do not give fluid either
          if (part.get(i) == EntityTypes.SQUID || part.get(i) == EntityTypes.GLOW_SQUID) error = entity instanceof LivingEntity squid && !squid.isAlive() ? null : "no se derritio";
          else error = melted(server, types.get(part.get(i)), i, columns) > 0 ? null : "no dio " + id(types.get(part.get(i)).getFluid()) + ", " + (entity == null ? "no se pudo crear" : "vida " + (entity instanceof LivingEntity living ? living.getHealth() : -1) + " en " + entity.blockPosition().subtract(origin));
          result("criaturas derretidas", BuiltInRegistries.ENTITY_TYPE.getKey(part.get(i)).toString(), error);
        }
      });
    }
  }

  private int melted(MinecraftServer server, FluidStack output, int i, int columns) {
    HeatingStructureBlockEntity be = (HeatingStructureBlockEntity)server.overworld().getBlockEntity(origin.offset(4 + (i % columns) * 8, 0, 4 + (i / columns) * 8).offset(2, 1, 0));
    int amount = 0;
    for (int t = 0; t < be.getTank().getTanks(); t++) if (be.getTank().getFluidInTank(t).getFluid() == output.getFluid()) amount += be.getTank().getFluidInTank(t).getAmount();
    return amount;
  }

  /** Smeltery of 3x3 inside, with fuel */
  static void smeltery(ServerLevel level, BlockPos min) {
    smeltery(level, min, 3, 2);
  }

  static void smeltery(ServerLevel level, BlockPos min, int inside, int height) {
    BlockState bricks = BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("seared_bricks")).defaultBlockState();
    for (int x = 0; x < inside + 2; x++) {
      for (int z = 0; z < inside + 2; z++) {
        for (int y = 0; y < height + 1; y++) {
          boolean wall = x == 0 || x == inside + 1 || z == 0 || z == inside + 1;
          if (y == 0 || wall) level.setBlock(min.offset(x, y, z), bricks, 3);
        }
      }
    }
    level.setBlock(min.offset(1, 1, 0), TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).defaultBlockState(), 3);
    ((ITankBlockEntity)level.getBlockEntity(min.offset(1, 1, 0))).getTank().setFluid(new FluidStack(TinkerFluids.blazingBlood.get(), 4000));
    level.setBlock(min.offset(2, 1, 0), TinkerSmeltery.smelteryController.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3);
  }
}
