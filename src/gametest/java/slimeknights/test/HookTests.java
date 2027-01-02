package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.block.component.SearedBlock;

import java.util.List;
import java.util.function.Function;

/** Things that the original does through hooks which the game no longer has */
class HookTests extends EverythingTests {
  private HookTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    HookTests tests = new HookTests(context, game, origin);
    context.waitTicks(20);
    tests.tables();
    tests.saved();
    tests.paths();
    tests.contents();
    tests.hotbar();
    tests.effects();
    tests.stacks();
    context.waitTicks(10);
    game.close();
    finish();
  }

  private void check(String name, Function<ServerLevel,String> test) {
    game.getServer().runOnServer(server -> {
      String error;
      try {
        error = test.apply(server.overworld());
      } catch (Throwable e) {
        error = e + " " + List.of(e.getStackTrace()).subList(0, Math.min(5, e.getStackTrace().length));
      }
      say("enganche " + name + ": " + (error == null ? "bien" : error));
      result("funciones del original reconectadas", name, error);
    });
  }

  private static ItemStack tool(String name, int seed) {
    return ToolBuildHandler.buildItemRandomMaterials((IModifiable)BuiltInRegistries.ITEM.getValue(TConstruct.getResource(name)), RandomSource.create(seed));
  }

  private static ServerPlayer player(ServerLevel level) {
    return level.getServer().getPlayerList().getPlayers().getFirst();
  }

  /** The tables of the game must not touch the tools */
  private void tables() {
    for (Item item : BuiltInRegistries.ITEM) {
      if (!(item instanceof IModifiable) || !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(TConstruct.MOD_ID)) continue;
      String name = id(item);
      game.getServer().runOnServer(server -> {
        ServerLevel level = server.overworld();
        ServerPlayer player = player(level);
        String error = null;
        try {
          ItemStack a = tool(name, 1), b = tool(name, 2);
          a.setDamageValue(5);
          b.setDamageValue(9);
          CraftingInput input = CraftingInput.of(2, 1, List.of(a.copy(), b.copy()));
          var recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
          if (recipe.isPresent()) error = "se juntan en la mesa de trabajo: " + recipe.get().id();
          GrindstoneMenu grindstone = new GrindstoneMenu(1, player.getInventory(), ContainerLevelAccess.create(level, origin));
          grindstone.getSlot(0).set(a.copy());
          grindstone.getSlot(1).set(b.copy());
          if (grindstone.getSlot(2).hasItem()) error = "se juntan en la piedra de afilar: " + grindstone.getSlot(2).getItem();
          for (var enchantment : server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList()) {
            if (a.isEnchantable()) error = "se encanta en la mesa";
            AnvilMenu anvil = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(level, origin));
            anvil.getSlot(0).set(a.copy());
            anvil.getSlot(1).set(EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1)));
            player.giveExperienceLevels(30);
            anvil.createResult();
            if (anvil.getSlot(2).hasItem()) error = "acepta el libro " + enchantment.key().identifier();
          }
        } catch (Throwable e) {
          error = e + " " + List.of(e.getStackTrace()).subList(0, Math.min(5, e.getStackTrace().length));
        }
        result("herramientas en mesa, piedra de afilar y yunque del juego", name, error);
      });
    }
  }

  /** Stats are made again when loading */
  private void saved() {
    check("al cargar una herramienta guardada se rehacen sus valores", level -> {
      ItemStack stack = tool("pickaxe", 3);
      CompoundTag stats = stack.getTag().getCompoundOrEmpty(ToolStack.TAG_STATS).copy();
      if (stats.isEmpty()) return "no tiene valores";
      CompoundTag old = stats.copy();
      for (String key : stats.keySet()) old.putFloat(key, 1);
      ItemStack changed = stack.copy();
      changed.getTag().put(ToolStack.TAG_STATS, old);
      var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
      ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, changed).getOrThrow()).getOrThrow();
      CompoundTag now = loaded.getTag().getCompoundOrEmpty(ToolStack.TAG_STATS);
      return now.equals(stats) ? null : "quedo " + now + " y era " + stats;
    });
    check("una herramienta guardada vuelve igual", level -> {
      var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
      for (Item item : BuiltInRegistries.ITEM) {
        if (!(item instanceof IModifiable) || !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(TConstruct.MOD_ID)) continue;
        ItemStack stack = tool(id(item), 6);
        ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, stack).getOrThrow()).getOrThrow();
        if (!ItemStack.matches(stack, loaded)) return id(item) + " " + stack.getTag() + " " + loaded.getTag();
      }
      return null;
    });
  }

  private void paths() {
    BlockPos pos = origin.offset(4, 1, 4);
    check("las criaturas ven el peligro de cada bloque", level -> {
      String error = "";
      BlockState brick = BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("seared_bricks")).defaultBlockState();
      Object[][] cases = {{"punji", null, PathType.DAMAGING}, {"seared_bricks", true, PathType.FIRE}, {"seared_bricks", false, PathType.OPEN}, {"smeltery_controller", true, PathType.FIRE}, {"seared_duct", true, PathType.FIRE}, {"earth_congealed_slime", null, PathType.STICKY_HONEY}, {"knightmetal_block", null, PathType.DAMAGING}};
      for (Object[] one : cases) {
        var block = BuiltInRegistries.BLOCK.getValue(TConstruct.getResource((String)one[0]));
        if (block == Blocks.AIR) {
          error += " no hay " + one[0];
          continue;
        }
        BlockState state = block.defaultBlockState();
        if (one[1] != null) state = state.setValue(SearedBlock.IN_STRUCTURE, (Boolean)one[1]);
        level.setBlock(pos, state, 2 | 16);
        Mob husk = (Mob)EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
        husk.snapTo(pos.getX() + 3, pos.getY(), pos.getZ());
        PathType type = WalkNodeEvaluator.getPathTypeStatic(husk, pos);
        if (type != one[2]) error += " " + one[0] + " da " + type + " y era " + one[2];
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      }
      return error.isEmpty() ? null : error;
    });
  }

  /** What is inside of each block falls when it breaks */
  private void contents() {
    BlockPos pos = origin.offset(4, 1, 4);
    for (var block : BuiltInRegistries.BLOCK) {
      var key = BuiltInRegistries.BLOCK.getKey(block);
      if (!key.getNamespace().equals(TConstruct.MOD_ID) || !block.defaultBlockState().hasBlockEntity()) continue;
      game.getServer().runOnServer(server -> {
        ServerLevel level = server.overworld();
        String error = null;
        level.setBlock(pos, block.defaultBlockState(), 3);
        var be = level.getBlockEntity(pos);
        var handler = be == null ? null : be.getCapability(slimeknights.mantle.platform.legacy.ForgeCapabilities.ITEM_HANDLER).orElse(null);
        if (be instanceof net.minecraft.world.Container || handler != null) {
          int inside = 0;
          for (ItemStack stack : List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(BuiltInRegistries.ITEM.getValue(TConstruct.getResource("ingot_cast"))), new ItemStack(BuiltInRegistries.ITEM.getValue(TConstruct.getResource("pattern"))), new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.COAL), tool("pickaxe", 1))) {
            for (int slot = 0; slot < handler.getSlots() && inside == 0; slot++) if (handler.insertItem(slot, stack.copyWithCount(1), false).isEmpty() && !handler.getStackInSlot(slot).isEmpty()) inside++;
          }
          if (inside == 0 && handler instanceof slimeknights.mantle.platform.items.IItemHandlerModifiable set && handler.getSlots() > 0) {
            set.setStackInSlot(0, tool("pickaxe", 1));
            if (!handler.getStackInSlot(0).isEmpty()) inside++;
          }
          if (inside == 0) say("sin lugar para objetos sueltos " + key.getPath());
          else {
            inside = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) inside += handler.getStackInSlot(slot).getCount();
            level.destroyBlock(pos, false);
            int dropped = 0;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4))) {
              dropped += item.getItem().getCount();
              item.discard();
            }
            boolean keeps = key.getPath().endsWith("_chest") || key.getPath().equals("tinkers_chest");
            if (dropped != inside && !keeps) error = "habia " + inside + " y cayeron " + dropped;
            result("bloques que sueltan lo que tienen adentro", key.getPath(), error);
          }
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4))) item.discard();
      });
    }
  }

  private void hotbar() {
    check("al elegir un bloque no se reemplaza la herramienta", level -> {
      ServerPlayer player = player(level);
      player.getInventory().clearContent();
      for (int i = 0; i < 9; i++) player.getInventory().setItem(i, i == 4 ? new ItemStack(Items.DIRT) : tool("pickaxe", i));
      int slot = player.getInventory().getSuitableHotbarSlot();
      player.getInventory().clearContent();
      return slot == 4 ? null : "eligio el lugar " + slot;
    });
    // digs with a tool that changes while digging
    BlockPos wall = origin.offset(0, 1, 2);
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      for (BlockPos p : BlockPos.betweenClosed(origin.offset(-3, 0, -3), origin.offset(3, 4, 3))) level.setBlock(p, p.getY() == origin.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
      level.setBlock(wall, Blocks.OBSIDIAN.defaultBlockState(), 3);
      ServerPlayer player = player(level);
      player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
      player.getInventory().clearContent();
      ItemStack stack = tool("pickaxe", 3);
      stack.setDamageValue(30);
      player.getInventory().setSelectedSlot(0);
      player.getInventory().setItem(0, stack);
      player.teleportTo(origin.getX() + 0.5, origin.getY() + 1, origin.getZ() + 0.5);
    });
    context.waitTicks(10);
    float before = context.computeOnClient(client -> {
      client.gameMode.startDestroyBlock(wall, Direction.NORTH);
      for (int i = 0; i < 12; i++) client.gameMode.continueDestroyBlock(wall, Direction.NORTH);
      return (float)client.gameMode.getDestroyStage();
    });
    float after = context.computeOnClient(client -> {
      ItemStack held = client.player.getMainHandItem().copy();
      held.setDamageValue(held.getDamageValue() - 1);
      client.player.getInventory().setItem(0, held);
      for (int i = 0; i < 12; i++) client.gameMode.continueDestroyBlock(wall, Direction.NORTH);
      return (float)client.gameMode.getDestroyStage();
    });
    context.runOnClient(client -> client.gameMode.stopDestroyBlock());
    say("rotura " + before + " y despues " + after);
    result("funciones del original reconectadas", "seguir picando aunque la herramienta se repare sola", after >= before && after > 0 ? null : "vuelve a empezar: " + before + " y " + after);
  }

  /** Milk and icons of the effects */
  private void effects() {
    check("la leche solo saca los efectos que debe", level -> {
      ServerPlayer player = player(level);
      player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
      String error = "";
      for (var effect : BuiltInRegistries.MOB_EFFECT) {
        var key = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        if (!key.getNamespace().equals(TConstruct.MOD_ID)) continue;
        // from the code of the original
        String name = key.getPath();
        boolean stays = List.of("bleeding", "self_destructing", "teleport_cooldown", "fireball_cooldown", "calcified", "helmet_charging").contains(name) || name.startsWith("momentum") || name.startsWith("insatiable");
        var holder = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
        player.removeAllEffects();
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(holder, 200, 0));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200, 0));
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        milk.finishUsingItem(level, player);
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.POISON)) error += " no saca veneno con " + name;
        if (player.hasEffect(holder) != stays) error += " " + name + (stays ? " se saca" : " queda");
      }
      player.removeAllEffects();
      return error.isEmpty() ? null : error;
    });
    // to look at: three levels of carry, a charging helmet and a normal one
    for (int i = 0; i < 3; i++) {
      int amplifier = i;
      game.getServer().runOnServer(server -> {
        ServerPlayer player = player(server.overworld());
        player.removeAllEffects();
        ItemStack helmet = tool("slime_helmet", 1);
        ToolStack.from(helmet).getPersistentData().putInt(slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook.KEY_DRAWTIME, 100);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, helmet);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(slimeknights.tconstruct.tools.TinkerModifiers.helmetCharging.holder(), 100 - 30 * amplifier, 0, true, false, true));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(slimeknights.tconstruct.gadgets.TinkerGadgets.carryEffect.holder(), 400, amplifier));
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(slimeknights.tconstruct.gadgets.TinkerGadgets.piggyBackpack.get(), amplifier + 1));
      });
      context.waitTicks(4);
      shot("hud_effects_" + i);
    }
    context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
    context.waitTicks(4);
    shot("inventory_effects");
    context.setScreen(() -> null);
  }

  /** Digs a block with a tool in survival */
  private ServerPlayer dig(ServerLevel level, BlockPos pos, ItemStack main, ItemStack off) {
    ServerPlayer player = player(level);
    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    player.removeAllEffects();
    player.getInventory().clearContent();
    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, main);
    player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, off);
    player.snapTo(pos.getX() + 0.5, pos.getY() - 1, pos.getZ() + 3.5, 180, 0);
    player.gameMode.handleBlockBreakAction(pos, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.SOUTH, level.getMaxY(), 0);
    if (!level.getBlockState(pos).isAir()) player.gameMode.destroyBlock(pos);
    return player;
  }

  private void wall(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block) {
    for (BlockPos at : BlockPos.betweenClosed(pos.offset(-3, -3, -2), pos.offset(3, 3, 4))) {
      boolean inside = at.getZ() == pos.getZ() && Math.abs(at.getX() - pos.getX()) < 2 && Math.abs(at.getY() - pos.getY()) < 2;
      level.setBlock(at, (inside ? block : at.getY() == pos.getY() - 2 ? Blocks.BEDROCK : Blocks.AIR).defaultBlockState(), 2 | 16);
    }
    for (var entity : level.getEntities((net.minecraft.world.entity.Entity)null, new AABB(pos).inflate(8), e -> !(e instanceof ServerPlayer))) entity.discard();
  }

  /** Functions added to the items of the game, and experience */
  private void stacks() {
    BlockPos pos = origin.offset(0, 3, 20);
    ItemStack exchanging = game.getServer().computeOnServer(server -> {
      ToolStack tool = ToolStack.copyFrom(tool("pickaxe", 3));
      tool.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId(TConstruct.MOD_ID, "exchanging"), 1);
      return tool.createStack();
    });
    check("intercambio: pone el bloque de la otra mano", level -> {
      wall(level, pos, Blocks.STONE);
      ServerPlayer player = dig(level, pos, exchanging.copy(), new ItemStack(Items.OAK_PLANKS, 5));
      int left = player.getOffhandItem().getCount();
      boolean drops = !level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4), e -> e.getItem().is(Items.COBBLESTONE)).isEmpty();
      return level.getBlockState(pos).is(Blocks.OAK_PLANKS) && left == 4 && drops ? null : "quedo " + level.getBlockState(pos) + ", tablones " + left + ", piedra " + drops;
    });
    check("el balde de nieve en polvo funciona como balde de liquido", level -> {
      ItemStack bucket = new ItemStack(Items.POWDER_SNOW_BUCKET);
      var handler = bucket.getCapability(slimeknights.mantle.platform.legacy.ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
      if (handler == null) return "no tiene liquido";
      FluidStack fluid = handler.getFluidInTank(0);
      return fluid.getAmount() == 1000 && fluid.getFluid() == slimeknights.tconstruct.fluids.TinkerFluids.powderedSnow.get() ? null : "tiene " + fluid.getAmount() + " de " + id(fluid.getFluid());
    });
    for (String name : List.of("pickaxe", "sledge_hammer")) {
      int blocks = name.equals("pickaxe") ? 1 : 9;
      check("experiencia de los minerales con " + name, level -> {
        wall(level, pos, Blocks.EMERALD_ORE);
        dig(level, pos, tool(name, 5), ItemStack.EMPTY);
        int broken = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, 0), pos.offset(1, 1, 0))) if (level.getBlockState(at).isAir()) broken++;
        int xp = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(pos).inflate(5)).stream().mapToInt(orb -> orb.getValue()).sum();
        say("mineral con " + name + ": rotos " + broken + " experiencia " + xp);
        return broken == blocks && xp >= 3 * blocks && xp <= 7 * blocks ? null : "rotos " + broken + " experiencia " + xp;
      });
    }
    game.getServer().runOnServer(server -> player(server.overworld()).getInventory().clearContent());
  }
}
