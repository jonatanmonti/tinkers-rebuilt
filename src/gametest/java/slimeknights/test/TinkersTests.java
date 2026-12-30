package slimeknights.test;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.TinkerWorld;
import slimeknights.tconstruct.world.block.FoliageType;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.platform.items.IItemHandler;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialCastingLookup;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.recipe.melting.MeltingRecipeLookup;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.ModifierIds;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

/** Checks the main features of the mod */
public class TinkersTests {
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  /** Builds a pickaxe in the tinker station */
  static ItemStack pickaxe(GameTestHelper helper, MaterialId head) {
    helper.setBlock(POS, TinkerTables.tinkerStation.get());
    TinkerStationBlockEntity station = helper.getBlockEntity(POS, TinkerStationBlockEntity.class);
    station.setItem(1, TinkerToolParts.pickHead.get().withMaterial(head));
    station.setItem(2, TinkerToolParts.toolHandle.get().withMaterial(MaterialIds.wood));
    station.setItem(3, TinkerToolParts.toolBinding.get().withMaterial(MaterialIds.wood));
    return station.calcResult(null).copy();
  }

  private static void equal(GameTestHelper helper, Object expected, Object actual, String name) {
    helper.assertTrue(expected.equals(actual), name + ": expected " + expected + ", got " + actual);
  }

  @GameTest
  public void buildPickaxe(GameTestHelper helper) {
    ItemStack stack = pickaxe(helper, MaterialIds.iron);
    equal(helper, TinkerTools.pickaxe.get(), stack.getItem(), "Result");
    ToolStack tool = ToolStack.from(stack);
    equal(helper, 3, tool.getMaterials().size(), "Materials");
    helper.assertTrue(tool.getCurrentDurability() > 100, "Durability was " + tool.getCurrentDurability());
    equal(helper, tool.getCurrentDurability(), stack.getMaxDamage(), "Max damage of the stack");
    equal(helper, 1, stack.getMaxStackSize(), "Stack size");
    helper.succeed();
  }

  @GameTest
  public void mineWithPickaxe(GameTestHelper helper) {
    ItemStack stack = pickaxe(helper, MaterialIds.iron);
    helper.assertTrue(stack.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 2, "Speed was " + stack.getDestroySpeed(Blocks.STONE.defaultBlockState()));
    helper.assertTrue(stack.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "Iron should mine diamond");
    helper.assertTrue(!stack.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "Iron should not mine obsidian");
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    helper.setBlock(POS, Blocks.STONE);
    BlockPos pos = helper.absolutePos(POS);
    stack.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), pos, player);
    equal(helper, 1, ToolStack.from(player.getMainHandItem()).getDamage(), "Damage of the tool");
    equal(helper, 1, player.getMainHandItem().getDamageValue(), "Damage of the stack");
    helper.succeed();
  }

  @GameTest
  public void breakTool(GameTestHelper helper) {
    ItemStack stack = pickaxe(helper, MaterialIds.iron);
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    stack.hurtAndBreak(100000, player, EquipmentSlot.MAINHAND);
    helper.assertTrue(!player.getMainHandItem().isEmpty(), "Broken tools should stay in the inventory");
    helper.assertTrue(ToolStack.from(player.getMainHandItem()).isBroken(), "The tool should be broken");
    helper.assertTrue(!player.getMainHandItem().isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "Broken tools should not mine");
    helper.succeed();
  }

  @GameTest(maxTicks = 40)
  public void attackDamage(GameTestHelper helper) {
    ItemStack stack = pickaxe(helper, MaterialIds.iron);
    LivingEntity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, POS.above());
    double before = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
    zombie.setItemSlot(EquipmentSlot.MAINHAND, stack);
    helper.runAfterDelay(5, () -> {
      double after = zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
      helper.assertTrue(after > before, "Damage should be higher with the tool, was " + before + " and now " + after);
      helper.succeed();
    });
  }

  @GameTest
  public void addModifier(GameTestHelper helper) {
    ItemStack stack = pickaxe(helper, MaterialIds.iron);
    float speed = stack.getDestroySpeed(Blocks.STONE.defaultBlockState());
    TinkerStationBlockEntity station = helper.getBlockEntity(POS, TinkerStationBlockEntity.class);
    for (int i = 1; i < 4; i++) {
      station.setItem(i, ItemStack.EMPTY);
    }
    station.setItem(0, stack);
    station.setItem(1, new ItemStack(Items.REDSTONE, 45));
    ItemStack result = station.calcResult(null);
    helper.assertTrue(!result.isEmpty(), "Redstone should apply to a pickaxe, error " + station.getCurrentError());
    equal(helper, 1, ToolStack.from(result).getModifierLevel(ModifierIds.haste), "Haste");
    helper.assertTrue(result.getDestroySpeed(Blocks.STONE.defaultBlockState()) > speed, "Haste should make it faster");
    helper.succeed();
  }

  private static void material(GameTestHelper helper, ItemLike item, MaterialId material) {
    equal(helper, material.toString(), MaterialRecipeCache.getMaterial(new ItemStack(item)).getId().toString(), "Material of " + item);
  }

  @GameTest
  public void lookups(GameTestHelper helper) {
    material(helper, Items.COBBLESTONE, MaterialIds.rock);
    material(helper, Items.FLINT, MaterialIds.flint);
    material(helper, Items.BONE, MaterialIds.bone);
    equal(helper, TinkerFluids.moltenIron.get(), MeltingRecipeLookup.findFluid(Items.IRON_INGOT).result().get().getFluid(), "Melting iron");
    equal(helper, 90, MeltingRecipeLookup.findFluid(Items.IRON_INGOT).result().get().getAmount(), "Amount for an ingot");
    equal(helper, 2, MaterialCastingLookup.getItemCost((net.minecraft.world.item.Item)TinkerToolParts.pickHead.get()), "Cost of a pick head");
    helper.succeed();
  }

  @GameTest
  public void milkBucket(GameTestHelper helper) {
    IFluidHandler handler = new ItemStack(Items.MILK_BUCKET).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
    helper.assertTrue(handler != null, "Milk bucket should hold a fluid");
    equal(helper, TinkerFluids.milk.get(), handler.getFluidInTank(0).getFluid(), "Fluid in the bucket");
    helper.succeed();
  }

  @GameTest(maxTicks = 400)
  public void melter(GameTestHelper helper) {
    helper.setBlock(POS, TinkerSmeltery.searedHeater.get());
    helper.setBlock(POS.above(), TinkerSmeltery.searedMelter.get());
    IItemHandler fuel = helper.getBlockEntity(POS, BlockEntity.class).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElseThrow(() -> new IllegalStateException("Heater has no inventory"));
    helper.assertTrue(fuel.insertItem(0, new ItemStack(Items.COAL, 4), false).isEmpty(), "Heater should accept coal");
    BlockEntity melter = helper.getBlockEntity(POS.above(), BlockEntity.class);
    IItemHandler inputs = melter.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElseThrow(() -> new IllegalStateException("Melter has no inventory"));
    helper.assertTrue(inputs.insertItem(0, new ItemStack(Items.COPPER_INGOT), false).isEmpty(), "Melter should accept copper");
    helper.succeedWhen(() -> {
      IFluidHandler tank = melter.getCapability(ForgeCapabilities.FLUID_HANDLER, null).orElseThrow(() -> new IllegalStateException("Melter has no tank"));
      equal(helper, TinkerFluids.moltenCopper.get(), tank.getFluidInTank(0).getFluid(), "Fluid");
      equal(helper, 90, tank.getFluidInTank(0).getAmount(), "Amount");
    });
  }

  @GameTest(maxTicks = 400)
  public void casting(GameTestHelper helper) {
    helper.setBlock(POS, TinkerSmeltery.searedTable.get());
    CastingBlockEntity table = helper.getBlockEntity(POS, CastingBlockEntity.class);
    table.setItem(CastingBlockEntity.INPUT, new ItemStack(TinkerSmeltery.ingotCast.get()));
    IFluidHandler tank = table.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(() -> new IllegalStateException("Table has no tank"));
    equal(helper, 90, tank.fill(new FluidStack(TinkerFluids.moltenIron.get(), 1000), IFluidHandler.FluidAction.EXECUTE), "Filled");
    helper.succeedWhen(() -> equal(helper, Items.IRON_INGOT, table.getItem(CastingBlockEntity.OUTPUT).getItem(), "Output"));
  }

  @GameTest
  public void craftTable(GameTestHelper helper) {
    ItemStack stack = new ItemStack(TinkerTables.craftingStation.get());
    helper.assertTrue(!stack.isEmpty() && !stack.has(DataComponents.DAMAGE), "Crafting station item");
    helper.setBlock(POS, TinkerTables.tinkerStation.get());
    helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
    helper.assertItemEntityPresent(TinkerTables.tinkerStation.get().asItem(), POS, 2);
    helper.succeed();
  }

  @GameTest(maxTicks = 60)
  public void shieldBlocks(GameTestHelper helper) {
    ItemStack shield = new ItemStack(TinkerTools.travelersShield.get());
    ToolStack.ensureInitialized(shield);
    LivingEntity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, POS.above());
    LivingEntity front = helper.spawnWithNoFreeWill(EntityTypes.HUSK, POS.above().south(2));
    zombie.setYRot(0);
    zombie.setYHeadRot(0);
    zombie.setItemSlot(EquipmentSlot.OFFHAND, shield);
    helper.runAfterDelay(2, () -> zombie.startUsingItem(InteractionHand.OFF_HAND));
    helper.runAfterDelay(20, () -> {
      helper.assertTrue(zombie.isBlocking(), "Shield should be blocking, alive " + zombie.isAlive() + " ticks " + zombie.tickCount + " using " + zombie.isUsingItem() + " health " + zombie.getHealth() + " offhand " + zombie.getOffhandItem() + " effects " + zombie.getActiveEffects() + " fire " + zombie.getRemainingFireTicks() + " at " + helper.relativePos(zombie.blockPosition()) + " last hit " + zombie.getLastDamageSource());
      float health = zombie.getHealth();
      zombie.setYHeadRot(0);
      zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(front), 4);
      equal(helper, health, zombie.getHealth(), "Health after blocking");
      zombie.setYHeadRot(180);
      zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(front), 4);
      helper.assertTrue(zombie.getHealth() < health, "Shield should not block from behind");
      helper.succeed();
    });
  }

  @GameTest(maxTicks = 60)
  public void drops(GameTestHelper helper) {
    LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, POS.above());
    cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
    helper.runAfterDelay(5, () -> {
      helper.assertItemEntityPresent(Items.BEEF);
      helper.succeed();
    });
  }

  @GameTest
  public void breakSpeedEvent(GameTestHelper helper) {
    ItemStack stack = pickaxe(helper, MaterialIds.iron);
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    helper.setBlock(POS, Blocks.STONE);
    BlockPos pos = helper.absolutePos(POS);
    float progress = helper.getLevel().getBlockState(pos).getDestroyProgress(player, helper.getLevel(), pos);
    // the mock player is in the air, which divides the speed by 5
    float expected = stack.getDestroySpeed(Blocks.STONE.defaultBlockState()) / 5 / 1.5f / 30;
    helper.assertTrue(Math.abs(progress - expected) < 0.001f, "Progress was " + progress);
    helper.succeed();
  }

  /** Every recipe must survive being sent to the client */
  @GameTest
  public void recipesSyncToClient(GameTestHelper helper) {
    int count = 0;
    java.util.Map<String,String> errors = new java.util.TreeMap<>();
    for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
      net.minecraft.resources.Identifier serializer = net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer());
      if (!slimeknights.tconstruct.common.network.SyncRecipesPacket.shouldSync(holder)) {
        continue;
      }
      count++;
      try {
        net.minecraft.network.RegistryFriendlyByteBuf buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        net.minecraft.world.item.crafting.RecipeHolder.STREAM_CODEC.encode(buffer, holder);
        net.minecraft.world.item.crafting.RecipeHolder.STREAM_CODEC.decode(buffer);
        if (buffer.isReadable()) {
          errors.putIfAbsent(serializer.toString(), holder.id().identifier() + ": left " + buffer.readableBytes());
        }
      } catch (Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null) cause = cause.getCause();
        errors.putIfAbsent(serializer.toString(), holder.id().identifier() + ": " + cause);
      }
    }
    errors.forEach((key, value) -> System.out.println("SYNC " + key + " " + value));
    System.out.println("SYNC checked " + count);
    helper.assertTrue(errors.isEmpty(), "Recipes fail to sync: " + errors.keySet());
    helper.succeed();
  }

  /** Pours a tank in a basin using a faucet, which has no items in the recipe */
  @GameTest(maxTicks = 400)
  public void faucetFillsBasin(GameTestHelper helper) {
    BlockPos tank = POS.offset(0, 1, 1);
    BlockPos faucet = POS.above();
    helper.setBlock(POS, TinkerSmeltery.searedBasin.get());
    helper.setBlock(tank, TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK));
    helper.setBlock(faucet, TinkerSmeltery.searedFaucet.get().defaultBlockState().setValue(slimeknights.tconstruct.smeltery.block.FaucetBlock.FACING, Direction.NORTH));
    ((slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity)helper.getBlockEntity(tank, BlockEntity.class)).getTank().fill(new FluidStack(TinkerFluids.moltenIron.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
    ((slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity)helper.getBlockEntity(faucet, BlockEntity.class)).activate();
    helper.succeedWhen(() -> equal(helper, Items.IRON_BLOCK, helper.getBlockEntity(POS, CastingBlockEntity.class).getItem(1).getItem(), "Cast block"));
  }

  /** Clicks with a real player interaction, as the game does */
  private static void click(GameTestHelper helper, Player player, BlockPos pos, ItemStack held) {
    player.setItemInHand(InteractionHand.MAIN_HAND, held);
    helper.useBlock(pos, player);
  }

  /** Puts a cast by clicking the table, then takes it back, and opens a faucet with a click */
  @GameTest
  public void clickBlocks(GameTestHelper helper) {
    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
    helper.setBlock(POS, TinkerSmeltery.searedTable.get());
    click(helper, player, POS, new ItemStack(TinkerSmeltery.ingotCast.get()));
    CastingBlockEntity table = helper.getBlockEntity(POS, CastingBlockEntity.class);
    equal(helper, TinkerSmeltery.ingotCast.get().asItem(), table.getItem(0).getItem(), "Cast in the table");
    click(helper, player, POS, ItemStack.EMPTY);
    helper.assertTrue(table.getItem(0).isEmpty(), "Cast was not taken");
    // tank with a bucket
    BlockPos tank = POS.above(2);
    helper.setBlock(tank, TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK));
    click(helper, player, tank, new ItemStack(Items.LAVA_BUCKET));
    equal(helper, 1000, ((slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity)helper.getBlockEntity(tank, BlockEntity.class)).getTank().getFluidAmount(), "Lava in the tank");
    equal(helper, Items.BUCKET, player.getMainHandItem().getItem(), "Bucket left");
    helper.succeed();
  }

  /** Counts the blocks from the mod matching the name in the area */
  private static int count(ServerLevel level, BlockPos min, BlockPos max, String name) {
    int count = 0;
    for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
      Identifier id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
      if (id.getNamespace().equals("tconstruct") && id.getPath().contains(name)) {
        count++;
      }
    }
    return count;
  }

  /** Grows every slime tree, far above the other tests */
  @GameTest
  public void slimeTrees(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    BlockPos ground = helper.absolutePos(POS).above(100);
    for (String name : List.of("earth_slime_tree", "earth_slime_island_tree", "sky_slime_tree", "sky_slime_island_tree", "ender_slime_tree", "ender_slime_tree_tall", "blood_slime_fungus", "blood_slime_island_fungus", "ichor_slime_fungus")) {
      Feature tree = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValueOrThrow(ResourceKey.create(Registries.FEATURE, TConstruct.getResource(name)));
      BlockPos min = ground.offset(-9, -4, -9);
      BlockPos max = ground.offset(9, 34, 9);
      boolean placed = false;
      // some trees fail when the random roots do not fit
      for (int i = 0; i < 20 && !placed; i++) {
        BlockPos.betweenClosed(min, max).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
        BlockPos.betweenClosed(ground.offset(-9, 0, -9), ground.offset(9, 0, 9)).forEach(pos -> level.setBlock(pos, (name.contains("fungus") ? TinkerWorld.ichorSlimeGrass.get(FoliageType.BLOOD) : TinkerWorld.earthSlimeGrass.get(FoliageType.EARTH)).defaultBlockState(), 18));
        // the hat of the small fungi is random and may be almost empty, like the vanilla ones
        placed = tree.place(level, level.getChunkSource().getGenerator(), level.getRandom(), ground.above()) && count(level, ground.above(), max, "_leaves") >= 10;
      }
      helper.assertTrue(placed, name + " was not placed with leaves");
      helper.assertTrue(count(level, ground.above(), max, "_log") >= 2, name + " has no trunk");
      BlockPos.betweenClosed(min, max).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
    }
    helper.succeed();
  }

  /** Generates every island several times, all must have ground and some must have trees */
  @GameTest(maxTicks = 200)
  public void slimeIslands(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    ChunkGenerator generator = level.getChunkSource().getGenerator();
    RandomState random = level.getChunkSource().randomState();
    int x = helper.absolutePos(POS).getX() + 1000;
    for (String name : List.of("earth_slime_island", "sky_slime_island", "ocean_skyslime_island", "clay_island", "blood_island", "end_slime_island")) {
      Holder.Reference<Structure> structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, TConstruct.getResource(name)));
      int logs = 0;
      for (int i = 0; i < 6; i++) {
        x += 64;
        StructureStart start = structure.value().generate(structure, level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(), random.createClimateSampler(SamplerContext.EMPTY_UNCACHED), random,
          level.getStructureTemplateManager(), level.getSeed(), ChunkPos.containing(new BlockPos(x, 0, 0)), 0, level, biome -> true);
        helper.assertTrue(start.isValid(), name + " is not valid");
        BoundingBox box = start.getBoundingBox();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(chunk -> {
          level.getChunk(chunk.x(), chunk.z());
          start.placeInChunk(level, level.structureManager(), generator, level.getRandom(),
            new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY() + 1, chunk.getMaxBlockZ()), chunk);
        });
        BlockPos min = new BlockPos(box.minX(), box.minY(), box.minZ());
        BlockPos max = new BlockPos(box.maxX(), box.maxY() + 20, box.maxZ());
        if (name.equals("clay_island")) {
          for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (level.getBlockState(pos).is(BlockTags.LOGS)) logs++;
          }
        } else {
          helper.assertTrue(count(level, min, max, "slime_") > 50, name + " has no ground");
          logs += count(level, min, max, "_log");
        }
      }
      helper.assertTrue(logs > 0, name + " never has trees");
    }
    helper.succeed();
  }

  private static void hasFeature(GameTestHelper helper, ResourceKey<Biome> biome, ResourceKey<PlacedFeature> feature, boolean expected) {
    boolean found = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(biome).getGenerationSettings().features().stream()
      .anyMatch(list -> list.stream().anyMatch(holder -> holder.is(feature)));
    equal(helper, expected, found, feature.identifier() + " in " + biome.identifier());
  }

  /** Ores, geodes and slimes are added to the right biomes */
  @GameTest
  public void biomes(GameTestHelper helper) {
    hasFeature(helper, Biomes.NETHER_WASTES, TinkerWorld.placedSmallCobaltOre, true);
    hasFeature(helper, Biomes.BASALT_DELTAS, TinkerWorld.placedLargeCobaltOre, true);
    hasFeature(helper, Biomes.PLAINS, TinkerWorld.placedLargeCobaltOre, false);
    hasFeature(helper, Biomes.PLAINS, TinkerWorld.placedEarthGeode, true);
    hasFeature(helper, Biomes.PLAINS, TinkerWorld.placedSkyGeode, true);
    hasFeature(helper, Biomes.OCEAN, TinkerWorld.placedSkyGeode, false);
    hasFeature(helper, Biomes.NETHER_WASTES, TinkerWorld.placedIchorGeode, true);
    hasFeature(helper, Biomes.END_HIGHLANDS, TinkerWorld.placedEnderGeode, true);
    hasFeature(helper, Biomes.THE_END, TinkerWorld.placedEnderGeode, false);
    helper.assertTrue(helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(Biomes.PLAINS).getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, net.minecraft.world.level.biome.MobSpawnSettings.EMPTY).getMobsToSpawn(MobCategory.MONSTER).unwrap().stream()
      .anyMatch(entry -> entry.value().type() == TinkerWorld.skySlimeEntity.get()), "Sky slimes do not spawn in plains");
    helper.succeed();
  }
}
