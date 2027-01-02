package slimeknights.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import slimeknights.mantle.platform.fluids.FluidPhysics;
import slimeknights.mantle.platform.fluids.FluidType;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.tools.client.ToolRenderEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Functions of the original added after comparing it with the port: fluids, large tools, trader, commands, furnace and lightning rod */
class AddedTests extends EverythingTests {
  private AddedTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    AddedTests tests = new AddedTests(context, game, origin);
    context.waitTicks(20);
    game.getServer().runCommand("gamerule minecraft:natural_health_regeneration false");
    if (part("commands")) tests.commands();
    if (part("trader")) tests.trader();
    if (part("furnace")) tests.furnace();
    if (part("fluids")) tests.fluids();
    if (part("swim")) tests.swim();
    if (part("largeTools")) tests.largeTools();
    if (part("lightning")) tests.lightning();
    game.close();
    finish();
  }

  /** Allows running a single part */
  private static boolean part(String name) {
    return System.getenv().getOrDefault("TC_SOLO", name).equals(name);
  }

  private <T> T server(Function<ServerLevel,T> action) {
    return game.getServer().computeOnServer(server -> action.apply(server.overworld()));
  }

  private void check(String kind, String name, Function<ServerLevel,String> test) {
    game.getServer().runOnServer(server -> {
      String error;
      try {
        error = test.apply(server.overworld());
      } catch (Throwable e) {
        error = e + " " + List.of(e.getStackTrace()).subList(0, Math.min(5, e.getStackTrace().length));
      }
      if (error != null) say(kind + " " + name + ": " + error);
      result(kind, name, error);
    });
  }

  private static ItemStack tool(String name, int seed) {
    return ToolBuildHandler.buildItemRandomMaterials((IModifiable)BuiltInRegistries.ITEM.getValue(TConstruct.getResource(name)), RandomSource.create(seed));
  }

  private static ServerPlayer player(ServerLevel level) {
    return level.getServer().getPlayerList().getPlayers().getFirst();
  }


  /* Commands */

  /** Runs a command like the console does, returns its result or the messages */
  private static String command(ServerLevel level, String command) {
    List<String> messages = new ArrayList<>();
    int[] result = new int[1];
    net.minecraft.commands.CommandSource source = new net.minecraft.commands.CommandSource() {
      @Override
      public void sendSystemMessage(net.minecraft.network.chat.Component message) {
        messages.add(message.getString());
      }

      @Override
      public boolean acceptsSuccess() {
        return true;
      }

      @Override
      public boolean acceptsFailure() {
        return true;
      }

      @Override
      public boolean shouldInformAdmins() {
        return false;
      }
    };
    level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSource(source).withCallback((success, value) -> result[0] = success ? value : 0), command);
    String text = String.join(" / ", messages);
    // every message must have its translation
    if (text.contains("command.tconstruct") || text.isEmpty()) return "mensaje sin texto: " + text;
    say("comando " + command + " = " + result[0] + ": " + (text.length() > 200 ? text.substring(0, 200) : text));
    return result[0] > 0 ? "" + result[0] : text;
  }

  private void command(String command, ItemStack held, Function<ToolStack,String> test) {
    check("comandos", command, level -> {
      ServerPlayer player = player(level);
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held.copy());
      String result = command(level, command);
      if (!result.matches("[1-9][0-9]*")) return "dio " + result;
      return test == null ? null : test.apply(ToolStack.from(player.getMainHandItem()));
    });
  }

  private void commands() {
    ItemStack pickaxe = server(level -> tool("pickaxe", 1));
    ToolStack before = ToolStack.from(pickaxe);
    int durability = before.getStats().getInt(slimeknights.tconstruct.library.tools.stat.ToolStats.DURABILITY);
    float speed = before.getStats().get(slimeknights.tconstruct.library.tools.stat.ToolStats.MINING_SPEED);
    var sharpness = new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct:sharpness");
    var upgrade = slimeknights.tconstruct.library.tools.SlotType.UPGRADE;
    command("tconstruct modifiers @a add tconstruct:sharpness 2", pickaxe, tool -> tool.getUpgrades().getLevel(sharpness) == 2 ? null : "nivel " + tool.getUpgrades().getLevel(sharpness));
    command("tconstruct modifiers @a add sharpness", pickaxe, tool -> tool.getUpgrades().getLevel(sharpness) == 1 ? null : "nivel " + tool.getUpgrades().getLevel(sharpness));
    ItemStack sharp = server(level -> {
      ToolStack tool = ToolStack.copyFrom(pickaxe);
      tool.addModifier(sharpness, 3);
      return tool.copyStack(pickaxe);
    });
    command("tconstruct modifiers @a remove sharpness 1", sharp, tool -> tool.getUpgrades().getLevel(sharpness) == 2 ? null : "nivel " + tool.getUpgrades().getLevel(sharpness));
    command("tconstruct modifiers @a remove sharpness", sharp, tool -> tool.getUpgrades().getLevel(sharpness) == 0 ? null : "nivel " + tool.getUpgrades().getLevel(sharpness));
    command("tconstruct materials set @a 0 tconstruct:cobalt", pickaxe, tool -> tool.getMaterial(0).getId().toString().equals("tconstruct:cobalt") ? null : "quedo " + tool.getMaterial(0));
    command("tconstruct materials set @a 1 tconstruct:wood#oak", pickaxe, tool -> tool.getMaterial(1).getVariant().toString().equals("tconstruct:wood#oak") ? null : "quedo " + tool.getMaterial(1));
    command("tconstruct materials stats head", pickaxe, null);
    command("tconstruct materials stats head 2.5", pickaxe, null);
    command("tconstruct materials stats head iron", pickaxe, null);
    command("tconstruct materials stats head iron 2", pickaxe, null);
    command("tconstruct materials traits iron", pickaxe, null);
    command("tconstruct materials traits iron head", pickaxe, null);
    command("tconstruct slots @a add upgrades 2", pickaxe, tool -> tool.getFreeSlots(upgrade) == before.getFreeSlots(upgrade) + 2 ? null : "espacios " + tool.getFreeSlots(upgrade));
    command("tconstruct slots @a add abilities", pickaxe, null);
    command("tconstruct slots @a set upgrades 7", pickaxe, tool -> tool.getFreeSlots(upgrade) == 7 ? null : "espacios " + tool.getFreeSlots(upgrade));
    command("tconstruct durability @a set 10", pickaxe, tool -> tool.getCurrentDurability() == 10 ? null : "durabilidad " + tool.getCurrentDurability());
    command("tconstruct durability @a add -5", pickaxe, tool -> tool.getCurrentDurability() == durability - 5 ? null : "durabilidad " + tool.getCurrentDurability());
    command("tconstruct tool_stats @a bonus add durability 100", pickaxe, tool -> tool.getStats().getInt(slimeknights.tconstruct.library.tools.stat.ToolStats.DURABILITY) > durability + 50 ? null : "durabilidad " + tool.getStats());
    command("tconstruct tool_stats @a bonus set mining_speed 50.0f", pickaxe, tool -> tool.getStats().get(slimeknights.tconstruct.library.tools.stat.ToolStats.MINING_SPEED) > speed ? null : "velocidad " + tool.getStats());
    command("tconstruct tool_stats @a multiplier multiply durability 2", pickaxe, tool -> tool.getStats().getInt(slimeknights.tconstruct.library.tools.stat.ToolStats.DURABILITY) == durability * 2 ? null : "durabilidad " + tool.getStats());
    command("tconstruct tool_stats @a multiplier set durability 3", pickaxe, tool -> tool.getStats().getInt(slimeknights.tconstruct.library.tools.stat.ToolStats.DURABILITY) == durability * 3 ? null : "durabilidad " + tool.getStats());
    command("tconstruct tool_stats @a reset", pickaxe, null);
    command("tconstruct tool_stats @a reset durability", pickaxe, null);
    command("tconstruct report modifier_usage", pickaxe, null);
    for (String kind : List.of("all", "recipe", "recipe upgrades", "recipe slotless", "material_trait", "tool_trait", "unused")) {
      command("tconstruct report modifier_usage " + kind, pickaxe, null);
    }
    command("tconstruct report modifier_priority", pickaxe, null);
    command("tconstruct report modifier_priority " + slimeknights.tconstruct.library.modifiers.ModifierHooks.TOOL_STATS.getId(), pickaxe, null);
    // mistakes tell what is wrong
    for (String wrong : List.of("modifiers @a add nada", "modifiers @a remove sharpness", "materials set @a 9 iron", "materials stats nada", "materials traits nada", "slots @a add upgrades 0", "slots @a add nada",
        "durability @a add 0", "tool_stats @a bonus add durability 0", "tool_stats @a bonus add nada 1", "tool_stats @a multiplier multiply durability 1", "tool_stats @a multiplier multiply harvest_tier 2", "report modifier_priority nada")) {
      check("comandos mal escritos, que avisen", wrong, level -> {
        player(level).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pickaxe.copy());
        String result = command(level, "tconstruct " + wrong);
        return result.matches("-?[0-9]+") || result.startsWith("mensaje") ? "dio " + result : null;
      });
    }
    server(level -> {
      level.getServer().getPlayerList().op(player(level).nameAndId());
      return 0;
    });
    server(level -> {
      player(level).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pickaxe.copy());
      return 0;
    });
    context.waitTicks(5);
    context.runOnClient(client -> client.player.connection.sendCommand("tconstruct modifiers @s add tconstruct:sharpness"));
    context.waitTicks(10);
    // suggestions from the server, in the chat
    for (String[] pair : new String[][] {{"modifiers @s add shar", "tconstruct:sharpness"}, {"materials set @s 0 cob", "tconstruct:cobalt"}, {"slots @s add up", "upgrades"}, {"tool_stats @s bonus set dur", "tconstruct:durability"}, {"materials stats handl", "tconstruct:handle"}, {"report modifier_priority modifier_st", "tconstruct:modifier_stats"}}) {
      context.setScreen(() -> new net.minecraft.client.gui.screens.ChatScreen("", false));
      context.waitTicks(2);
      context.getInput().typeChars("/tconstruct " + pair[0]);
      context.waitTicks(15);
      shot("comandos_sugerencias");
      context.getInput().pressKey(InputConstants.KEY_TAB);
      context.waitTicks(3);
      String text = context.computeOnClient(client -> client.gui.screen().children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.EditBox).map(c -> ((net.minecraft.client.gui.components.EditBox)c).getValue()).findFirst().orElse(""));
      result("comandos con sugerencias en el chat", pair[0], text.endsWith(" " + pair[1]) ? null : "completa " + text);
      context.setScreen(() -> null);
    }
    check("comandos", "desde el chat del jugador", level -> ToolStack.from(player(level).getMainHandItem()).getUpgrades().getLevel(sharpness) == 1 ? null : "no se aplico");
  }


  /* Trader */

  private void trader() {
    check("vendedor ambulante", "ofrece herramientas antiguas", level -> {
      int tools = 0, total = 300;
      List<String> kinds = new ArrayList<>();
      for (int i = 0; i < total; i++) {
        var trader = EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.COMMAND);
        int found = 0;
        for (var offer : trader.getOffers()) {
          if (offer.getResult().getItem() instanceof IModifiable) {
            found++;
            String name = id(offer.getResult().getItem());
            if (!kinds.contains(name)) kinds.add(name);
            if (!offer.getCostA().is(Items.EMERALD) || offer.getCostA().getCount() > 64) return "cuesta " + offer.getCostA();
            if (ToolStack.from(offer.getResult()).getMaterials().isEmpty() && !name.contains("swasher") && !name.contains("war_pick") && !name.contains("battlesign") && !name.contains("melting_pan")) return name + " sin materiales";
          }
        }
        if (found > 1) return "ofrece " + found;
        tools += found;
      }
      say("vendedor: " + tools + " de " + total + " con herramienta, " + kinds);
      return tools > 0 && tools < total && kinds.size() == 4 ? null : tools + " de " + total + " " + kinds;
    });
  }


  /* Furnace */

  private void furnace() {
    BlockPos pos = origin.offset(-5, 0, 0);
    server(level -> {
      level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
      AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity)level.getBlockEntity(pos);
      furnace.setItem(0, new ItemStack(Items.RAW_IRON, 5));
      furnace.setItem(1, new ItemStack(TinkerFluids.blazingBlood.asItem()));
      return 0;
    });
    context.waitTicks(230);
    check("combustible", "sangre ardiente en el horno", level -> {
      AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity)level.getBlockEntity(pos);
      return furnace.getItem(2).is(Items.IRON_INGOT) && furnace.getItem(1).is(Items.BUCKET) ? null : "quedo " + furnace.getItem(0) + " " + furnace.getItem(1) + " " + furnace.getItem(2);
    });
  }


  /* Fluids */

  private void pool(ServerLevel level, BlockPos center, BlockState fluid, int depth) {
    for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, depth - 1, 2))) {
      boolean inside = Math.abs(pos.getX() - center.getX()) < 2 && Math.abs(pos.getZ() - center.getZ()) < 2 && pos.getY() >= center.getY();
      level.setBlock(pos, inside ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState(), 2);
    }
    for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, depth - 1, 1))) {
      level.setBlock(pos, fluid, 2);
    }
  }

  private static <T extends Entity> T spawn(ServerLevel level, EntityType<T> type, BlockPos pos, double y) {
    T entity = type.create(level, EntitySpawnReason.COMMAND);
    entity.snapTo(pos.getX() + 0.5, pos.getY() + y, pos.getZ() + 0.5, 0, 0);
    level.addFreshEntity(entity);
    return entity;
  }

  private void fluids() {
    List<LiquidBlock> blocks = new ArrayList<>();
    for (Block block : BuiltInRegistries.BLOCK) {
      if (block instanceof LiquidBlock liquid && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(TConstruct.MOD_ID)) blocks.add(liquid);
    }
    int[] ids = new int[blocks.size() * 5];
    server(level -> {
      ServerPlayer player = player(level);
      BlockPos center = spot(blocks.size() / 2, 6);
      player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
      player.getAbilities().flying = true;
      player.onUpdateAbilities();
      player.teleportTo(level, center.getX(), center.getY() + 12, center.getZ(), java.util.Set.of(), 0, 60, true);
      return 0;
    });
    context.waitTicks(40);
    server(level -> {
      for (int i = 0; i < blocks.size(); i++) {
        BlockPos center = spot(i, 6);
        pool(level, center, blocks.get(i).defaultBlockState(), 4);
        // sinking pig without brain, burning stand, slime, zombie which floats, item
        var villager = spawn(level, EntityTypes.VILLAGER, center, 0);
        villager.setNoAi(false);
        villager.setAirSupply(1);
        villager.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999));
        villager.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 9999, 3));
        ids[i * 5] = villager.getId();
        var slime = spawn(level, EntityTypes.SLIME, center, 0);
        slime.setNoAi(true);
        slime.setAirSupply(1);
        ids[i * 5 + 1] = slime.getId();
        var item = new ItemEntity(level, center.getX() + 0.5, center.getY() + 0.2, center.getZ() + 0.5, new ItemStack(Items.NETHERITE_INGOT));
        item.setDeltaMovement(0, 0, 0);
        level.addFreshEntity(item);
        ids[i * 5 + 2] = item.getId();
        var stand = spawn(level, EntityTypes.CAMEL_HUSK, center.above(20), 0);
        stand.discard();
        var pig = spawn(level, EntityTypes.PIG, center, 0);
        pig.igniteForSeconds(100);
        pig.setPermanentlyInvulnerable(true);
        ids[i * 5 + 3] = pig.getId();
      }
      return 0;
    });
    List<String> airs = new ArrayList<>();
    context.waitTicks(30);
    for (int i = 0; i < blocks.size(); i++) {
      LiquidBlock block = blocks.get(i);
      int index = i;
      String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
      check("liquidos: como se comportan al entrar", name, level -> {
        BlockPos center = spot(index, 6);
        FluidType type = level.getFluidState(center).getType().getFluidType();
        String error = "";
        var villager = level.getEntity(ids[index * 5]);
        if (villager instanceof LivingEntity living && living.isAlive()) {
          if (!FluidPhysics.isInside(living) && living.getY() - center.getY() < 3.5) error += " el aldeano no se da cuenta de que esta adentro;";
          boolean drowns = living.getAirSupply() <= 0 || living.getAirSupply() < 0;
          airs.add(name + " " + living.getAirSupply() + " y " + "%.2f".formatted(living.getY() - center.getY()));
          // floats with its ability, so the eyes may get outside
          if (type.isCanSwim() && living.getY() - center.getY() < 0.3) error += " el aldeano no flota: " + (living.getY() - center.getY()) + ";";
          if (!type.isCanDrown() && living.getAirSupply() < 0) error += " se ahoga;";
        } else {
          error += " el aldeano murio;";
        }
        var item = level.getEntity(ids[index * 5 + 2]);
        if (item == null) error += " el objeto se perdio;";
        else if (item.getY() - center.getY() < 0.3) error += " el objeto no flota: " + (item.getY() - center.getY()) + ";";
        var pig = level.getEntity(ids[index * 5 + 3]);
        // magma burns on its own
        if (name.equals("magma_fluid") ? !pig.isOnFire() : type.isCanExtinguish() == pig.isOnFire()) error += pig.isOnFire() ? " no apaga el fuego;" : " apaga el fuego;";
        PathType path = WalkNodeEvaluator.getPathTypeStatic((Mob)pig, center);
        if (path != (type.isCanSwim() ? PathType.WATER : PathType.LAVA)) error += " las criaturas lo ven como " + path + ";";
        return error.isEmpty() ? null : error;
      });
    }
    say("liquidos aldeanos: " + airs);
    // drowning, with entities held at the bottom
    server(level -> {
      for (int i = 0; i < blocks.size(); i++) {
        BlockPos center = spot(i, 6);
        for (int j = 0; j < 4; j++) {
          Entity old = level.getEntity(ids[i * 5 + j]);
          if (old != null) old.discard();
        }
        for (int j = 0; j < 2; j++) {
          Mob mob = j == 0 ? spawn(level, EntityTypes.VILLAGER, center, 0.1) : spawn(level, EntityTypes.SLIME, center, 0.1);
          mob.setNoAi(true);
          mob.setNoGravity(true);
          mob.setAirSupply(10);
          mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999));
          ids[i * 5 + j] = mob.getId();
        }
      }
      return 0;
    });
    context.waitTicks(8);
    for (int i = 0; i < blocks.size(); i++) {
      LiquidBlock block = blocks.get(i);
      int index = i;
      check("liquidos: quien se ahoga", BuiltInRegistries.BLOCK.getKey(block).getPath(), level -> {
        FluidType type = level.getFluidState(spot(index, 6)).getType().getFluidType();
        boolean slimy = type instanceof slimeknights.tconstruct.fluids.fluids.SlimeFluidType;
        String error = "";
        for (int j = 0; j < 2; j++) {
          if (!(level.getEntity(ids[index * 5 + j]) instanceof LivingEntity living)) {
            error += " murio;";
            continue;
          }
          boolean loses = living.getAirSupply() < 10, should = type.isCanDrown() && !(j == 1 && slimy);
          if (loses != should) error += (j == 0 ? " el aldeano" : " el slime") + (loses ? " se ahoga;" : " no se ahoga;");
          living.discard();
        }
        return error.isEmpty() ? null : error;
      });
    }
    // looking from inside, all of them
    for (int i = 0; i < blocks.size(); i++) {
      LiquidBlock block = blocks.get(i);
      BlockPos center = spot(i, 6);
      String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
      server(level -> {
        ServerPlayer player = player(level);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, center.getX() + 0.5, center.getY() + 0.3, center.getZ() + 0.5, java.util.Set.of(), -45, 0, true);
        return 0;
      });
      context.waitTicks(4);
      boolean inside = context.computeOnClient(client -> FluidPhysics.atPoint(client.level, client.player.getEyePosition()) != null);
      result("liquidos: vista desde adentro", name, inside ? null : "la camara no quedo adentro");
      shot("liquido_" + name);
    }
  }

  /** The player swims, jumps and is moved by the current */
  private void swim() {
    BlockPos start = origin.offset(-20, 0, -20);
    for (int kind = 0; kind < 3; kind++) {
      // water to compare
      boolean cool = kind < 2;
      BlockState fluid = kind == 0 ? Blocks.WATER.defaultBlockState() : (kind == 1 ? TinkerFluids.earthSlime : TinkerFluids.moltenIron).get().defaultFluidState().createLegacyBlock();
      String name = List.of("agua", "slime de tierra", "hierro fundido").get(kind);
      server(level -> {
        for (BlockPos pos : BlockPos.betweenClosed(start.offset(-2, -1, -2), start.offset(2, 5, 30))) {
          boolean inside = Math.abs(pos.getX() - start.getX()) < 2 && pos.getY() >= start.getY() && pos.getY() < start.getY() + 5 && pos.getZ() > start.getZ() - 2 && pos.getZ() < start.getZ() + 30;
          level.setBlock(pos, inside ? fluid : Blocks.GLASS.defaultBlockState(), 2);
        }
        ServerPlayer player = player(level);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.removeAllEffects();
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 9999, 4));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 9999));
        player.getFoodData().setFoodLevel(20);
        player.teleportTo(level, start.getX() + 0.5, start.getY() + 2, start.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
        return 0;
      });
      context.waitTicks(10);
      double y0 = context.computeOnClient(client -> client.player.getY());
      context.waitTicks(5);
      double sink = y0 - context.computeOnClient(client -> client.player.getY());
      result("jugador adentro de un liquido", name + ": se hunde despacio", sink < 0.8 ? null : "bajo " + sink);
      context.getInput().holdKey(InputConstants.KEY_SPACE);
      double y1 = context.computeOnClient(client -> client.player.getY());
      context.waitTicks(15);
      double up = context.computeOnClient(client -> client.player.getY()) - y1;
      context.getInput().releaseKey(InputConstants.KEY_SPACE);
      result("jugador adentro de un liquido", name + ": saltar lo sube", up > 0.4 ? null : "subio " + up);
      server(level -> {
        player(level).teleportTo(level, start.getX() + 0.5, start.getY() + 2, start.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
        return 0;
      });
      context.waitTicks(3);
      context.getInput().holdKey(InputConstants.KEY_W);
      context.getInput().holdKey(InputConstants.KEY_LCONTROL);
      context.waitTicks(15);
      boolean swimming = context.computeOnClient(client -> client.player.isSwimming());
      double z0 = context.computeOnClient(client -> client.player.getZ());
      context.waitTicks(20);
      double speed = (context.computeOnClient(client -> client.player.getZ()) - z0) / 20;
      boolean still = context.computeOnClient(client -> client.player.isSwimming());
      shot("nadar_" + kind);
      context.getInput().releaseKey(InputConstants.KEY_LCONTROL);
      context.getInput().releaseKey(InputConstants.KEY_W);
      // sneaking goes down
      server(level -> {
        player(level).teleportTo(level, start.getX() + 0.5, start.getY() + 3, start.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
        return 0;
      });
      context.waitTicks(3);
      double y2 = context.computeOnClient(client -> client.player.getY());
      context.getInput().holdKey(InputConstants.KEY_LSHIFT);
      context.waitTicks(10);
      double down = y2 - context.computeOnClient(client -> client.player.getY());
      context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
      say(name + " agachado baja " + down);
      result("jugador adentro de un liquido", name + ": agacharse lo baja mas rapido", cool == down > 0.6 ? null : "bajo " + down);
      say("nadar en " + name + ": " + swimming + " " + still + " velocidad " + speed + " hundirse " + sink + " subir " + up);
      result("jugador adentro de un liquido", name + (cool ? ": nada" : ": no puede nadar"), (swimming && still) == cool ? null : "nadando " + swimming + " " + still);
      result("jugador adentro de un liquido", name + ": se frena al avanzar", speed > 0.01 && speed < 0.25 ? null : "velocidad " + speed);
    }
    // current: a stream that moves an entity
    int[] pig = new int[1];
    BlockPos river = origin.offset(-40, 0, 0);
    server(level -> {
      for (BlockPos pos : BlockPos.betweenClosed(river.offset(-1, -1, -1), river.offset(1, 1, 9))) {
        level.setBlockAndUpdate(pos, pos.getX() == river.getX() && pos.getY() >= river.getY() && pos.getZ() >= river.getZ() && pos.getZ() < river.getZ() + 9 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS.defaultBlockState());
      }
      level.setBlockAndUpdate(river, TinkerFluids.earthSlime.get().defaultFluidState().createLegacyBlock());
      return 0;
    });
    context.waitTicks(200);
    server(level -> {
      var stand = spawn(level, EntityTypes.ARMOR_STAND, river.offset(0, 0, 1), 0);
      pig[0] = stand.getId();
      return 0;
    });
    context.waitTicks(100);
    check("jugador adentro de un liquido", "la corriente arrastra", level -> {
      double moved = level.getEntity(pig[0]).getZ() - river.getZ() - 1.5;
      return moved > 0.2 ? null : "se movio " + moved;
    });
    // glass at the eyes
    server(level -> {
      BlockPos pos = origin.offset(-30, 0, 0);
      ServerPlayer player = player(level);
      player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
      for (BlockPos at : BlockPos.betweenClosed(pos, pos.above(2))) level.setBlockAndUpdate(at, slimeknights.tconstruct.shared.TinkerCommons.soulGlass.get().defaultBlockState());
      player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
      return 0;
    });
    context.waitTicks(10);
    shot("vidrio_de_almas_adentro");
  }


  /* Large tools */

  private void largeTools() {
    BlockPos wall = origin.offset(0, 0, -12);
    int i = 0;
    for (String name : List.of("sledge_hammer", "vein_hammer", "excavator", "broad_axe", "scythe", "kama", "mattock", "pickaxe")) {
      int index = i++;
      server(level -> {
        Block block = switch (name) {
          case "excavator", "mattock" -> Blocks.DIRT;
          case "broad_axe" -> Blocks.OAK_LOG;
          case "scythe", "kama" -> Blocks.WHEAT;
          case "vein_hammer" -> Blocks.COAL_ORE;
          default -> Blocks.STONE;
        };
        for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-4, -1, -4), wall.offset(4, 6, 4))) {
          boolean solid = block != Blocks.WHEAT && pos.getZ() < wall.getZ() && pos.getY() >= wall.getY();
          boolean crop = block == Blocks.WHEAT && pos.getY() == wall.getY() && pos.getZ() < wall.getZ() + 2;
          boolean floor = pos.getY() < wall.getY();
          level.setBlock(pos, floor ? (block == Blocks.WHEAT ? Blocks.FARMLAND : Blocks.STONE).defaultBlockState() : solid ? block.defaultBlockState() : crop ? block.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7) : Blocks.AIR.defaultBlockState(), 2);
        }
        ServerPlayer player = player(level);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool(name, 5));
        boolean crops = block == Blocks.WHEAT;
        player.teleportTo(level, wall.getX() + 0.5, wall.getY(), wall.getZ() + (crops ? 3.5 : 2.5), java.util.Set.of(), 180, crops ? 45 : 0, true);
        return 0;
      });
      context.waitTicks(10);
      int count = context.computeOnClient(client -> ToolRenderEvents.getOutlines().size());
      shot("area_" + name);
      boolean large = !List.of("pickaxe", "kama", "mattock").contains(name); // these get their area with upgrades
      say("area " + name + ": " + count);
      result("herramientas grandes: marcan los bloques", name, large == count > 0 ? null : "marca " + count);
      if (!name.equals("scythe") && !name.equals("kama")) {
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(4);
        int cracks = context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.blockBreakingRenderStates.size());
        shot("grietas_" + name);
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        say("grietas " + name + ": " + cracks);
        context.waitTicks(5);
      }
    }
  }


  /* Lightning */

  private void lightning() {
    BlockPos rod = origin.offset(0, 0, 20);
    game.getServer().runCommand("weather thunder");
    context.waitTicks(150);
    for (boolean channeling : new boolean[] {true, false}) {
      int before = server(level -> {
        level.setBlockAndUpdate(rod, BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("lightning_rod")).defaultBlockState());
        ServerPlayer player = player(level);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        ItemStack stack = tool("javelin", 1);
        ToolStack tool = ToolStack.from(stack);
        if (channeling) tool.addModifier(slimeknights.tconstruct.tools.data.ModifierIds.channeling, 1);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool.copyStack(stack));
        player.teleportTo(level, rod.getX() + 0.5, rod.getY(), rod.getZ() + 5.5, java.util.Set.of(), 180, 11, true);
        return 0;
      });
      context.waitTicks(10);
      context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
      context.waitTicks(40);
      context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
      boolean struck = false;
      for (int i = 0; i < 30 && !struck; i++) {
        context.waitTick();
        struck = server(level -> !level.getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class, new AABB(rod).inflate(3), bolt -> bolt.getCause() != null).isEmpty()); // the storm sends its own to the rod, without a player
      }
      result("lanza con rayo en el pararrayos", channeling ? "llama al rayo" : "sin la mejora no", struck == channeling ? null : "rayo " + struck + ", tormenta " + server(ServerLevel::isThundering));
    }
  }
}
