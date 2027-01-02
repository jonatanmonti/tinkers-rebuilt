package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import slimeknights.mantle.platform.legacy.IMultiRecipe;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.modifiers.ModifierRecipeLookup;
import slimeknights.tconstruct.library.recipe.modifiers.ModifierSalvage;
import slimeknights.tconstruct.library.recipe.modifiers.adding.IDisplayModifierRecipe;
import slimeknights.tconstruct.library.recipe.partbuilder.IDisplayPartBuilderRecipe;
import slimeknights.tconstruct.library.recipe.partbuilder.Pattern;
import slimeknights.tconstruct.library.recipe.tinkerstation.IDisplayTinkerStationRecipe;
import slimeknights.tconstruct.library.recipe.worktable.IModifierWorktableRecipe;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.IToolPart;
import slimeknights.tconstruct.library.tools.definition.module.material.ToolPartsHook;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.ModifierWorktableBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.PartBuilderBlockEntity;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tools.TinkerToolParts;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Map;

/** Every recipe of the part builder, station, anvil and worktable, made for real, taking the ingredients */
class BuildEverything extends EverythingTests {
  private BuildEverything(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    BuildEverything tests = new BuildEverything(context, game, origin);
    tests.command("gamemode survival @a");
    tests.command("effect give @a resistance infinite 5 true");
    context.waitTicks(20);
    tests.game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      BlockPos pos = origin.offset(3, 0, 3);
      level.setBlock(pos, TinkerTables.partBuilder.get().defaultBlockState(), 3);
      level.setBlock(pos.east(2), TinkerTables.tinkersAnvil.get().defaultBlockState(), 3);
      level.setBlock(pos.east(4), TinkerTables.modifierWorktable.get().defaultBlockState(), 3);
      parts(server, player, (PartBuilderBlockEntity)level.getBlockEntity(pos));
      build(server, player, (TinkerStationBlockEntity)level.getBlockEntity(pos.east(2)));
      station(server, player, (TinkerStationBlockEntity)level.getBlockEntity(pos.east(2)), (ModifierWorktableBlockEntity)level.getBlockEntity(pos.east(4)));
      worktable(server, player, (ModifierWorktableBlockEntity)level.getBlockEntity(pos.east(4)));
    });
    game.close();
    finish();
  }

  private static String describe(Throwable error) {
    while (error.getCause() != null) error = error.getCause();
    return error + " " + java.util.Arrays.stream(error.getStackTrace()).filter(e -> e.getClassName().startsWith("slimeknights")).limit(4).map(StackTraceElement::toString).toList();
  }

  private static void parts(MinecraftServer server, ServerPlayer player, PartBuilderBlockEntity table) {
    // the part builder and the rest of the mod must see the same material in every item
    for (var item : BuiltInRegistries.ITEM) {
      table.setItem(0, new ItemStack(item));
      var value = table.getMaterialRecipe();
      var found = slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache.findRecipe(new ItemStack(item));
      if (item instanceof slimeknights.tconstruct.library.tools.part.IMaterialItem || value == null && found.getMaterial().isEmpty()) continue;
      result("objetos que son un material", id(item), value != null && value.getMaterial().getVariant().equals(found.getMaterial().getVariant()) ? null : "el armador ve " + (value == null ? null : value.getMaterial()) + " y el resto " + found.getMaterial() + " de " + found.getId());
    }
    for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
      if (holder.value().getType() != TinkerRecipeTypes.PART_BUILDER.get()) continue;
      String name = holder.id().identifier().getPath();
      boolean recycle = name.contains("recycl");
      List<IDisplayPartBuilderRecipe> displays = new ArrayList<>();
      if (holder.value() instanceof IMultiRecipe<?> multi) multi.getRecipes(server.registryAccess()).forEach(d -> displays.add((IDisplayPartBuilderRecipe)d));
      else if (holder.value() instanceof IDisplayPartBuilderRecipe display) displays.add(display);
      if (displays.isEmpty()) say("sin mostrar armador " + name + " " + holder.value().getClass().getSimpleName());
      for (IDisplayPartBuilderRecipe display : displays) {
        List<ItemStack> materials = new ArrayList<>(display.getMaterialItems());
        materials.addAll(display.getHiddenInputs());
        // some do not need material, only the pattern
        if (materials.isEmpty()) materials.add(ItemStack.EMPTY);
        for (ItemStack material : materials) {
          for (Pattern pattern : display.getPatterns()) {
            for (ItemStack patternItem : display.getPatternItems()) {
              String error = null;
              try {
                player.getInventory().clearContent();
                table.setItem(0, ItemStack.EMPTY);
                table.setItem(1, ItemStack.EMPTY);
                ItemStack input = material.copy();
                if (input.getCount() > input.getMaxStackSize()) {
                  // 72 nuggets do not fit in the slot, in the original neither
                  result("partes que piden mas de una pila (tampoco se puede en el original)", name + " " + material + " " + patternItem, null);
                  continue;
                }
                if (input.getItem() instanceof IModifiable tool) input = ToolBuildHandler.buildItemRandomMaterials(tool, RandomSource.create(3)).copyWithCount(input.getCount());
                if (!recycle && !input.isEmpty()) input.setCount(input.getMaxStackSize());
                int before = input.getCount();
                table.setItem(0, input);
                table.setItem(1, patternItem.copyWithCount(1));
                table.selectRecipe(pattern);
                ItemStack result = table.calcResult(player);
                if (table.getPartRecipe() == null && material.is(net.minecraft.world.item.Items.BAMBOO_PLANKS)) error = "bambu";
                else if (table.getPartRecipe() == null) error = "no aparece el dibujo, hay " + table.getSortedButtons().size();
                else if (result.isEmpty()) error = "sin resultado";
                else {
                  boolean expected = recycle || display.getResultItems().stream().anyMatch(stack -> ItemStack.isSameItem(stack, result) && stack.getCount() <= result.getCount());
                  table.onCraft(player, result, 1);
                  if (!expected) error = "salio " + result + " y no " + display.getResultItems().stream().limit(3).toList();
                  else if (before > 0 && table.getItem(0).getCount() >= before && ItemStack.isSameItem(table.getItem(0), material)) error = "no gasto el material";
                }
              } catch (Throwable e) {
                error = describe(e);
              }
              // bamboo planks are bamboo, not wood, although the list of wood shows them. Same data as the original
              if ("bambu".equals(error)) error = slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache.findRecipe(material).getMaterial().getId().getPath().equals("bamboo") ? null : "no es bambu";
              result(recycle ? "reciclar en el armador de partes" : "partes en el armador", name + " " + material + " " + pattern + " " + patternItem, error);
            }
          }
        }
      }
    }
  }

  /** Every tool with parts, made of every material, then broken and repaired with that material */
  private static void build(MinecraftServer server, ServerPlayer player, TinkerStationBlockEntity station) {
    for (var item : BuiltInRegistries.ITEM) {
      if (!(item instanceof IModifiable tool)) continue;
      List<IToolPart> parts = ToolPartsHook.parts(tool.getToolDefinition());
      if (parts.isEmpty()) continue;
      // the rest are made by casting, tested there
      var recipe = server.getRecipeManager().getRecipes().stream().filter(h -> h.value() instanceof slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe build && build.getDisplayOutput().stream().anyMatch(out -> out.is(item))).map(h -> (slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe)h.value()).findFirst().orElse(null);
      if (recipe == null) {
        say("sin receta de armado, se hace con molde: " + id(item));
        continue;
      }
      for (IMaterial material : MaterialRegistry.getMaterials()) {
        // the parts that do not take this material use the first that fits
        List<ItemStack> stacks = new ArrayList<>();
        boolean used = false;
        for (IToolPart part : parts) {
          if (part.canUseMaterial(material.getIdentifier())) {
            stacks.add(part.withMaterial(material.getIdentifier()));
            used = true;
          } else {
            stacks.add(part.withMaterial(MaterialRegistry.getMaterials().stream().filter(m -> part.canUseMaterial(m.getIdentifier())).findFirst().orElseThrow().getIdentifier()));
          }
        }
        if (!used) continue;
        String name = id(item) + " " + material.getIdentifier().getPath();
        String error = null;
        ItemStack built = ItemStack.EMPTY;
        try {
          clear(station);
          recipe.getExtraRequirements().forEach(extra -> stacks.add(extra.getItems()[0].copyWithCount(1)));
          for (int i = 0; i < stacks.size(); i++) station.setItem(i + 1, stacks.get(i).copy());
          built = station.calcResult(player).copy();
          if (!built.is(item)) error = "salio " + built + " de " + stacks + (station.getCurrentError() == null ? "" : station.getCurrentError().getString());
          else {
            station.onCraft(player, built, built.getCount());
            for (int i = 1; i < station.getContainerSize(); i++) if (!station.getItem(i).isEmpty()) error = "quedaron partes " + station.getItem(i);
          }
        } catch (Throwable e) {
          error = describe(e);
        }
        result("herramientas armadas con sus partes", name, error);
        if (error != null || !built.isDamageableItem()) continue;
        try {
          error = null;
          ToolStack broken = ToolStack.copyFrom(built);
          var repair = slimeknights.tconstruct.library.tools.definition.module.material.MaterialRepairToolHook.getRepairMaterials(broken);
          if (!repair.contains(material.getIdentifier()) || !TinkerToolParts.repairKit.get().canUseMaterial(material.getIdentifier())) continue;
          ToolDamageUtil.breakTool(built);
          broken = ToolStack.from(built);
          int damage = broken.getDamage();
          clear(station);
          station.setItem(0, built.copy());
          station.setItem(1, TinkerToolParts.repairKit.get().withMaterial(material.getIdentifier()));
          ItemStack fixed = station.calcResult(player).copy();
          if (fixed.isEmpty()) error = "no se repara " + (station.getCurrentError() == null ? "" : station.getCurrentError().getString());
          else {
            station.onCraft(player, fixed, 1);
            ToolStack after = ToolStack.from(fixed);
            if (after.isBroken() || after.getDamage() >= damage) error = "sigue rota " + after.getDamage() + "/" + damage;
            else if (!station.getItem(1).isEmpty()) error = "no gasto el kit";
          }
        } catch (Throwable e) {
          error = describe(e);
        }
        result("herramientas rotas y reparadas", name, error);
      }
    }
  }

  private static boolean needsOther(net.minecraft.network.chat.Component error) {
    return error != null && error.getString().toLowerCase(java.util.Locale.ROOT).contains("requires");
  }

  private static List<ItemStack> items(IDisplayTinkerStationRecipe display, int slot) {
    try {
      return display.getDisplayItems(slot);
    } catch (IndexOutOfBoundsException e) {
      return List.of();
    }
  }

  private static void clear(TinkerStationBlockEntity station) {
    for (int i = 0; i < station.getContainerSize(); i++) station.setItem(i, ItemStack.EMPTY);
  }

  /** Real materials in place of those of the screen, and room for any upgrade */
  private static ItemStack slots(ItemStack stack) {
    if (!(stack.getItem() instanceof IModifiable)) return stack.copy();
    ToolStack tool = ToolStack.copyFrom(stack);
    for (SlotType type : SlotType.getAllSlotTypes()) tool.getPersistentData().addSlots(type, 10);
    tool.rebuildStats();
    ItemStack copy = tool.createStack(stack.getCount());
    return copy;
  }

  private static void station(MinecraftServer server, ServerPlayer player, TinkerStationBlockEntity station, ModifierWorktableBlockEntity worktable) {
    Set<String> salvaged = new TreeSet<>();
    IModifierWorktableRecipe remove = server.getRecipeManager().getRecipes().stream().filter(h -> h.id().identifier().getPath().contains("remove_modifier")).map(h -> (IModifierWorktableRecipe)h.value()).findFirst().orElse(null);
    if (remove == null) say("MAL no hay receta para quitar mejoras");
    for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
      if (holder.value().getType() != TinkerRecipeTypes.TINKER_STATION.get()) continue;
      String name = holder.id().identifier().getPath();
      List<IDisplayTinkerStationRecipe> displays = new ArrayList<>();
      if (holder.value() instanceof IMultiRecipe<?> multi) multi.getRecipes(server.registryAccess()).forEach(d -> displays.add((IDisplayTinkerStationRecipe)d));
      else if (holder.value() instanceof IDisplayTinkerStationRecipe display) displays.add(display);
      if (displays.isEmpty()) {
        if (!holder.value().getClass().getSimpleName().equals("ToolBuildingRecipe")) say("sin mostrar yunque " + name + " " + holder.value().getClass().getSimpleName());
        continue;
      }
      int number = 0;
      for (IDisplayTinkerStationRecipe display : displays) {
        String kind = display instanceof IDisplayModifierRecipe ? "mejoras puestas en el yunque" : "cambios y arreglos en el yunque";
        int variants = 1;
        int slots = Math.max(5, display.getInputCount());
        boolean hasItems = false;
        for (int i = 0; i < slots; i++) {
          int size = items(display, i).size();
          hasItems |= size > 0;
          variants = Math.max(variants, size);
        }
        if (!hasItems) {
          // the other half of the swapping recipe, for the screen of other mods
          number++;
          continue;
        }
        String missing = null;
        for (int i = 0; i < display.getInputCount(); i++) if (display instanceof IDisplayModifierRecipe && items(display, i).isEmpty()) missing = display.getVariant() == null ? "?" : display.getVariant().getString();
        if (missing != null) {
          say("pide un objeto que no existe sin otros mods: " + name + " " + missing);
          number++;
          continue;
        }
        List<String> bad = new ArrayList<>();
        int good = 0;
        for (ItemStack tool : display.getToolWithoutModifier()) {
          for (int v = 0; v < variants; v++) {
            try {
              clear(station);
              station.setItem(0, slots(tool));
              List<ItemStack> inputs = new ArrayList<>();
              for (int i = 0; i < slots; i++) {
                List<ItemStack> options = items(display, i);
                if (options.isEmpty()) continue;
                inputs.add(options.get(v % options.size()).copy());
                station.setItem(i + 1, inputs.getLast().copy());
              }
              ItemStack result = station.calcResult(player).copy();
              if (result.isEmpty() && needsOther(station.getCurrentError())) {
                // it needs another upgrade first, and says it
                ItemStack ready = station.getItem(0).copy();
                ToolStack tooled = ToolStack.from(ready);
                tooled.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct", name.contains("long_fall") ? "feather_falling" : "springing"), name.contains("long_fall") ? 4 : 1);
                station.setItem(0, tooled.createStack());
                result = station.calcResult(player).copy();
              }
              if (result.isEmpty()) {
                bad.add(id(tool.getItem()) + " con " + inputs + ": " + (station.getCurrentError() == null ? "ninguna receta" : station.getCurrentError().getString()));
                continue;
              }
              station.onCraft(player, result, 1);
              good++;
              if (!(display instanceof IDisplayModifierRecipe modifier) || !(result.getItem() instanceof IModifiable)) continue;
              // take it out again
              var entry = modifier.getDisplayResult();
              ToolStack made = ToolStack.from(result);
              int level = made.getUpgrades().getLevel(entry.getId());
              if (level == 0) {
                if (made.getModifierLevel(entry.getId()) == 0) bad.add(id(tool.getItem()) + " no tiene la mejora " + entry.getId());
                continue;
              }
              if (remove == null) continue;
              ModifierSalvage salvage = ModifierRecipeLookup.getSalvage(result, made, entry.getId(), level);
              for (int i = 0; i < worktable.getContainerSize(); i++) worktable.setItem(i, ItemStack.EMPTY);
              worktable.setItem(0, result.copyWithCount(1));
              for (int i = 0; i < remove.getInputCount(); i++) worktable.setItem(i + 1, remove.getDisplayItems(i).getFirst().copy());
              List<ModifierEntry> buttons = worktable.getCurrentButtons();
              int index = -1;
              for (int i = 0; i < buttons.size(); i++) if (buttons.get(i).getId().equals(entry.getId())) index = i;
              worktable.selectModifier(index);
              ItemStack without = worktable.calcResult(player).copy();
              String error = null;
              if (index < 0) error = "no aparece para quitarla";
              else if (without.isEmpty()) error = "no se puede quitar: " + worktable.getCurrentMessage().getString();
              else {
                worktable.onCraft(player, without, 1);
                ToolStack clean = ToolStack.from(without);
                if (clean.getUpgrades().getLevel(entry.getId()) != level - 1) error = "quedo en nivel " + clean.getUpgrades().getLevel(entry.getId());
                else if (salvage != null) {
                  salvaged.add(salvage.getId().toString());
                }
              }
              result("mejoras quitadas en el banco", name + " " + entry.getId() + " " + id(tool.getItem()), error);
            } catch (Throwable e) {
              bad.add(id(tool.getItem()) + ": " + describe(e));
            }
          }
        }
        result(kind, name + (displays.size() > 1 ? "#" + number : ""), good > 0 && bad.isEmpty() ? null : "bien " + good + ", mal " + bad.size() + " " + bad.stream().limit(2).toList());
        number++;
      }
    }
    Collection<String> all = new TreeSet<>();
    for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) if (holder.value() instanceof ModifierSalvage salvage) all.add(salvage.getId().toString());
    // the levels that a single upgrade does not reach
    for (var item : BuiltInRegistries.ITEM) {
      if (!(item instanceof IModifiable modifiable) || remove == null) continue;
      for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
        if (!(holder.value() instanceof ModifierSalvage salvage) || salvaged.contains(salvage.getId().toString())) continue;
        for (int level = 1; level <= 5; level++) {
          ToolStack tool = ToolStack.copyFrom(ToolBuildHandler.buildItemRandomMaterials(modifiable, RandomSource.create(3)));
          if (salvage.getId().getPath().contains("drill_attack")) tool.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct", "springing"), 1);
          tool.addModifier(salvage.getModifier(), level);
          ItemStack stack = tool.createStack();
          if (ModifierRecipeLookup.getSalvage(stack, tool, salvage.getModifier(), level) != salvage) continue;
          for (int i = 0; i < worktable.getContainerSize(); i++) worktable.setItem(i, ItemStack.EMPTY);
          worktable.setItem(0, stack);
          for (int i = 0; i < remove.getInputCount(); i++) worktable.setItem(i + 1, remove.getDisplayItems(i).getFirst().copy());
          List<ModifierEntry> buttons = worktable.getCurrentButtons();
          for (int i = 0; i < buttons.size(); i++) if (buttons.get(i).getId().equals(salvage.getModifier())) worktable.selectModifier(i);
          ItemStack without = worktable.calcResult(player).copy();
          if (without.isEmpty()) continue;
          worktable.onCraft(player, without, 1);
          if (ToolStack.from(without).getUpgrades().getLevel(salvage.getModifier()) == level - 1) salvaged.add(salvage.getId().toString());
          break;
        }
      }
    }
    for (String salvage : all) result("espacios devueltos al quitar mejoras", salvage, salvaged.contains(salvage) ? null : "no se uso");
  }

  private static void worktable(MinecraftServer server, ServerPlayer player, ModifierWorktableBlockEntity table) {
    // every upgrade in tools of each kind, so that there is something to take out
    Map<String, List<ItemStack>> tools = new TreeMap<>();
    for (var item : BuiltInRegistries.ITEM) {
      if (item instanceof IModifiable tool) tools.computeIfAbsent(id(item), k -> new ArrayList<>()).add(ToolBuildHandler.buildItemRandomMaterials(tool, RandomSource.create(7)));
    }
    for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
      if (!(holder.value() instanceof IModifierWorktableRecipe recipe)) continue;
      String name = holder.id().identifier().getPath();
      boolean enchant = name.contains("enchantment_converting");
      int good = 0;
      int rejected = 0;
      List<String> bad = new ArrayList<>();
      try {
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack shown : recipe.getInputTools()) {
          if (enchant && name.endsWith("_tool")) {
            // every enchantment that the item takes, at the maximum
            for (var enchantment : server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).listElements().toList()) {
              if (!enchantment.value().canEnchant(shown)) continue;
              ItemStack stack = shown.copyWithCount(1);
              stack.enchant(enchantment, enchantment.value().getMaxLevel());
              stacks.add(stack);
            }
          } else if (!(shown.getItem() instanceof IModifiable)) {
            stacks.add(shown.copy());
          } else {
            for (ModifierEntry option : recipe.getModifierOptions(null)) {
              ToolStack tool = ToolStack.copyFrom(tools.get(id(shown.getItem())).getFirst());
              tool.addModifier(option.getId(), 1);
              tool.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct", "reinforced"), 1);
              stacks.add(tool.createStack(shown.getCount()));
            }
          }
        }
        if (name.endsWith("invisible_ink_removing")) {
          // hide them first
          IModifierWorktableRecipe adding = (IModifierWorktableRecipe)server.getRecipeManager().getRecipes().stream().filter(h -> h.id().identifier().getPath().endsWith("invisible_ink_adding")).findFirst().orElseThrow().value();
          for (var item : BuiltInRegistries.ITEM) {
            if (!(item instanceof IModifiable modifiable)) continue;
            ToolStack tool = ToolStack.copyFrom(ToolBuildHandler.buildItemRandomMaterials(modifiable, RandomSource.create(3)));
            tool.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId("tconstruct", "reinforced"), 1);
            put(table, adding, tool.createStack());
            if (table.getCurrentRecipe() != adding || table.getCurrentButtons().isEmpty()) continue;
            table.selectModifier(0);
            ItemStack hidden = table.calcResult(player).copy();
            if (!hidden.isEmpty()) stacks.add(hidden);
          }
        }
        for (ItemStack stack : stacks) {
          put(table, recipe, stack);
          if (table.getCurrentRecipe() != recipe) {
            bad.add(stack + " usa otra receta " + table.getCurrentRecipe());
            continue;
          }
          int size = table.getCurrentButtons().size();
          for (int b = 0; b < size; b++) {
            put(table, recipe, stack);
            ModifierEntry entry = table.getCurrentButtons().get(b);
            table.selectModifier(b);
            ItemStack result = table.calcResult(player).copy();
            if (result.isEmpty()) {
              // the first cannot go higher and the last lower. The test puts upgrades that need another, which cannot be done playing
              if (needsOther(table.getCurrentMessage())) rejected++;
              else if (!name.contains("sorting") && !table.getCurrentMessage().getString().isEmpty() || size == 1) bad.add(stack + " " + entry.getId() + ": " + table.getCurrentMessage().getString());
            } else {
              table.onCraft(player, result, 1);
              if (!table.getItem(0).isEmpty() && table.getItem(0).getCount() >= stack.getCount()) bad.add(stack + " no se gasto");
              good++;
            }
          }
        }
      } catch (Throwable e) {
        bad.add(describe(e));
      }
      player.getInventory().clearContent();
      // no enchantment of the game matches an upgrade without slot, only those of other mods
      result("recetas del banco de mejoras", name, (good > 0 || name.contains("/slotless_")) && bad.isEmpty() ? null : "bien " + good + ", mal " + bad.size() + " " + bad.stream().distinct().limit(4).toList());
      say("banco " + name + " " + good + ", rechazadas con aviso " + rejected);
    }
  }

  private static void put(ModifierWorktableBlockEntity table, IModifierWorktableRecipe recipe, ItemStack stack) {
    for (int i = 0; i < table.getContainerSize(); i++) table.setItem(i, ItemStack.EMPTY);
    table.setItem(0, stack.copy());
    for (int i = 0; i < recipe.getInputCount(); i++) {
      if (recipe.getDisplayItems(i).isEmpty()) continue;
      ItemStack input = recipe.getDisplayItems(i).getFirst().copy();
      table.setItem(i + 1, input.getMaxStackSize() > 1 ? input.copyWithCount(input.getMaxStackSize()) : input);
    }
  }
}
