package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectManager;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.modifiers.severing.SeveringRecipe;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Every block, item, fluid, effect, creature and head of the mod, used in the world */
class WorldEverything extends EverythingTests {
  private WorldEverything(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    WorldEverything tests = new WorldEverything(context, game, origin);
    tests.command("gamerule spawn_mobs false");
    tests.command("gamerule keep_inventory true");
    tests.command("forceload add %d %d %d %d".formatted(origin.getX(), origin.getZ(), origin.getX() + 80, origin.getZ() + 80));
    context.waitTicks(20);
    tests.blocks();
    tests.states();
    tests.items();
    tests.fluids();
    tests.cannons();
    tests.effects();
    tests.creatures();
    tests.severing();
    context.waitTicks(20);
    game.close();
    finish();
  }

  private static String describe(Throwable error) {
    while (error.getCause() != null) error = error.getCause();
    return error + " " + java.util.Arrays.stream(error.getStackTrace()).filter(e -> e.getClassName().startsWith("slimeknights") || e.getClassName().contains("minecraft")).limit(6).map(StackTraceElement::toString).toList();
  }

  private static boolean ours(net.minecraft.resources.Identifier id) {
    return id.getNamespace().equals(TConstruct.MOD_ID);
  }

  private static List<Block> ourBlocks() {
    return BuiltInRegistries.BLOCK.stream().filter(block -> ours(BuiltInRegistries.BLOCK.getKey(block))).toList();
  }

  private static String name(Block block) {
    return BuiltInRegistries.BLOCK.getKey(block).getPath();
  }

  private ServerPlayer player(MinecraftServer server) {
    return server.getPlayerList().getPlayers().getFirst();
  }

  private static void floor(ServerLevel level, BlockPos pos, Block block) {
    for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 4, 2))) level.setBlock(p, p.getY() < pos.getY() ? block.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
  }

  private static BlockHitResult hit(BlockPos pos, Direction side) {
    return new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
  }

  private static List<ItemStack> pickUp(ServerLevel level, BlockPos pos) {
    List<ItemStack> list = new ArrayList<>();
    for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6))) {
      list.add(item.getItem().copy());
      item.discard();
    }
    return list;
  }

  /** Placed from the hand, clicked, clicked with things, and mined in survival */
  private void blocks() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      BlockPos pos = origin.offset(8, 1, 8);
      List<ItemStack> hands = List.of(ItemStack.EMPTY, new ItemStack(Items.BUCKET), new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.STICK), new ItemStack(Items.SHEARS), new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE), new ItemStack(Items.BONE_MEAL, 5), new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.OAK_PLANKS, 5), new ItemStack(Items.GLASS_BOTTLE));
      int noItem = 0;
      Set<String> nothing = new TreeSet<>();
      for (Block block : ourBlocks()) {
        if (block instanceof LiquidBlock) continue;
        String name = name(block);
        if (!(block.asItem() instanceof BlockItem item)) {
          noItem++;
          continue;
        }
        String error = null;
        try {
          player.setGameMode(GameType.SURVIVAL);
          player.removeAllEffects();
          player.setHealth(20);
          player.snapTo(pos.getX() - 1.5, pos.getY(), pos.getZ() + 0.5, -90, 30);
          ItemStack stack = new ItemStack(item, 2);
          // the ground that each one needs
          Direction side = Direction.UP;
          BlockPos clicked = pos.below();
          boolean placed = false;
          for (Block ground : new Block[]{Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.FARMLAND, BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("earth_slime_dirt")), BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("sky_slime_dirt")), BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("ender_slime_dirt")), BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("ichor_slime_dirt")), Blocks.NETHERRACK, Blocks.SOUL_SAND, Blocks.WATER}) {
            floor(level, pos, ground);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(clicked, side)));
            if (level.getBlockState(pos).is(block)) {
              placed = true;
              break;
            }
          }
          if (!placed) {
            // from the ceiling or a wall
            for (Direction dir : new Direction[]{Direction.DOWN, Direction.SOUTH, Direction.NORTH, Direction.EAST}) {
              for (Block ground : new Block[]{Blocks.STONE, BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("sky_congealed_slime")), BuiltInRegistries.BLOCK.getValue(TConstruct.getResource("seared_fuel_tank"))}) {
                floor(level, pos, Blocks.STONE);
                level.setBlock(pos.relative(dir.getOpposite()), ground.defaultBlockState(), 3);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
                player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(pos.relative(dir.getOpposite()), dir)));
                if (level.getBlockState(pos).is(block)) placed = true;
                if (placed) break;
              }
              if (placed) break;
            }
          }
          Set<String> around = new TreeSet<>();
          for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) if (!level.getBlockState(p).isAir()) around.add(name(level.getBlockState(p).getBlock()));
          if (!placed) {
            result("bloques puestos con la mano", name, "no se pudo poner, hay " + around);
            continue;
          }
          result("bloques puestos con la mano", name, player.getMainHandItem().getCount() == 1 ? null : "no gasto el objeto " + player.getMainHandItem());
          // clicked with nothing and with every kind of thing
          BlockState state = level.getBlockState(pos);
          for (ItemStack hand : hands) {
            for (Direction dir : new Direction[]{Direction.UP, Direction.WEST}) {
              if (!level.getBlockState(pos).is(block)) level.setBlock(pos, state, 3);
              player.setItemInHand(InteractionHand.MAIN_HAND, hand.copy());
              player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit(pos, dir));
              if (player.containerMenu != player.inventoryMenu) {
                player.containerMenu.broadcastChanges();
                player.closeContainer();
              }
              player.stopRiding();
            }
          }
          if (!level.getBlockState(pos).is(block)) level.setBlock(pos, state, 3);
          level.getBlockState(pos).attack(level, pos, player);
          level.updateNeighborsAt(pos, block);
          for (int i = 0; i < 20 && level.getBlockState(pos).is(block); i++) {
            level.getBlockState(pos).tick(level, pos, level.getRandom());
            if (level.getBlockState(pos).is(block)) level.getBlockState(pos).randomTick(level, pos, level.getRandom());
          }
          if (level.getBlockState(pos).is(block)) block.stepOn(level, pos, level.getBlockState(pos), player);
          block.fallOn(level, state, pos, player, 5);
          result("bloques tocados y usados", name, null);
          // mined
          player.getInventory().clearContent();
          player.removeAllEffects();
          floor(level, pos, Blocks.STONE);
          pickUp(level, pos);
          level.setBlock(pos, state, 2 | 16);
          float hardness = state.getDestroySpeed(level, pos);
          ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
          for (Item try_ : new Item[]{Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.SHEARS}) if (!tool.isCorrectToolForDrops(state) && new ItemStack(try_).isCorrectToolForDrops(state)) tool = new ItemStack(try_);
          player.setItemInHand(InteractionHand.MAIN_HAND, tool);
          if (hardness >= 0) {
            player.gameMode.destroyBlock(pos);
            List<ItemStack> drops = pickUp(level, pos);
            if (!level.getBlockState(pos).isAir() && level.getBlockState(pos).is(block)) error = "no se rompio";
            else if (drops.stream().noneMatch(drop -> drop.is(item))) {
              nothing.add(name + "=" + drops.stream().map(d -> id(d.getItem())).distinct().toList());
              // then silk touch must give it
              level.setBlock(pos, state, 2 | 16);
              tool.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
              player.setItemInHand(InteractionHand.MAIN_HAND, tool);
              player.gameMode.destroyBlock(pos);
              List<ItemStack> silk = pickUp(level, pos);
              if (silk.isEmpty() && drops.isEmpty()) {
                level.setBlock(pos, state, 2 | 16);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                player.gameMode.destroyBlock(pos);
                // same as the original, compared with its files
                boolean none = name.endsWith("_cake") || name.startsWith("budding_") || name.equals("glow");
                if (pickUp(level, pos).isEmpty() != none) error = none ? "no deberia soltar nada" : "no suelta nada, ni con toque de seda ni con tijeras";
              }
            }
          }
          result("bloques picados", name, error);
        } catch (Throwable e) {
          result("bloques puestos, usados y picados sin error", name, describe(e));
        }
      }
      say("bloques sin objeto propio (paredes, macetas y parecidos) " + noItem);
      say("al picarlos sueltan otra cosa: " + nothing);
      floor(level, pos, Blocks.STONE);
      player.getInventory().clearContent();
    });
    context.waitTicks(10);
  }

  /** Every state of every block, also those without item: shape, light, neighbours, save and load */
  private void states() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      BlockPos pos = origin.offset(8, 1, 8);
      int[] total = {0};
      for (Block block : ourBlocks()) {
        String error = null;
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
          total[0]++;
          try {
            level.setBlock(pos, state, 2 | 16);
            state.getShape(level, pos, CollisionContext.of(player));
            state.getCollisionShape(level, pos);
            state.getOcclusionShape();
            state.getInteractionShape(level, pos);
            state.getLightEmission();
            state.getMapColor(level, pos);
            block.defaultBlockState().is(block);
            if (state.hasAnalogOutputSignal()) state.getAnalogOutputSignal(level, pos, Direction.NORTH);
            for (Direction dir : Direction.values()) {
              state.getSignal(level, pos, dir);
              state.getDirectSignal(level, pos, dir);
            }
            state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
            state.mirror(net.minecraft.world.level.block.Mirror.LEFT_RIGHT);
            state.getCloneItemStack(level, pos, true);
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
              var tag = be.saveWithFullMetadata(server.registryAccess());
              BlockEntity copy = BlockEntity.loadStatic(pos, state, tag, server.registryAccess());
              if (copy == null) error = "no se carga " + state;
              else if (!copy.saveWithFullMetadata(server.registryAccess()).equals(tag)) error = "cambia al guardar " + tag + " " + copy.saveWithFullMetadata(server.registryAccess());
              be.getUpdateTag(server.registryAccess());
            } else if (state.hasBlockEntity() && state.toString().indexOf("in_structure=false") < 0) error = "sin datos " + state;
            for (Direction dir : Direction.values()) level.setBlock(pos.relative(dir), Blocks.STONE.defaultBlockState(), 3);
            for (Direction dir : Direction.values()) if (dir != Direction.DOWN) level.setBlock(pos.relative(dir), Blocks.AIR.defaultBlockState(), 3);
          } catch (Throwable e) {
            error = state + ": " + describe(e);
          }
          level.removeBlockEntity(pos);
          level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        result("bloques en todos sus estados", name(block), error);
      }
      say("estados de bloque probados " + total[0]);
      pickUp(level, pos);
    });
    context.waitTicks(10);
  }

  /** Every item that is not a block or a tool, in the air, on the ground, on a creature, held and eaten */
  private void items() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      BlockPos pos = origin.offset(8, 1, 8);
      for (Item item : BuiltInRegistries.ITEM) {
        if (!ours(BuiltInRegistries.ITEM.getKey(item)) || item instanceof BlockItem || item instanceof IModifiable) continue;
        String error = null;
        Set<String> did = new TreeSet<>();
        Mob husk = null, sheep = null;
        try {
          floor(level, pos, Blocks.GRASS_BLOCK);
          player.setGameMode(GameType.SURVIVAL);
          player.getInventory().clearContent();
          player.setHealth(20);
          player.snapTo(pos.getX() - 1.5, pos.getY(), pos.getZ() + 0.5, -90, 30);
          husk = (Mob)EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
          sheep = (Mob)EntityTypes.SHEEP.create(level, EntitySpawnReason.COMMAND);
          for (Mob mob : List.of(husk, sheep)) {
            mob.setNoAi(true);
            mob.snapTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + (mob == husk ? 1.5 : -0.5));
            level.addFreshEntity(mob);
          }
          ItemStack stack = item.getDefaultInstance();
          stack.getHoverName().getString();
          for (InteractionHand hand : InteractionHand.values()) {
            for (boolean sneak : new boolean[]{false, true}) {
              player.setShiftKeyDown(sneak);
              player.getFoodData().setFoodLevel(5);
              player.setItemInHand(hand, stack.copy());
              if (player.getItemInHand(hand).use(level, player, hand).consumesAction()) did.add("aire");
              if (player.isUsingItem()) {
                did.add("se usa manteniendo");
                for (int t = 0; t < 45 && player.isUsingItem(); t++) player.doTick();
                player.releaseUsingItem();
              }
              if (player.containerMenu != player.inventoryMenu) {
                did.add("pantalla");
                player.closeContainer();
              }
              player.setItemInHand(hand, stack.copy());
              if (player.getItemInHand(hand).useOn(new UseOnContext(player, hand, hit(pos.below(), Direction.UP))).consumesAction()) did.add("suelo");
              for (Mob mob : List.of(husk, sheep)) {
                player.setItemInHand(hand, stack.copy());
                if (mob.isAlive() && player.interactOn(mob, hand, Vec3.ZERO).consumesAction()) did.add("criatura");
              }
              player.setItemInHand(hand, ItemStack.EMPTY);
            }
          }
          player.setShiftKeyDown(false);
          player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
          if (husk.isAlive()) player.attack(husk);
          for (int t = 0; t < 3; t++) stack.inventoryTick(level, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
          player.drop(stack.copy(), false);
        } catch (Throwable e) {
          error = describe(e);
        }
        if (husk != null) husk.discard();
        if (sheep != null) sheep.discard();
        pickUp(level, pos);
        for (Entity entity : level.getEntities(player, new AABB(pos).inflate(20), e -> !(e instanceof Player))) {
          for (int t = 0; t < 5 && entity.isAlive(); t++) entity.tick();
          entity.discard();
        }
        result("objetos usados", id(item), error);
        if (!did.isEmpty()) say("objeto " + id(item) + " hace algo en: " + did);
      }
      floor(level, pos, Blocks.STONE);
      player.getInventory().clearContent();
      player.removeAllEffects();
      player.clearFire();
      player.setGameMode(GameType.CREATIVE);
    });
    context.waitTicks(10);
  }

  /** Every fluid with its bucket: poured, touched and picked up again */
  @SuppressWarnings("unchecked")
  private void fluids() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      BlockPos pos = origin.offset(8, 1, 8);
      for (Fluid fluid : BuiltInRegistries.FLUID) {
        if (!ours(BuiltInRegistries.FLUID.getKey(fluid)) || !fluid.isSource(fluid.defaultFluidState())) continue;
        String error = null;
        try {
          // it is a key in the last version
          Object key = fluid.getBucket();
          Item bucket = key instanceof Item same ? same : BuiltInRegistries.ITEM.getValue((net.minecraft.resources.ResourceKey<Item>)key);
          if (bucket == Items.AIR) {
            say("liquido sin balde " + id(fluid));
            result("liquidos con balde", id(fluid), fluid.defaultFluidState().createLegacyBlock().isAir() ? null : "tiene bloque pero no balde");
            continue;
          }
          floor(level, pos, Blocks.STONE);
          for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) if (Math.max(Math.abs(p.getX() - pos.getX()), Math.abs(p.getZ() - pos.getZ())) == 2) level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
          player.setGameMode(GameType.SURVIVAL);
          player.snapTo(pos.getX() + 0.5, pos.getY() + 2, pos.getZ() - 0.5, 0, 75);
          player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bucket));
          player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
          BlockPos found = null;
          for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) if (level.getFluidState(p).getType() == fluid) found = p.immutable();
          boolean block = !fluid.defaultFluidState().createLegacyBlock().isAir();
          if (!block) error = null;
          else if (found == null) error = "no se vacio el balde";
          else if (!player.getMainHandItem().is(Items.BUCKET)) error = "queda " + player.getMainHandItem();
          else {
            Mob husk = (Mob)EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
            husk.snapTo(found.getX() + 0.5, found.getY(), found.getZ() + 0.5);
            level.addFreshEntity(husk);
            for (int i = 0; i < 25; i++) husk.tick();
            husk.discard();
            for (int i = 0; i < 5; i++) level.getFluidState(found).tick(level, found, level.getBlockState(found));
            // the two liquids of the game beside it
            for (Block other : new Block[]{Blocks.WATER, Blocks.LAVA}) {
              level.setBlock(found.above(), other.defaultBlockState(), 3);
              level.setBlock(found.above(), Blocks.AIR.defaultBlockState(), 3);
            }
            if (level.getFluidState(found).getType() != fluid) level.setBlock(found, fluid.defaultFluidState().createLegacyBlock(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            player.snapTo(found.getX() + 0.5, found.getY() + 1, found.getZ() + 0.5, 0, 90);
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
            if (!player.getMainHandItem().is(bucket)) error = "no se levanta, queda " + player.getMainHandItem();
          }
        } catch (Throwable e) {
          error = describe(e);
        }
        result("liquidos con balde", id(fluid), error);
      }
      floor(level, pos, Blocks.STONE);
      player.getInventory().clearContent();
      player.removeAllEffects();
      player.clearFire();
      player.setGameMode(GameType.CREATIVE);
    });
    context.waitTicks(10);
  }

  /** Every fluid that does something, shot by the cannon at a creature and at a block */
  private void cannons() {
    clean();
    List<Fluid> list = new ArrayList<>();
    // what each one does to blocks, on top of the block which it changes
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      BlockPos pos = origin.offset(8, 1, 8);
      for (Fluid fluid : BuiltInRegistries.FLUID) {
        if (!fluid.isSource(fluid.defaultFluidState())) continue;
        var effects = FluidEffectManager.INSTANCE.find(fluid);
        if (!effects.hasBlockEffects()) continue;
        String error = null;
        List<String> works = new ArrayList<>();
        player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.STONE, 64));
        player(server).snapTo(pos.getX() - 2.5, pos.getY(), pos.getZ() + 0.5, -90, 30);
        try {
          for (Block target : new Block[]{Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.FARMLAND, Blocks.WHEAT, Blocks.FIRE, Blocks.SHORT_GRASS, Blocks.WATER, Blocks.LAVA, Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.GLASS, Blocks.ICE, Blocks.SNOW, Blocks.OBSIDIAN, Blocks.COBBLESTONE, Blocks.SAND, Blocks.CAMPFIRE, Blocks.CAULDRON, Blocks.RED_MUSHROOM, Blocks.LEVER}) {
            floor(level, pos, target == Blocks.WHEAT ? Blocks.FARMLAND : Blocks.GRASS_BLOCK);
            level.setBlock(pos, target.defaultBlockState(), 2 | 16);
            FluidStack stack = id(fluid).equals("potion") ? slimeknights.tconstruct.fluids.fluids.PotionFluidType.potionFluid(net.minecraft.world.item.alchemy.Potions.STRENGTH.value(), 1000) : new FluidStack(fluid, 1000);
            int used = effects.applyToBlock(stack, 1, slimeknights.tconstruct.library.modifiers.fluid.FluidEffectContext.builder(level).user((net.minecraft.world.entity.player.Player)player(server)).stack(new ItemStack(Blocks.STONE, 4)).block(new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5), Direction.UP, pos, false)), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE);
            if (used > 0) works.add(id(target.asItem()) + " " + used);
          }
        } catch (Throwable e) {
          error = describe(e);
        }
        say("liquido sobre bloques " + id(fluid) + ": " + works);
        result("liquidos que hacen algo a los bloques", id(fluid), error != null ? error : works.isEmpty() ? "no hace nada en ninguno" : null);
      }
      floor(level, pos, Blocks.STONE);
    });
    clean();
    game.getServer().runOnServer(server -> {
      Set<Object> seen = new java.util.HashSet<>();
      for (Fluid fluid : BuiltInRegistries.FLUID) {
        if (!fluid.isSource(fluid.defaultFluidState())) continue;
        var effects = FluidEffectManager.INSTANCE.find(fluid);
        if (!effects.hasEffects()) continue;
        seen.add(effects);
        list.add(fluid);
      }
      say("liquidos con efecto " + list.size() + ", archivos de efecto usados " + seen.size());
      ServerLevel level = server.overworld();
      for (int i = 0; i < list.size() * 2; i++) {
        boolean mob = i % 2 == 0;
        BlockPos pos = spot(i, 4).above();
        level.setBlock(pos, TinkerSmeltery.searedFluidCannon.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        ((ITankBlockEntity)level.getBlockEntity(pos)).getTank().setFluid(new FluidStack(list.get(i / 2), 2000));
        level.setBlock(pos.below().east(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(pos.below().east(2), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(pos.east(3), Blocks.STONE.defaultBlockState(), 3);
        if (mob) {
          Mob husk = (Mob)EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
          husk.setNoAi(true);
          husk.setPersistenceRequired();
          husk.snapTo(pos.getX() + 2.2, pos.getY(), pos.getZ() + 0.5);
          level.addFreshEntity(husk);
        } else {
          level.setBlock(pos.east(2), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
          level.setBlock(pos.east(2).above(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        }
      }
    });
    context.waitTicks(10);
    for (int shot = 0; shot < 3; shot++) {
      for (boolean on : new boolean[]{true, false}) {
        game.getServer().runOnServer(server -> {
          for (int i = 0; i < list.size() * 2; i++) server.overworld().setBlock(spot(i, 4).above(2), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState(), 3);
        });
        context.waitTicks(15);
      }
      if (shot == 0) shot("all_cannons");
    }
    context.waitTicks(40);
    game.getServer().runOnServer(server -> {
      for (int i = 0; i < list.size() * 2; i++) {
        BlockEntity be = server.overworld().getBlockEntity(spot(i, 4).above());
        // some explode and take the cannon
        int left = be instanceof ITankBlockEntity tank ? tank.getTank().getFluidAmount() : -1;
        boolean mob = i % 2 == 0;
        boolean can = !mob || FluidEffectManager.INSTANCE.find(list.get(i / 2)).hasEntityEffects();
        result(mob ? "liquidos disparados a una criatura" : "liquidos disparados a un bloque", id(list.get(i / 2)), left < 2000 ? null : "no disparo");
      }
    });
  }

  private void effects() {
    clean();
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      BlockPos pos = origin.offset(8, 1, 8);
      floor(level, pos, Blocks.STONE);
      for (MobEffect effect : BuiltInRegistries.MOB_EFFECT) {
        if (!ours(BuiltInRegistries.MOB_EFFECT.getKey(effect))) continue;
        String error = null;
        // the player explodes when this one ends
        boolean deadly = BuiltInRegistries.MOB_EFFECT.getKey(effect).getPath().equals("self_destructing");
        deathExpected = deadly;
        try {
          player.setGameMode(GameType.SURVIVAL);
          Mob husk = (Mob)EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
          husk.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
          level.addFreshEntity(husk);
          player.snapTo(pos.getX() - 0.5, pos.getY(), pos.getZ() + 0.5);
          for (int amplifier : new int[]{0, 3}) {
            for (LivingEntity target : List.of(husk, player)) {
              // once is enough, there is protection after respawn
              if (deadly && amplifier > 0) continue;
              target.removeAllEffects();
              target.setHealth(target.getMaxHealth());
              if (!target.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 60, amplifier))) error = "no se aplica";
              for (int t = 0; t < 65 && target.isAlive(); t++) {
                if (target instanceof ServerPlayer p) p.doTick();
                else target.tick();
                if (t == 20) target.hurtServer(level, level.damageSources().generic(), 1);
                if (t == 25 && target.isAlive()) target.causeFallDamage(4, 1, level.damageSources().fall());
              }
              if (target == player) {
                if (target.isAlive() == deadly) error = deadly ? "no explota" : "mata al personaje";
                if (!target.isAlive()) {
                  player = server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
                  player.setGameMode(GameType.SURVIVAL);
                  player.snapTo(pos.getX() - 0.5, pos.getY(), pos.getZ() + 0.5);
                  continue;
                }
              }
              if (target.isAlive() && target.hasEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect))) error = "no se termina";
            }
          }
          husk.discard();
          deathExpected = false;
        } catch (Throwable e) {
          error = describe(e);
        }
        result("efectos", BuiltInRegistries.MOB_EFFECT.getKey(effect).getPath(), error);
      }
      player.removeAllEffects();
      player.setHealth(20);
      player.setGameMode(GameType.CREATIVE);
    });
    context.waitTicks(10);
  }

  private void creatures() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      BlockPos pos = origin.offset(20, 1, 20);
      for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
        if (!ours(BuiltInRegistries.ENTITY_TYPE.getKey(type))) continue;
        String error = null;
        try {
          floor(level, pos, Blocks.STONE);
          Entity entity = type.create(level, EntitySpawnReason.COMMAND);
          if (entity == null) error = "no se crea";
          else {
            entity.snapTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
            if (entity instanceof Mob mob) mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
            level.addFreshEntity(entity);
            for (int t = 0; t < 40 && entity.isAlive(); t++) entity.tick();
            if (entity.isAlive()) {
              var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, server.registryAccess());
              boolean saved = entity.save(output);
              if (saved) {
                Entity copy = type.create(level, EntitySpawnReason.COMMAND);
                copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, server.registryAccess(), output.buildResult()));
                if (!copy.getUUID().equals(entity.getUUID())) error = "no se carga al guardar";
              }
              player.interactOn(entity, InteractionHand.MAIN_HAND, Vec3.ZERO);
              if (entity instanceof LivingEntity living) {
                living.hurtServer(level, level.damageSources().playerAttack(player), 1);
                living.kill(level);
                if (living.isAlive()) error = "no se muere";
              }
            }
            entity.discard();
          }
        } catch (Throwable e) {
          error = describe(e);
        }
        result("criaturas y entidades del mod", BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), error);
        for (Entity left : level.getEntities(player, new AABB(pos).inflate(12), e -> !(e instanceof Player))) left.discard();
      }
    });
  }

  /** Every head and piece cut from each creature, killing it with a cleaver */
  private void severing() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = player(server);
      player.setGameMode(GameType.CREATIVE);
      BlockPos pos = origin.offset(20, 1, 20);
      ToolStack tool = ToolStack.copyFrom(ToolBuildHandler.buildItemRandomMaterials((IModifiable)BuiltInRegistries.ITEM.getValue(TConstruct.getResource("cleaver")), net.minecraft.util.RandomSource.create(4)));
      tool.addModifier(new ModifierId("tconstruct", "severing"), 100);
      ItemStack weapon = tool.createStack();
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        if (holder.value().getType() != TinkerRecipeTypes.SEVERING.get() || !(holder.value() instanceof SeveringRecipe recipe)) continue;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
          if (!recipe.matches(type)) continue;
          String error = null;
          List<ItemStack> drops = new ArrayList<>();
          try {
            if (type == EntityTypes.PLAYER) {
              result("cabezas y partes cortadas", holder.id().identifier().getPath() + " jugador", recipe.getOutput(player).isEmpty() ? "sin cabeza" : null);
              continue;
            }
            for (int attempt = 0; attempt < 5 && drops.stream().noneMatch(d -> d.is(recipe.getOutput().getItem())); attempt++) {
              floor(level, pos, Blocks.STONE);
              LivingEntity entity = (LivingEntity)type.create(level, EntitySpawnReason.COMMAND);
              entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
              level.addFreshEntity(entity);
              player.snapTo(pos.getX() - 1, pos.getY(), pos.getZ() + 0.5);
              player.setItemInHand(InteractionHand.MAIN_HAND, weapon.copy());
              if (entity.getHealth() > 1) entity.setHealth(1);
              entity.hurtServer(level, level.damageSources().playerAttack(player), 1000);
              if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) entity.die(level.damageSources().playerAttack(player));
              drops.addAll(pickUp(level, pos));
              entity.discard();
            }
            if (drops.stream().noneMatch(d -> d.is(recipe.getOutput().getItem()))) error = "esperaba " + recipe.getOutput() + " y solto " + drops;
          } catch (Throwable e) {
            error = describe(e);
          }
          result("cabezas y partes cortadas", holder.id().identifier().getPath() + " " + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), error);
          for (Entity left : level.getEntities(player, new AABB(pos).inflate(12), e -> !(e instanceof Player))) left.discard();
        }
      }
      player.getInventory().clearContent();
    });
  }
}
