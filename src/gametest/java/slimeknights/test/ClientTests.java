package slimeknights.test;

import slimeknights.tconstruct.library.tools.item.ranged.ModifiableBowItem;
import slimeknights.tconstruct.library.tools.capability.inventory.ToolInventoryCapability;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.util.OffhandCooldownTracker;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.MapItem;
import net.minecraft.client.AttackIndicatorStatus;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.tools.data.material.MaterialIds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.smeltery.block.entity.FaucetBlockEntity;
import slimeknights.tconstruct.tables.client.inventory.TinkerStationScreen;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity;
import slimeknights.tconstruct.world.TinkerHeadType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;
import slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ChannelBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.MelterBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.CraftingStationBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tools.TinkerTools;

import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.client.CameraType;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.modules.cosmetic.TrimModule;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import java.util.ArrayList;
import java.util.List;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.mantle.client.book.BookHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import slimeknights.mantle.client.screen.book.element.StructureElement;
import slimeknights.tconstruct.shared.item.TinkerBookItem;
import slimeknights.tconstruct.library.client.book.TinkerBook;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.client.book.data.content.ContentError;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.tconstruct.world.TinkerWorld;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.HolderSet;
import slimeknights.tconstruct.library.tools.leveling.ToolLeveling;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import com.mojang.datafixers.util.Pair;
import java.util.function.Predicate;
import java.util.function.Consumer;

/** Opens the real game and takes pictures of what the mod draws */
public class ClientTests implements FabricClientGameTest {
  /** Parts to run separated by commas, all of them if empty */
  private static final String ONLY = System.getenv().getOrDefault("TC_TESTS", "");

  static boolean shouldRun(String name) {
    return ONLY.isEmpty() || List.of(ONLY.split(",")).contains(name);
  }

  @Override
  public void runTest(ClientGameTestContext context) {
    EverythingTests.watchDeaths();
    // a tick per frame, and the game goes down to 10 frames when nobody touches it
    context.runOnClient(client -> {
      client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
      client.options.enableVsync().set(false);
      client.options.framerateLimit().set(240);
    });
    if (ONLY.equals("join")) {
      MultiplayerTests.join(context);
      return;
    }
    // opens a second game, so only when asked
    if (List.of(ONLY.split(",")).contains("server")) {
      MultiplayerTests.host(context);
      if (ONLY.equals("server")) {
        return;
      }
    }
    // to look at the other parts in another language
    String language = System.getenv().getOrDefault("TC_IDIOMA", "");
    if (!language.isEmpty()) {
      LanguageTests.select(context, language);
    }
    if (shouldRun("idiomas")) {
      LanguageTests.run(context);
    }
    if (shouldRun("comandos")) {
      CommandTests.run(context);
    }
    if (shouldRun("world")) {
      world(context);
    }
    // only useful with other mods, so only when asked
    if (List.of(ONLY.split(",")).contains("juntos")) {
      TogetherTests.run(context);
    }
    if (shouldRun("tanks")) {
      SurvivalTests.tanks(context);
      SurvivalTests.frames(context);
    }
    if (shouldRun("alloys")) {
      AlloyTests.run(context);
    }
    if (shouldRun("armar")) {
      BuildEverything.run(context);
    }
    if (shouldRun("enganches")) {
      HookTests.run(context);
    }
    if (shouldRun("agregados")) {
      AddedTests.run(context);
    }
    if (shouldRun("limites")) {
      LimitTests.run(context);
    }
    if (shouldRun("mundo")) {
      WorldEverything.run(context);
    }
    if (shouldRun("todo")) {
      EverythingTests.run(context);
    }
    if (shouldRun("survival")) {
      SurvivalTests.run(context);
    }
    if (ONLY.equals("world") || ONLY.equals("comandos") || ONLY.equals("idiomas") || ONLY.equals("survival") || ONLY.equals("tanks") || ONLY.equals("alloys") || ONLY.equals("todo") || ONLY.equals("limites") || ONLY.equals("enganches") || ONLY.equals("agregados") || ONLY.equals("mundo") || ONLY.equals("armar") || ONLY.equals("juntos")) {
      return;
    }
    try (TestSingleplayerContext game = context.worldBuilder().create()) {
      game.getServer().runCommand("gamemode creative @a");
      BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
      if (List.of(ONLY.split(",")).contains("jei")) {
        JeiTests.run(context, game);
      }
      if (shouldRun("creative")) {
        CreativeTests.run(context);
      }
      if (shouldRun("recetas")) {
        VariantTests.recipes(game);
      }
      if (shouldRun("variantes")) {
        VariantTests.run(context, game);
      }
      if (shouldRun("names")) {
        names(context);
      }
      if (shouldRun("items")) {
        items(context);
      }
      if (shouldRun("screens")) {
        screens(context, game, origin);
      }
      if (shouldRun("craft")) {
        craft(context, game, origin);
      }
      if (shouldRun("mouse")) {
        new MouseTests(context, game, origin).run();
      }
      if (shouldRun("mouse2")) {
        new MouseTests(context, game, origin).melter(origin.offset(0, 0, 2));
      }
      if (shouldRun("clicks")) {
        new ScreenTests(context, game, origin).run();
      }
      if (shouldRun("keys")) {
        new KeyTests(context, game, origin).run();
      }
      if (ONLY.contains("gallery")) {
        new GalleryTests(context, game, origin).run();
      }
      if (shouldRun("entities")) {
        entities(context, game, origin);
      }
      if (shouldRun("smeltery")) {
        smeltery(context, game, origin);
      }
      if (shouldRun("books")) {
        books(context, game, origin);
      }
      if (shouldRun("armor")) {
        armor(context, game, origin);
      }
      if (shouldRun("hud")) {
        hud(context, game, origin);
      }
      if (shouldRun("levels")) {
        levels(context, game, origin);
      }
      if (shouldRun("blocks")) {
        blocks(context, game, origin);
      }
    }
  }

  /** Takes big pictures without messages in the middle, for the page of the mod */
  private static final boolean PHOTOS = System.getenv("TC_PHOTOS") != null;

  static void shot(ClientGameTestContext context, String name) {
    if (!PHOTOS) {
      context.runOnClient(client -> client.gui.toastManager().clear());
      context.takeScreenshot(name);
      return;
    }
    boolean world = context.computeOnClient(client -> {
      client.gui.toastManager().clear();
      client.gui.hud.getChat().clearMessages(true);
      return client.gui.screen() == null;
    });
    // screens do not change with the size
    if (!world) {
      context.waitTicks(2);
      context.takeScreenshot(name);
      return;
    }
    boolean hide = !name.startsWith("hud") && !name.startsWith("levels");
    if (hide) {
      context.getInput().pressKey(InputConstants.KEY_F1);
      context.waitTicks(2);
    }
    context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1920, 1080));
    if (hide) {
      context.getInput().pressKey(InputConstants.KEY_F1);
      context.waitTicks(2);
    }
  }

  /** Counts a block in the loaded chunks around a position */
  private static int count(ServerLevel level, BlockPos center, int radius, Predicate<BlockState> filter) {
    int count = 0;
    for (int x = -radius; x <= radius; x++) {
      for (int z = -radius; z <= radius; z++) {
        for (LevelChunkSection section : level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z).getSections()) {
          if (section.maybeHas(filter)) {
            for (int i = 0; i < 4096; i++) {
              if (filter.test(section.getBlockState(i & 15, (i >> 4) & 15, i >> 8))) count++;
            }
          }
        }
      }
    }
    return count;
  }

  /** Generates a normal world and visits an island of each type where the game placed it */
  private static void world(ClientGameTestContext context) {
    try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
      game.getServer().runCommand("gamemode spectator @a");
      game.getServer().runCommand("time set 6000");
      for (String[] island : new String[][] {{"overworld", "earth_slime_island"}, {"overworld", "sky_slime_island"}, {"overworld", "ocean_skyslime_island"}, {"overworld", "clay_island"}, {"the_nether", "blood_island"}, {"the_end", "end_slime_island"}}) {
        String name = island[1];
        BoundingBox box = game.getServer().computeOnServer(server -> {
          ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace(island[0])));
          Holder<Structure> structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("tconstruct", name)));
          // the end only has islands away from the center
          BlockPos from = new BlockPos(island[0].equals("the_end") ? 2000 : 0, 64, 0);
          Pair<BlockPos,Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), from, 60, false);
          if (found == null) {
            throw new AssertionError("No " + name + " in the world");
          }
          StructureStart start = level.getChunk(found.getFirst()).getStartForStructure(structure.value());
          System.out.println("MUNDO " + name + " en " + found.getFirst() + " caja " + start.getBoundingBox());
          return start.getBoundingBox();
        });
        BlockPos center = new BlockPos((box.minX() + box.maxX()) / 2, (box.minY() + box.maxY()) / 2, (box.minZ() + box.maxZ()) / 2);
        int distance = Math.max(box.getXSpan(), box.getZSpan()) + 6;
        game.getServer().runCommand("execute in minecraft:%s run tp @a %d %d %d facing %d %d %d".formatted(island[0], center.getX() + distance, box.maxY() + 14, center.getZ() + distance / 2, center.getX(), box.maxY(), center.getZ()));
        context.waitTicks(60);
        game.getConnection().waitForChunksRender();
        context.waitTicks(40);
        shot(context, "island_" + name);
        if (PHOTOS) {
          int near = Math.max(box.getXSpan(), box.getZSpan()) * 3 / 4 + 2;
          context.runOnClient(client -> client.options.fov().set(55));
          game.getServer().runCommand("execute in minecraft:%s run tp @a %d %d %d facing %d %d %d".formatted(island[0], center.getX() + near, box.minY() + 14, center.getZ() + near, center.getX(), box.minY() + 6, center.getZ()));
          context.waitTicks(40);
          shot(context, "close_" + name);
          context.runOnClient(client -> client.options.fov().set(70));
        }
        game.getServer().runOnServer(server -> {
          ServerLevel level = server.getPlayerList().getPlayers().getFirst().level();
          System.out.println("MUNDO " + name + ": bloques de la isla " + count(level, center, 2, state -> BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("tconstruct"))
            + ", troncos " + count(level, center, 2, state -> state.is(BlockTags.LOGS)) + ", cobalto " + count(level, center, 5, state -> state.is(TinkerWorld.cobaltOre.get())));
        });
      }
    }
  }

  /** Everything needs a name that is in the language file */
  private static void names(ClientGameTestContext context) {
    List<String> missing = context.computeOnClient(client -> {
      List<String> list = new java.util.ArrayList<>();
      for (Item item : BuiltInRegistries.ITEM) {
        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("tconstruct")) continue;
        ItemStack stack = new ItemStack(item);
        String name = stack.getHoverName().getString();
        if (name.contains("tconstruct") || name.isBlank()) list.add("item " + name + " " + BuiltInRegistries.ITEM.getKey(item).getPath());
        for (Component line : stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, net.minecraft.world.item.TooltipFlag.NORMAL)) {
          if (line.getString().contains("tconstruct.") || line.getString().contains("mantle.")) list.add("tooltip " + line.getString());
        }
      }
      for (var block : BuiltInRegistries.BLOCK) if (block.getName().getString().contains("tconstruct")) list.add("block " + block.getName().getString());
      for (var type : BuiltInRegistries.ENTITY_TYPE) if (type.getDescription().getString().contains("tconstruct")) list.add("entity " + type.getDescription().getString());
      for (var effect : BuiltInRegistries.MOB_EFFECT) if (effect.getDisplayName().getString().contains("tconstruct")) list.add("effect " + effect.getDisplayName().getString());
      for (var modifier : slimeknights.tconstruct.library.modifiers.ModifierManager.INSTANCE.getAllValues().toList()) {
        String text = modifier.getDisplayName().getString() + modifier.getDescription().getString();
        if (text.contains("tconstruct")) list.add("modifier " + text);
        for (Item item : List.of((Item)TinkerTools.pickaxe.get(), TinkerTools.longbow.get(), TinkerTools.plateArmor.get(ArmorType.CHESTPLATE), TinkerTools.travelersGear.get(ArmorType.BOOTS))) {
          for (var key : new int[] {0, 1}) {
            ToolStack tool = ToolStack.from(ToolBuildHandler.buildItemRandomMaterials((IModifiable)item, net.minecraft.util.RandomSource.create(1)));
            tool.addModifier(modifier.getId(), 2);
            ItemStack stack = tool.createStack();
            for (var tooltipKey : slimeknights.mantle.client.TooltipKey.values()) {
              List<Component> lines = new java.util.ArrayList<>();
              slimeknights.tconstruct.library.tools.helper.TooltipUtil.addInformation((slimeknights.tconstruct.library.tools.item.IModifiableDisplay)item, stack, client.player, lines, tooltipKey, key == 0 ? net.minecraft.world.item.TooltipFlag.NORMAL : net.minecraft.world.item.TooltipFlag.ADVANCED);
              for (Component line : lines) if (line.getString().contains("tconstruct.")) list.add("tool " + line.getString());
            }
          }
        }
      }
      return list.stream().distinct().toList();
    });
    missing.stream().limit(60).forEach(name -> System.out.println("[mouse] unnamed " + name));
    System.out.println("[mouse] unnamed total " + missing.size());
    check(missing.isEmpty(), "Without a name: " + missing.size());
  }

  private static void items(ClientGameTestContext context) {
    context.setScreen(() -> new ItemScreen(false));
    context.waitTicks(10);
    shot(context, "items");
    context.setScreen(() -> new ItemScreen(true));
    context.waitTicks(10);
    shot(context, "tools");
    context.setScreen(() -> null);
  }

  /** Right clicks a block */
  static void use(TestSingleplayerContext game, BlockPos pos) {
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
      player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
    });
  }

  static void set(TestSingleplayerContext game, BlockPos pos, String block) {
    game.getServer().runCommand("setblock %d %d %d %s".formatted(pos.getX(), pos.getY(), pos.getZ(), block));
  }

  /** Does something with a block entity in the server */
  @SuppressWarnings("unchecked")
  static <T> void with(TestSingleplayerContext game, BlockPos pos, Consumer<T> action) {
    game.getServer().runOnServer(server -> action.accept((T)server.overworld().getBlockEntity(pos)));
  }

  /** Builds a smeltery and fills all kinds of tanks */
  static void smeltery(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    game.getServer().runCommand("time set 6000");
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(o.getX() - 8, o.getY(), o.getZ() + 1, o.getX() + 14, o.getY() + 5, o.getZ() + 14));
    set(game, o.offset(-6, 0, 5), "tconstruct:seared_fuel_tank");
    set(game, o.offset(-6, 1, 5), "tconstruct:seared_melter[facing=north]");
    set(game, o.offset(-2, 0, 5), "tconstruct:seared_table[facing=north]");
    set(game, o.offset(0, 0, 5), "tconstruct:seared_basin");
    set(game, o.offset(2, 0, 5), "tconstruct:seared_basin");
    set(game, o.offset(2, 1, 6), "tconstruct:seared_ingot_tank");
    set(game, o.offset(2, 1, 5), "tconstruct:seared_faucet[facing=north]");
    set(game, o.offset(4, 0, 5), "tconstruct:seared_channel[north=out,south=in]");
    set(game, o.offset(-5, 0, 3), "tconstruct:crafting_station");
    set(game, o.offset(-3, 0, 3), "tconstruct:tinker_station");
    // smeltery: 3x3 inside, 2 tall
    BlockPos min = o.offset(6, 0, 6);
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:seared_glass".formatted(min.getX(), min.getY(), min.getZ(), min.getX() + 4, min.getY() + 2, min.getZ() + 4));
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:seared_bricks".formatted(min.getX(), min.getY(), min.getZ(), min.getX() + 4, min.getY(), min.getZ() + 4));
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(min.getX() + 1, min.getY() + 1, min.getZ() + 1, min.getX() + 3, min.getY() + 2, min.getZ() + 3));
    BlockPos tank = min.offset(1, 1, 0);
    BlockPos controller = min.offset(2, 1, 0);
    set(game, tank, "tconstruct:seared_fuel_tank");
    set(game, min.offset(3, 1, 0), "tconstruct:seared_drain[facing=north]");
    set(game, controller, "tconstruct:smeltery_controller[facing=north]");
    context.waitTicks(30);

    FluidStack iron = new FluidStack(TinkerFluids.moltenIron.get(), 90);
    FluidStack gold = new FluidStack(TinkerFluids.moltenGold.get(), 1500);
    FluidStack lava = new FluidStack(Fluids.LAVA, 2000);
    with(game, tank, (ITankBlockEntity be) -> be.getTank().fill(lava.copy(), FluidAction.EXECUTE));
    with(game, o.offset(-6, 0, 5), (ITankBlockEntity be) -> be.getTank().fill(lava.copy(), FluidAction.EXECUTE));
    with(game, o.offset(2, 1, 6), (ITankBlockEntity be) -> be.getTank().fill(gold.copyWithAmount(4000), FluidAction.EXECUTE));
    with(game, o.offset(-6, 1, 5), (MelterBlockEntity be) -> {
      be.getTank().fill(gold.copyWithAmount(500), FluidAction.EXECUTE);
      be.getItemHandler().setStackInSlot(0, new ItemStack(Items.RAW_IRON));
    });
    with(game, o.offset(-2, 0, 5), (CastingBlockEntity be) -> {
      be.setItem(0, new ItemStack(TinkerSmeltery.ingotCast.get()));
      be.getTank().fill(iron.copy(), FluidAction.EXECUTE);
    });
    with(game, o.offset(0, 0, 5), (CastingBlockEntity be) -> be.getTank().fill(iron.copyWithAmount(810), FluidAction.EXECUTE));
    with(game, o.offset(4, 0, 5), (ChannelBlockEntity be) -> be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).ifPresent(tank2 -> tank2.fill(iron.copy(), FluidAction.EXECUTE)));
    with(game, o.offset(-5, 0, 3), (CraftingStationBlockEntity be) -> {
      be.setItem(0, new ItemStack(Items.DIAMOND));
      be.setItem(4, new ItemStack(Items.STICK));
      be.setItem(8, new ItemStack(Items.OAK_PLANKS));
    });
    with(game, o.offset(-3, 0, 3), (TinkerStationBlockEntity be) -> be.setItem(0, ToolBuildHandler.createSingleMaterial(TinkerTools.pickaxe.get(), MaterialVariant.of((MaterialVariantId)MaterialIds.iron))));
    with(game, controller, (HeatingStructureBlockEntity be) -> {
      System.out.println("SMELTERY valid=" + (be.getStructure() != null) + " " + be.getStructureResult());
      be.getTank().fill(gold.copy(), FluidAction.EXECUTE);
      be.getTank().fill(iron.copyWithAmount(3000), FluidAction.EXECUTE);
      for (int i = 0; i < Math.min(4, be.getMeltingInventory().getSlots()); i++) {
        be.getMeltingInventory().setStackInSlot(i * 2, new ItemStack(i % 2 == 0 ? Items.IRON_BLOCK : Items.RAW_GOLD));
      }
    });
    with(game, o.offset(2, 1, 5), (FaucetBlockEntity be) -> System.out.println("FAUCET " + be.getBlockState() + " input " + ((ITankBlockEntity)be.getLevel().getBlockEntity(o.offset(2, 1, 6))).getTank().getFluid() + " pouring " + be.isPouring()));
    use(game, o.offset(2, 1, 5));
    with(game, o.offset(2, 0, 5), (CastingBlockEntity be) -> {
      var handler = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElse(null);
      System.out.println("FAUCET basin " + handler + " accepts " + (handler == null ? -1 : handler.fill(gold.copyWithAmount(90), FluidAction.SIMULATE)));
      var tankHandler = be.getLevel().getBlockEntity(o.offset(2, 1, 6)).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElse(null);
      System.out.println("FAUCET tank " + tankHandler + " gives " + (tankHandler == null ? -1 : tankHandler.drain(90, FluidAction.SIMULATE).getAmount()));
    });
    with(game, o.offset(2, 1, 5), (FaucetBlockEntity be) -> System.out.println("FAUCET after use, pouring " + be.isPouring()));
    context.waitTicks(5);
    for (int x : new int[] {0, 2}) {
      with(game, o.offset(x, 0, 5), (CastingBlockEntity be) -> System.out.println("BASIN " + be.getTank().getFluid() + " of " + be.getTank().getCapacity() + " out " + be.getItem(1)));
      BlockPos basin = o.offset(x, 0, 5);
      context.runOnClient(client -> System.out.println("BASIN client " + ((CastingBlockEntity)client.level.getBlockEntity(basin)).getTank().getFluid()));
    }
    game.getServer().runCommand("tp @a %d %d %d 0 25".formatted(o.getX() - 1, o.getY() + 1, o.getZ()));
    context.waitTicks(25);
    shot(context, "smeltery_tanks");
    game.getServer().runCommand("gamemode spectator @a");
    game.getServer().runCommand("tp @a %d %d %d 0 45".formatted(o.getX() + 1, o.getY() + 1, o.getZ() + 3));
    context.waitTicks(10);
    shot(context, "smeltery_basins");
    game.getServer().runCommand("gamemode creative @a");
    game.getServer().runCommand("tp @a %d %d %d 0 35".formatted(o.getX() + 8, o.getY() + 3, o.getZ() + 1));
    context.waitTicks(10);
    shot(context, "smeltery_structure");
    use(game, controller);
    context.waitTicks(10);
    shot(context, "smeltery_screen");
    context.setScreen(() -> null);
    use(game, o.offset(-6, 1, 5));
    context.waitTicks(10);
    shot(context, "melter_screen");
    context.setScreen(() -> null);
  }

  /** Uses the tables with items, which needs the recipes in the client */
  private static void craft(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    BlockPos pos = origin.offset(0, 0, 2);
    set(game, pos, "tconstruct:part_builder");
    context.waitTicks(3);
    with(game, pos, (PartBuilderBlockEntity be) -> {
      be.setItem(PartBuilderBlockEntity.PATTERN_SLOT, new ItemStack(TinkerTables.pattern.get(), 4));
      be.setItem(PartBuilderBlockEntity.MATERIAL_SLOT, new ItemStack(Items.OAK_PLANKS, 16));
    });
    use(game, pos);
    context.waitTicks(10);
    shot(context, "craft_part_builder");
    // press a recipe
    context.runOnClient(client -> client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, 2));
    context.waitTicks(10);
    shot(context, "craft_part_builder_selected");
    context.setScreen(() -> null);
    set(game, pos, "air");
    set(game, pos, "tconstruct:tinkers_anvil");
    context.waitTicks(3);
    with(game, pos, (TinkerStationBlockEntity be) -> {
      be.setItem(0, ToolBuildHandler.createSingleMaterial(TinkerTools.pickaxe.get(), MaterialVariant.of((MaterialVariantId)MaterialIds.iron)));
      be.setItem(1, new ItemStack(Items.DIAMOND));
    });
    context.waitTicks(5);
    context.runOnClient(client -> System.out.println("ANVIL before " + ((TinkerStationBlockEntity)client.level.getBlockEntity(pos)).getItem(0)));
    use(game, pos);
    context.waitTicks(10);
    shot(context, "craft_anvil");
    context.runOnClient(client -> {
      TinkerStationBlockEntity be = (TinkerStationBlockEntity)client.level.getBlockEntity(pos);
      System.out.println("ANVIL client tool " + be.getItem(0) + " result " + be.getResult() + " error " + be.getCurrentError() + " same " + (((TinkerStationScreen)client.gui.screen()).getTileEntity() == be) + " modifiable " + be.getTool().hasTag(TinkerTags.Items.MODIFIABLE));
    });
    context.setScreen(() -> null);
    set(game, pos, "tconstruct:modifier_worktable");
    context.waitTicks(3);
    use(game, pos);
    context.waitTicks(10);
    shot(context, "craft_worktable");
    context.setScreen(() -> null);
    set(game, pos, "air");
  }

  /** Shows each entity of the mod, plus signs and heads */
  private static void entities(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    game.getServer().runCommand("time set 6000");
    game.getServer().runCommand("clear @a");
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(o.getX() - 12, o.getY(), o.getZ() + 1, o.getX() + 12, o.getY() + 6, o.getZ() + 12));
    game.getServer().runCommand("fill %d %d %d %d %d %d stone".formatted(o.getX() - 9, o.getY(), o.getZ() + 9, o.getX() + 9, o.getY() + 5, o.getZ() + 9));
    List<String> names = BuiltInRegistries.ENTITY_TYPE.keySet().stream().filter(id -> id.getNamespace().equals("tconstruct")).map(Identifier::toString).sorted().toList();
    System.out.println("ENTITIES " + names);
    int i = 0;
    for (String name : names) {
      BlockPos pos = o.offset(8 - i % 9 * 2, 1 + i / 9 * 2, 7);
      if (name.endsWith("item_frame")) {
        for (int frame = 0; frame < 7; frame++) {
          game.getServer().runCommand("summon %s %d %d %d {Facing:2b,Variant:%d,Item:{id:\"%s\",count:1}}".formatted(name, o.getX() + 6 - frame * 2, o.getY() + 4, o.getZ() + 8, frame, frame == 2 ? "minecraft:filled_map" : "minecraft:diamond"));
        }
      } else {
        game.getServer().runCommand("summon %s %d %d %d {NoGravity:1b,NoAI:1b,Size:1,Rotation:[180f,0f]}".formatted(name, pos.getX(), pos.getY(), pos.getZ()));
        i++;
      }
    }
    int x = 0;
    for (String wood : List.of("greenheart", "skyroot", "bloodshroom", "enderbark")) {
      set(game, o.offset(7 - x, 0, 4), "tconstruct:" + wood + "_sign[rotation=8]");
      set(game, o.offset(-1 - x, 0, 4), "tconstruct:" + wood + "_hanging_sign[rotation=8]");
      set(game, o.offset(7 - x * 2, 3, 8), "tconstruct:" + wood + "_wall_sign[facing=north]");
      x++;
    }
    x = 0;
    for (TinkerHeadType head : TinkerHeadType.values()) {
      set(game, o.offset(5 - x++, 0, 3), "tconstruct:" + head.getSerializedName() + "_head[rotation=8]");
    }
    game.getServer().runCommand("tp @a %d %d %d 0 15".formatted(o.getX(), o.getY() + 2, o.getZ() - 1));
    context.waitTicks(4);
    shot(context, "entities");
    context.waitTicks(20);
    shot(context, "entities_later");
    game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(o.getX() + 1, o.getY() + 1, o.getZ() + 1));
    context.waitTicks(10);
    shot(context, "entities_heads");
    for (String particle : List.of("sky_slime", "ender_slime", "terracube", "hammer_attack", "axe_attack", "bonk")) {
      game.getServer().runCommand("particle tconstruct:%s %d %d %d 1 0.5 0 0 20".formatted(particle, o.getX() + 1, o.getY() + 2, o.getZ() + 4));
    }
    context.waitTicks(2);
    shot(context, "entities_particles");
    game.getServer().runCommand("kill @e[type=!player]");
  }

  /** Builds a tool with the given materials, and optionally dyes and trims it */
  static ItemStack tool(Item item, int dye, String trim, String... materials) {
    MaterialNBT.Builder builder = MaterialNBT.builder();
    for (String material : materials) {
      builder.add(MaterialVariant.of(MaterialVariantId.parse("tconstruct:" + material)));
    }
    ToolStack tool = ToolStack.createTool(item, ((IModifiable)item).getToolDefinition(), builder.build());
    if (dye != -1) {
      tool.getPersistentData().putInt(TinkerModifiers.dyed.getId(), dye);
      tool.addModifier(TinkerModifiers.dyed.getId(), 1);
    }
    if (trim != null) {
      tool.getPersistentData().putString(TrimModule.patternKey(TinkerModifiers.trim.getId()), "minecraft:sentry");
      tool.getPersistentData().putString(TrimModule.materialKey(TinkerModifiers.trim.getId()), trim);
      tool.addModifier(TinkerModifiers.trim.getId(), 1);
    }
    return tool.createStack();
  }

  /** Adds a modifier to a tool, with items inside */
  static ItemStack with(ItemStack stack, String modifier, ItemStack... inside) {
    ToolStack tool = ToolStack.copyFrom(stack);
    ModifierId id = new ModifierId("tconstruct", modifier);
    tool.addModifier(id, Math.max(1, inside.length));
    ModifierEntry entry = tool.getModifiers().getEntry(id);
    for (int i = 0; i < inside.length; i++) {
      entry.getHook(ToolInventoryCapability.HOOK).setStack(tool, entry, i, inside[i]);
    }
    return tool.createStack();
  }

  /** Prints the level of the tools the player has, and returns their experience added */
  private static long experience(TestSingleplayerContext game, String name, EquipmentSlot slot) {
    return game.getServer().computeOnServer(server -> {
      ItemStack stack = server.getPlayerList().getPlayers().getFirst().getItemBySlot(slot);
      ToolStack tool = ToolStack.from(stack);
      System.out.println("LEVEL " + name + " " + ToolLeveling.getTooltip(tool).getString() + " damage " + stack.getDamageValue());
      return ToolLeveling.getExperience(tool.getPersistentData());
    });
  }

  /** Uses tools as a player would, checking they gain experience */
  private static void levels(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    int x = o.getX(), y = o.getY(), z = o.getZ();
    game.getServer().runCommand("time set 6000");
    game.getServer().runCommand("kill @e[type=!player]");
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(x - 10, y, z - 2, x + 10, y + 8, z + 12));
    game.getServer().runCommand("fill %d %d %d %d %d %d stone".formatted(x - 2, y, z + 2, x + 2, y + 3, z + 2));
    game.getServer().runCommand("gamemode survival @a");
    game.getServer().runCommand("clear @a");
    game.getServer().runCommand("effect give @a tconstruct:experienced 600");
    game.getServer().runCommand("effect give @a minecraft:resistance infinite 2 true");
    game.getServer().runCommand("effect give @a minecraft:regeneration infinite 4 true");
    game.getServer().runCommand("tp @a %d %d %d 0 0".formatted(x, y, z));
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      ToolStack hammer = ToolStack.from(tool(TinkerTools.sledgeHammer.get(), -1, null, "cobalt", "wood", "iron", "iron"));
      hammer.getPersistentData().putInt(ToolLeveling.LEVEL, 4);
      hammer.getPersistentData().put(ToolLeveling.EXPERIENCE, net.minecraft.nbt.LongTag.valueOf(ToolLeveling.getNeeded(4) - 1));
      hammer.rebuildStats();
      player.setItemSlot(EquipmentSlot.MAINHAND, hammer.createStack());
      player.setItemSlot(EquipmentSlot.CHEST, tool(TinkerTools.plateArmor.get(ArmorType.CHESTPLATE), -1, null, "cobalt", "iron"));
      player.getInventory().setItem(1, tool(TinkerTools.sword.get(), -1, null, "iron", "wood", "wood"));
      player.getInventory().setItem(2, tool(TinkerTools.longbow.get(), -1, null, "wood", "wood", "string"));
      player.getInventory().setItem(9, new ItemStack(Items.ARROW, 16));
    });
    context.waitTicks(20);
    // a hammer breaks 9 blocks, but only one counts
    context.getInput().lookAt(new BlockPos(x, y + 1, z + 2));
    context.getInput().holdKeyFor(options -> options.keyAttack, 60);
    context.waitTicks(5);
    shot(context, "levels_up");
    int broken = game.getServer().computeOnServer(server -> {
      int count = 0;
      for (BlockPos pos : BlockPos.betweenClosed(x - 2, y, z + 2, x + 2, y + 3, z + 2)) {
        if (server.overworld().getBlockState(pos).isAir()) count++;
      }
      return count;
    });
    int level = game.getServer().computeOnServer(server -> ToolLeveling.getLevel(ToolStack.from(server.getPlayerList().getPlayers().getFirst().getMainHandItem()).getPersistentData()));
    long after = experience(game, "hammer", EquipmentSlot.MAINHAND);
    System.out.println("LEVEL broken " + broken);
    check(level == 5 && after < broken, "hammer level " + level + " with " + after + " after breaking " + broken);
    context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
    context.waitTicks(5);
    int[] cursor = context.computeOnClient(client -> {
      int scale = client.getWindow().getGuiScale();
      return new int[] {((client.getWindow().getGuiScaledWidth() - 176) / 2 + 16) * scale, ((client.getWindow().getGuiScaledHeight() - 166) / 2 + 150) * scale};
    });
    context.getInput().setCursorPos(cursor[0], cursor[1]);
    context.waitTicks(3);
    shot(context, "levels_tooltip");
    context.getInput().holdKey(InputConstants.KEY_LSHIFT);
    context.waitTicks(3);
    shot(context, "levels_tooltip_stats");
    context.getInput().releaseKey(InputConstants.KEY_LSHIFT);
    context.setScreen(() -> null);

    // hit something with the sword
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(x - 10, y, z - 2, x + 10, y + 8, z + 12));
    game.getServer().runCommand("summon minecraft:iron_golem %d %d %d {NoAI:1b}".formatted(x, y, z + 2));
    context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
    context.waitTicks(30);
    context.getInput().lookAt(new BlockPos(x, y + 1, z + 2));
    context.getInput().pressKey(options -> options.keyAttack);
    context.waitTicks(10);
    check(experience(game, "sword", EquipmentSlot.MAINHAND) > 0, "the sword did not gain experience");
    // and shoot it
    game.getServer().runCommand("tp @a %d %d %d 0 0".formatted(x, y, z - 1));
    context.runOnClient(client -> client.player.getInventory().setSelectedSlot(2));
    context.waitTicks(10);
    context.getInput().lookAt(new BlockPos(x, y + 1, z + 2));
    context.getInput().holdKeyFor(options -> options.keyUse, 40);
    context.waitTicks(20);
    check(experience(game, "bow", EquipmentSlot.MAINHAND) > 0, "the bow did not gain experience");
    // the armor learns from attacks, but not from drowning
    long chest = experience(game, "armor", EquipmentSlot.CHEST);
    game.getServer().runCommand("damage @p 6 minecraft:drown");
    context.waitTicks(25);
    check(experience(game, "armor after drowning", EquipmentSlot.CHEST) == chest, "the armor learned from drowning");
    game.getServer().runCommand("damage @p 10 minecraft:mob_attack by @e[type=minecraft:iron_golem,limit=1]");
    context.waitTicks(5);
    check(experience(game, "armor after attack", EquipmentSlot.CHEST) > chest, "the armor did not gain experience");
    shot(context, "levels_end");
    game.getServer().runCommand("kill @e[type=!player]");
    game.getServer().runCommand("effect clear @a");
    game.getServer().runCommand("gamemode creative @a");
  }

  /** Shows what we draw over the world, and the glass that connects */
  private static void hud(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    int x = o.getX(), y = o.getY(), z = o.getZ();
    game.getServer().runCommand("time set 6000");
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(x - 10, y, z - 2, x + 10, y + 8, z + 12));
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:clear_glass".formatted(x - 6, y, z + 6, x - 3, y + 2, z + 7));
    game.getServer().runCommand("setblock %d %d %d air".formatted(x - 4, y + 1, z + 6));
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:red_clear_stained_glass".formatted(x - 1, y, z + 6, x + 1, y + 2, z + 6));
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:clear_glass_pane[east=true,west=true]".formatted(x + 3, y, z + 6, x + 6, y + 2, z + 6));
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:seared_glass_pane[north=true,south=true]".formatted(x + 8, y, z + 3, x + 8, y + 2, z + 6));
    game.getServer().runCommand("fill %d %d %d %d %d %d tconstruct:soul_glass_pane".formatted(x - 8, y, z + 5, x - 8, y + 2, z + 5));
    game.getServer().runCommand("gamemode spectator @a");
    game.getServer().runCommand("tp @a %d %d %d 0 15".formatted(x, y + 2, z));
    context.waitTicks(40);
    shot(context, "hud_glass");
    game.getServer().runCommand("tp @a %d %d %d 0 55".formatted(x - 4, y + 5, z + 3));
    context.waitTicks(20);
    shot(context, "hud_glass_top");

    // items in the armor, with the offhand being used by the chestplate
    game.getServer().runCommand("gamemode survival @a");
    game.getServer().runCommand("clear @a");
    game.getServer().runCommand("tp @a %d %d %d 0 0".formatted(x, y, z));
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      ItemStack map = MapItem.create(player.level(), x, z, (byte)0, true, false);
      ItemStack helmet = with(tool(TinkerTools.travelersGear.get(ArmorType.HELMET), -1, null, "iron", "leather"), "item_frame", new ItemStack(Items.CLOCK), new ItemStack(Items.COMPASS));
      player.setItemSlot(EquipmentSlot.HEAD, with(helmet, "minimap", map));
      player.setItemSlot(EquipmentSlot.CHEST, with(with(tool(TinkerTools.travelersGear.get(ArmorType.CHESTPLATE), -1, null, "iron", "leather"), "sleeves", new ItemStack(Items.TORCH, 7)), "firestarter"));
      player.setItemSlot(EquipmentSlot.LEGS, with(tool(TinkerTools.travelersGear.get(ArmorType.LEGGINGS), -1, null, "iron", "leather"), "shield_strap", new ItemStack(Items.SHIELD)));
      player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(46);
      player.setHealth(43);
      player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, 1));
    });
    context.waitTicks(60);
    shot(context, "hud_items");
    // offhand cooldown in both places
    for (AttackIndicatorStatus status : List.of(AttackIndicatorStatus.CROSSHAIR, AttackIndicatorStatus.HOTBAR)) {
      context.runOnClient(client -> {
        client.options.attackIndicator().set(status);
        OffhandCooldownTracker.applyCooldown(client.player, 40);
      });
      context.waitTicks(20);
      shot(context, "hud_offhand_" + status.name().toLowerCase(java.util.Locale.ROOT));
    }
    context.runOnClient(client -> client.options.attackIndicator().set(AttackIndicatorStatus.CROSSHAIR));

    // the ballista fires what is in the other hand, so just the bow should be visible
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
      player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.DIAMOND_SWORD));
      player.setItemSlot(EquipmentSlot.MAINHAND, tool(TinkerTools.longbow.get(), -1, null, "wood", "wood", "iron", "string"));
    });
    context.waitTicks(30);
    shot(context, "hud_ballista_no");
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      ToolStack bow = ToolStack.copyFrom(player.getMainHandItem());
      bow.getPersistentData().putInt(ModifiableBowItem.KEY_BALLISTA, ModifiableBowItem.FLAG_BALLISTA_HELD);
      player.setItemSlot(EquipmentSlot.MAINHAND, bow.createStack());
    });
    context.waitTicks(30);
    shot(context, "hud_ballista");

    // gauge on a tank
    game.getServer().runCommand("clear @a");
    BlockPos tank = o.offset(0, 1, 3);
    set(game, tank, "tconstruct:seared_fuel_tank");
    set(game, tank.north(), "tconstruct:copper_gauge[facing=north]");
    context.waitTicks(10);
    shot(context, "hud_gauge_empty");
    game.getServer().runOnServer(server -> {
      BlockEntity entity = server.overworld().getBlockEntity(tank);
      entity.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new).fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 2345), IFluidHandler.FluidAction.EXECUTE);
    });
    context.waitTicks(10);
    shot(context, "hud_gauge");
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
      player.removeAllEffects();
    });
    game.getServer().runCommand("gamemode creative @a");
  }

  /** Opens every page of the books, looking for those which failed to load */
  private static void books(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    // the server may still be closing the table from the previous part, which would close the book
    context.waitTicks(20);
    List<String> errors = new ArrayList<>();
    for (TinkerBookItem.BookType type : TinkerBookItem.BookType.values()) {
      String name = type.name().toLowerCase(java.util.Locale.ROOT);
      BookData book = TinkerBook.getBook(type);
      context.runOnClient(client -> book.openGui(Component.literal(name), "", null));
      context.waitTicks(3);
      shot(context, "book_" + name + "_cover");
      int pages = context.computeOnClient(client -> {
        BookScreen screen = (BookScreen)client.gui.screen();
        for (var section : book.getVisibleSections(screen.advancementCache)) {
          for (var page : section.pages) {
            if (page.content instanceof ContentError) {
              errors.add(name + " " + section.name + "." + page.name);
            }
          }
        }
        return book.getFullPageCount(screen.advancementCache);
      });
      System.out.println("BOOK " + name + " spreads=" + pages);
      for (int i = 0; i < pages; i++) {
        int page = i;
        context.runOnClient(client -> ((BookScreen)client.gui.screen())._setPage(page));
        context.waitTick();
        boolean structure = context.computeOnClient(client -> {
          BookScreen screen = (BookScreen)client.gui.screen();
          return java.util.stream.Stream.of(0, 1).flatMap(side -> screen.getElements(side).stream()).anyMatch(element -> element instanceof StructureElement);
        });
        if (i < 3 || i % 6 == 0 || structure) {
          context.waitTick();
          shot(context, "book_" + name + "_" + i);
        }
      }
      context.setScreen(() -> null);
    }
    // open from the hand, turn pages and check it is remembered
    game.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TinkerCommons.encyclopedia.get())));
    context.getInput().lookAt(0, -60);
    context.waitTicks(5);
    context.runOnClient(client -> TinkerBook.ENCYCLOPEDIA.openGui(Component.literal("click"), "", null));
    context.runOnClient(client -> ((BookScreen)client.gui.screen())._setPage(0));
    context.waitTicks(3);
    // the icon of the first section in the last row of the index, as seen in the screenshots (854x480)
    int[] window = context.computeOnClient(client -> new int[] {client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()});
    context.getInput().setCursorPos(window[0] * 482 / 854.0, window[1] * 330 / 480.0);
    context.waitTick();
    shot(context, "book_click_index");
    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    context.waitTicks(3);
    check(context.computeOnClient(client -> ((BookScreen)client.gui.screen()).getPage_() > 1), "click in the index did not change the page");
    context.setScreen(() -> null);
    context.waitTicks(3);
    int saved = readBook(context, "hand", true);
    String handPage = game.getServer().computeOnServer(server -> BookHelper.getCurrentSavedPage(server.getPlayerList().getPlayers().getFirst().getMainHandItem()));
    check(!handPage.isEmpty(), "page was not saved in the held book");
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(3);
    check(context.computeOnClient(client -> client.gui.screen() instanceof BookScreen screen && screen.getPage_() == saved), "book did not open in the saved page");
    context.setScreen(() -> null);
    // place in a lectern and open it there
    BlockPos lectern = o.offset(0, 0, 2);
    game.getServer().runCommand("setblock %d %d %d lectern".formatted(lectern.getX(), lectern.getY(), lectern.getZ()));
    game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(o.getX(), o.getY(), o.getZ()));
    context.waitTicks(10);
    context.getInput().lookAt(lectern);
    context.waitTicks(3);
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(10);
    check(game.getServer().computeOnServer(server -> server.overworld().getBlockEntity(lectern) instanceof LecternBlockEntity block && block.getBook().is(TinkerCommons.encyclopedia.get())), "book was not placed in the lectern");
    shot(context, "book_lectern");
    game.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
    context.waitTicks(5);
    readBook(context, "lectern", false);
    String lecternPage = game.getServer().computeOnServer(server -> BookHelper.getCurrentSavedPage(((LecternBlockEntity)server.overworld().getBlockEntity(lectern)).getBook()));
    check(!lecternPage.isEmpty() && !lecternPage.equals(handPage), "page was not saved in the lectern: " + lecternPage);
    System.out.println("BOOK saved pages " + handPage + " " + lecternPage);
    System.out.println("BOOK errors " + errors);
    if (!errors.isEmpty()) {
      throw new AssertionError("Pages with errors: " + errors);
    }
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  /** Opens the book with the use key, turns some pages and closes it. Returns the last page */
  private static int readBook(ClientGameTestContext context, String name, boolean fresh) {
    context.getInput().pressKey(options -> options.keyUse);
    context.waitTicks(10);
    check(context.computeOnClient(client -> client.gui.screen() instanceof BookScreen), "book did not open from the " + name);
    int start = context.computeOnClient(client -> ((BookScreen)client.gui.screen()).getPage_());
    check(fresh == (start == -1), "wrong first page from the " + name + ": " + start);
    for (int i = 0; i < 3; i++) {
      context.getInput().scroll(-1);
      context.waitTick();
    }
    int page = context.computeOnClient(client -> ((BookScreen)client.gui.screen()).getPage_());
    check(page == start + 3, "pages did not turn: " + start + " to " + page);
    shot(context, "book_from_" + name);
    context.getInput().pressKey(InputConstants.KEY_ESCAPE);
    context.waitTicks(10);
    check(context.computeOnClient(client -> client.gui.screen() == null), "book did not close");
    return page;
  }

  /** Worn armor on armor stands, on zombies and on the player */
  private static void armor(ClientGameTestContext context, TestSingleplayerContext game, BlockPos o) {
    game.getServer().runCommand("time set 6000");
    game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(o.getX() - 12, o.getY(), o.getZ() + 1, o.getX() + 12, o.getY() + 8, o.getZ() + 12));
    game.getServer().runCommand("fill %d %d %d %d %d %d white_concrete".formatted(o.getX() - 12, o.getY(), o.getZ() + 8, o.getX() + 12, o.getY() + 8, o.getZ() + 8));
    game.getServer().runCommand("fill %d %d %d %d %d %d white_concrete".formatted(o.getX() - 12, o.getY() + 2, o.getZ() + 6, o.getX() + 12, o.getY() + 2, o.getZ() + 7));
    String[] skulls = {"bone", "necrotic_bone", "blaze", "ender_pearl", "gunpowder", "dragon_scale", "ice", "leather", "iron", "copper", "string", "darkthread", "gold", "rose_gold", "pig_iron", "knightmetal"};
    String[] slimes = {"earthslime", "skyslime", "blood", "ichor", "enderslime", "magma"};
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ArmorType[] types = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
      for (int i = 0; i < 9 + skulls.length; i++) {
        LivingEntity stand = i == 3 ? new Zombie(EntityTypes.ZOMBIE, level) : new ArmorStand(EntityTypes.ARMOR_STAND, level);
        if (stand instanceof Zombie zombie) {
          zombie.setNoAi(true);
        }
        boolean head = i >= 9;
        int column = head ? i - 9 : i;
        stand.snapTo(o.getX() + (head ? 8 - column : 6 - column * 1.5), o.getY() + (head ? 3 : 0), o.getZ() + (head ? 6.5 : 4.5), 180, 0);
        stand.setYHeadRot(180);
        stand.setYBodyRot(180);
        for (ArmorType type : types) {
          ItemStack stack = switch (i) {
            case 0, 3 -> tool(TinkerTools.plateArmor.get(type), -1, null, "cobalt", "iron");
            case 1 -> tool(TinkerTools.plateArmor.get(type), 0x20C040, "minecraft:gold", "manyullyn", "iron");
            case 2 -> tool(TinkerTools.plateArmor.get(type), -1, "tconstruct:cobalt", "rose_gold", "leather");
            case 4 -> tool(TinkerTools.travelersGear.get(type), -1, null, "rose_gold", "leather");
            case 5 -> tool(TinkerTools.travelersGear.get(type), 0xC02020, "minecraft:diamond", "iron", "leather");
            case 6 -> tool(TinkerTools.slimesuit.get(type), -1, null, type == ArmorType.CHESTPLATE ? "phantom" : type == ArmorType.LEGGINGS ? "chorus" : "leather", "enderslime");
            case 7 -> type == ArmorType.CHESTPLATE ? tool(TinkerTools.slimeWings.get(), -1, null, "enderslime") : ItemStack.EMPTY;
            case 8 -> type == ArmorType.CHESTPLATE ? tool(TinkerTools.slimeWings.get(), 0xE0A020, null, "blood") : ItemStack.EMPTY;
            default -> type == ArmorType.HELMET ? tool(TinkerTools.slimesuit.get(type), -1, null, skulls[column], slimes[column % slimes.length]) : ItemStack.EMPTY;
          };
          stand.setItemSlot(type.getSlot(), stack);
        }
        if (i == 7 || i == 8) {
          stand.snapTo(stand.getX(), stand.getY(), stand.getZ(), 0, 0);
        }
        level.addFreshEntity(stand);
      }
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      for (ArmorType type : types) {
        player.setItemSlot(type.getSlot(), tool(TinkerTools.plateArmor.get(type), -1, null, "manyullyn", "cobalt"));
      }
    });
    game.getServer().runCommand("tp @a %d %d %d 0 10".formatted(o.getX() + 3, o.getY(), o.getZ()));
    context.waitTicks(30);
    shot(context, "armor_left");
    game.getServer().runCommand("tp @a %d %d %d 0 10".formatted(o.getX() - 3, o.getY(), o.getZ()));
    context.waitTicks(10);
    shot(context, "armor_right");
    game.getServer().runCommand("gamemode spectator @a");
    game.getServer().runCommand("tp @a %d %d %d 0 5".formatted(o.getX() + 4, o.getY() + 2, o.getZ() + 2));
    context.waitTicks(10);
    shot(context, "armor_skulls_left");
    game.getServer().runCommand("tp @a %d %d %d 0 5".formatted(o.getX() - 4, o.getY() + 2, o.getZ() + 2));
    context.waitTicks(10);
    shot(context, "armor_skulls_right");
    game.getServer().runCommand("gamemode creative @a");
    game.getServer().runCommand("tp @a %d %d %d 0 10".formatted(o.getX(), o.getY(), o.getZ() - 8));
    context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
    context.waitTicks(10);
    shot(context, "armor_player");
    context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
    game.getServer().runCommand("kill @e[type=!player]");
    game.getServer().runCommand("clear @a");
  }

  /** Opens the screen of each table */
  private static void screens(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    BlockPos pos = origin.offset(0, 0, 2);
    game.getServer().runCommand("give @a tconstruct:pattern 5");
    for (String name : List.of("crafting_station", "tinker_station", "part_builder", "modifier_worktable", "tinkers_anvil", "scorched_anvil", "part_chest", "tinkers_chest", "cast_chest", "seared_melter", "scorched_alloyer", "seared_heater")) {
      game.getServer().runCommand("setblock %d %d %d tconstruct:%s".formatted(pos.getX(), pos.getY(), pos.getZ(), name));
      context.waitTicks(3);
      use(game, pos);
      context.waitTicks(10);
      String screen = context.computeOnClient(client -> client.gui.screen() == null ? "none" : client.gui.screen().getClass().getSimpleName());
      System.out.println("SCREEN " + name + ": " + screen);
      shot(context, "screen_" + name);
      context.setScreen(() -> null);
      context.waitTicks(2);
    }
    game.getServer().runCommand("setblock %d %d %d air".formatted(pos.getX(), pos.getY(), pos.getZ()));
  }

  private static void blocks(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    List<Identifier> blocks = BuiltInRegistries.BLOCK.keySet().stream().filter(id -> id.getNamespace().equals("tconstruct") && !(BuiltInRegistries.BLOCK.getValue(id) instanceof LiquidBlock)).sorted().toList();
    game.getServer().runCommand("time set 6000");
    for (int i = 0; i < blocks.size(); i++) {
      BlockPos pos = origin.offset(i % 30 * 2 - 30, 1, 8 + i / 30 * 2);
      game.getServer().runCommand("setblock %d %d %d %s".formatted(pos.getX(), pos.getY(), pos.getZ(), blocks.get(i)));
    }
    System.out.println("BLOCKS " + blocks);
    game.getServer().runCommand("gamemode spectator @a");
    game.getServer().runCommand("kill @e[type=item]");
    int rows = blocks.size() / 30 + 1;
    for (int i = 0; i * 6 < rows; i++) {
      for (int side = 0; side < 2; side++) {
        game.getServer().runCommand("tp @a %d %d %d 0 50".formatted(origin.getX() - 15 + side * 30, origin.getY() + 11, origin.getZ() + 2 + i * 12));
        context.waitTicks(30);
        shot(context, "blocks_" + i + (side == 0 ? "a" : "b"));
      }
    }
  }

  /** Shows all items of the mod in a grid */
  private static class ItemScreen extends Screen {
    private final List<ItemStack> stacks = new ArrayList<>();

    private ItemScreen(boolean tools) {
      super(Component.literal("Items"));
      MaterialVariant[] materials = {MaterialVariant.of((MaterialVariantId)MaterialIds.iron), MaterialVariant.of((MaterialVariantId)MaterialIds.wood), MaterialVariant.of((MaterialVariantId)MaterialIds.cobalt)};
      for (Item item : BuiltInRegistries.ITEM) {
        if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("tconstruct") && (item instanceof IModifiable || item instanceof IMaterialItem) == tools) {
          if (item instanceof IModifiable modifiable) {
            for (MaterialVariant material : materials) {
              stacks.add(ToolBuildHandler.createSingleMaterial(modifiable, material));
            }
          } else if (item instanceof IMaterialItem part) {
            stacks.add(part.withMaterialForDisplay(MaterialIds.iron));
          } else {
            stacks.add(new ItemStack(item));
          }
        }
      }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      int columns = width / 17;
      graphics.fill(0, 0, width, height, 0xFF8B8B8B);
      for (int i = 0; i < stacks.size(); i++) {
        graphics.item(stacks.get(i), i % columns * 17, i / columns * 17);
      }
    }
  }
}
