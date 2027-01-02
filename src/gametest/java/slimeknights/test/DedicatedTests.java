package slimeknights.test;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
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

/**
 * Runs in a dedicated server, where nothing from the client exists. Prepares the world for the player of {@link MultiplayerTests#join},
 * closes when it leaves, and when opened again checks that everything is still there. Uses the folder in TC_DEDICATED.
 */
public class DedicatedTests implements DedicatedServerModInitializer {
  private static final BlockPos STATION = new BlockPos(0, -60, 2);
  private static final BlockPos MELTER = new BlockPos(3, -59, 1);
  private static final BlockPos CRAFTING = new BlockPos(0, -60, -2);
  private int joined = -1;

  @Override
  public void onInitializeServer() {
    String name = System.getenv("TC_DEDICATED");
    if (name == null) return;
    Path folder = Path.of(name);
    Path saved = folder.resolve("saved.txt");
    ServerLifecycleEvents.SERVER_STARTED.register(server -> {
      try {
        if (Files.exists(saved)) {
          String before = Files.readString(saved);
          String after = state(server);
          System.out.println("MULTI antes   " + before);
          System.out.println("MULTI despues " + after);
          System.out.println(before.equals(after) ? "MULTI bien: the world is the same after opening the server again" : "MULTI mal: the world changed");
          server.halt(false);
          return;
        }
        Files.write(folder.resolve("server.txt"), describe(server.overworld()));
        prepare(server);
        System.out.println("MULTI bien: the server started");
        Files.writeString(folder.resolve("started"), "");
      } catch (Throwable e) {
        System.out.println("MULTI mal: " + e);
        e.printStackTrace();
        server.halt(false);
      }
    });
    ServerTickEvents.END_SERVER_TICK.register(server -> {
      var players = server.getPlayerList().getPlayers();
      try {
        if (joined < 0) {
          if (!players.isEmpty()) {
            joined = server.getTickCount();
            gear(server, players.getFirst());
          }
        } else if (Files.exists(folder.resolve("op")) && !players.isEmpty() && !server.getPlayerList().isOp(players.getFirst().nameAndId())) {
          server.getPlayerList().op(players.getFirst().nameAndId());
        } else if (Files.exists(folder.resolve("ready")) && !Files.exists(folder.resolve("end"))) {
          System.out.println("MULTI bien: the player finished its checks");
          Files.writeString(folder.resolve("end"), "");
        } else if (players.isEmpty() && !Files.exists(saved)) {
          System.out.println(Files.exists(folder.resolve("end")) ? "MULTI bien: the player left" : "MULTI mal: the player left before finishing");
          Files.writeString(saved, state(server));
          server.halt(false);
        }
      } catch (Throwable e) {
        System.out.println("MULTI mal: " + e);
        e.printStackTrace();
        server.halt(false);
      }
    });
  }

  private static void command(MinecraftServer server, String command) {
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
  }

  private static String state(MinecraftServer server) {
    ServerLevel level = server.overworld();
    StringBuilder text = new StringBuilder();
    // saved blocks, the ones that melt keep changing so they are stopped in prepare
    TinkerStationBlockEntity station = (TinkerStationBlockEntity)level.getBlockEntity(STATION);
    for (int i = 0; i < station.getContainerSize(); i++) text.append(station.getItem(i)).append(' ').append(station.getItem(i).getComponentsPatch()).append(", ");
    CraftingStationBlockEntity crafting = (CraftingStationBlockEntity)level.getBlockEntity(CRAFTING);
    for (int i = 0; i < 9; i++) text.append(crafting.getItem(i)).append(", ");
    MelterBlockEntity melter = (MelterBlockEntity)level.getBlockEntity(MELTER);
    for (int i = 0; i < extra().size(); i++) {
      var be = level.getBlockEntity(extra(i));
      text.append(level.getBlockState(extra(i))).append(be == null ? " none, " : " " + BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()) + ", ");
    }
    return text.append(BuiltInRegistries.FLUID.getKey(melter.getTank().getFluid().getFluid())).append(' ').append(melter.getTank().getFluidAmount()).toString();
  }

  /** Makes a list of everything the server sends, one thing per line */
  static List<String> describe(Level level) {
    TreeMap<String,String> data = new TreeMap<>();
    var materials = MaterialRegistry.getInstance();
    for (IMaterial material : materials.getAllMaterials()) {
      data.put("material " + material.getIdentifier(), "tier " + material.getTier() + " order " + material.getSortOrder() + " hidden " + material.isHidden() + " craftable " + material.isCraftable()
        + " stats " + materials.getAllStats(material.getIdentifier()).stream().map(stats -> stats.getIdentifier() + "=" + stats.getLocalizedInfo().stream().map(text -> text.getString()).toList()).sorted().toList()
        + " traits " + materials.getDefaultTraits(material.getIdentifier()));
    }
    ModifierManager.INSTANCE.getAllValues().forEach(modifier -> data.put("modifier " + modifier.getId(), modifier.getClass().getSimpleName() + " " + modifier.getHooks().getAllModules().size() + " modules, priority " + modifier.getPriority()));
    BuiltInRegistries.ITEM.stream().filter(item -> item instanceof IModifiable).forEach(item -> {
      var definition = ((IModifiable)item).getToolDefinition();
      data.put("tool " + BuiltInRegistries.ITEM.getKey(item), "loaded " + definition.isDataLoaded() + ", " + definition.getData().getHooks().getAllModules().size() + " modules, slots " + StationSlotLayoutLoader.getInstance().get(BuiltInRegistries.ITEM.getKey(item)).getInputSlots().size());
    });
    BuiltInRegistries.FLUID.forEach(fluid -> {
      var effects = FluidEffectManager.INSTANCE.find(fluid);
      if (effects.hasEffects()) {
        data.put("fluid " + BuiltInRegistries.FLUID.getKey(fluid), effects.hasEntityEffects() + " " + effects.hasBlockEffects());
      }
    });
    RecipeLookup.of(level).getRecipes().stream().filter(recipe -> recipe.id().identifier().getNamespace().equals("tconstruct"))
      // nothing in the client uses these
      .filter(recipe -> recipe.value().getType() != RecipeType.BREWING && recipe.value().getType() != RecipeType.STONECUTTING)
      .forEach(recipe -> data.put("recipe " + recipe.id().identifier(), recipe.value().getClass().getSimpleName()));
    return data.entrySet().stream().map(entry -> entry.getKey() + ": " + entry.getValue()).toList();
  }


  /** Every block with contents, from all the mods installed */
  private static List<net.minecraft.world.level.block.Block> extra() {
    return BuiltInRegistries.BLOCK.stream().filter(block -> block instanceof net.minecraft.world.level.block.EntityBlock && !BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft")).toList();
  }

  private static BlockPos extra(int i) {
    return new BlockPos(20 + (i % 16) * 5, -60, (i / 16) * 5);
  }

  private static void prepare(MinecraftServer server) {
    for (String command : List.of("forceload add -8 -8 8 8", "gamerule respawn_radius 0", "fill -8 -60 -8 8 -54 8 air", "setblock 0 -60 2 tconstruct:tinker_station", "setblock 0 -60 -2 tconstruct:crafting_station",
      "setblock 3 -60 1 tconstruct:seared_fuel_tank", "setblock 3 -59 1 tconstruct:seared_melter[facing=west]", "setblock -2 -60 1 stone", "fill -3 -60 5 3 -58 5 tconstruct:clear_glass")) {
      command(server, command);
    }
    ServerLevel level = server.overworld();
    command(server, "forceload add 16 0 110 90");
    for (int i = 0; i < extra().size(); i++) level.setBlock(extra(i), extra().get(i).defaultBlockState(), 2);
    System.out.println("MULTI bloques con contenido " + extra().size());
    CraftingStationBlockEntity crafting = (CraftingStationBlockEntity)level.getBlockEntity(CRAFTING);
    for (int i = 0; i < 9; i++) {
      if (i != 4) crafting.setItem(i, new ItemStack(Items.OAK_PLANKS, 2));
    }
    TinkerStationBlockEntity station = (TinkerStationBlockEntity)level.getBlockEntity(STATION);
    station.setItem(1, TinkerToolParts.pickHead.get().withMaterial(MaterialIds.iron).copyWithCount(2));
    station.setItem(2, TinkerToolParts.toolHandle.get().withMaterial(MaterialIds.wood).copyWithCount(2));
    station.setItem(3, TinkerToolParts.toolBinding.get().withMaterial(MaterialIds.wood).copyWithCount(2));
    ((ITankBlockEntity)level.getBlockEntity(MELTER.below())).getTank().fill(new FluidStack(Fluids.LAVA, 2000), FluidAction.EXECUTE);
    ((MelterBlockEntity)level.getBlockEntity(MELTER)).getItemHandler().setStackInSlot(0, new ItemStack(Items.RAW_COPPER));
  }

  private static void gear(MinecraftServer server, ServerPlayer player) {
    MaterialNBT materials = MaterialNBT.builder().add(MaterialVariant.of(MaterialVariantId.parse("tconstruct:cobalt"))).add(MaterialVariant.of(MaterialVariantId.parse("tconstruct:iron"))).build();
    Item chest = TinkerTools.plateArmor.get(ArmorType.CHESTPLATE);
    player.setItemSlot(EquipmentSlot.CHEST, ToolStack.createTool(chest, ((IModifiable)chest).getToolDefinition(), materials).createStack());
    player.getInventory().setItem(8, new ItemStack(TinkerGadgets.quartzShuriken.get(), 5));
    command(server, "gamemode survival @a");
    command(server, "tp @a 0.5 -60 0.5 0 0");
  }
}
