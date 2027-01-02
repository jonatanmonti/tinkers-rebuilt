package slimeknights.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.tools.TinkerTools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Things that only fail with other mods installed. Does not name any of them, it looks at everything that is not from the game */
public class TogetherTests extends Mouse {
  private static final Set<String> GAME = Set.of("minecraft", "c", "fabric", "tconstruct-test");

  public TogetherTests(ClientGameTestContext context, TestSingleplayerContext game, BlockPos origin) {
    super(context, game, origin);
  }

  private static void say(String text) {
    System.out.println("JUNTOS " + text);
  }

  public static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
    TogetherTests tests = new TogetherTests(context, game, origin);
    say("mods " + net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata().getId() + " " + mod.getMetadata().getVersion()).filter(name -> !name.startsWith("fabric-") && !name.startsWith("java") && !name.startsWith("mixin")).toList());
    tests.keys();
    tests.recipes();
    tests.pressKeys();
    tests.siege();
    tests.world();
    var save = game.getWorldSave();
    String before = game.getServer().computeOnServer(server -> tests.state(server));
    game.close();
    try (TestSingleplayerContext again = save.open()) {
      context.waitTicks(60);
      TogetherTests loaded = new TogetherTests(context, again, origin);
      String after = again.getServer().computeOnServer(server -> loaded.state(server));
      loaded.shot("juntos_reabierto");
      List<String> first = List.of(before.split("\n")), second = List.of(after.split("\n"));
      List<String> lost = new ArrayList<>(first), extra = new ArrayList<>(second);
      lost.removeAll(second);
      extra.removeAll(first);
      say("guardado: " + first.size() + " cosas, distintas " + lost.size());
      lost.stream().limit(15).forEach(line -> say("antes   " + line));
      extra.stream().limit(15).forEach(line -> say("despues " + line));
      check(lost.isEmpty() && extra.isEmpty(), "The world changed");
    }
    say("fin");
  }

  /** Lists every key shared between two mods, or with the game */
  private void keys() {
    context.runOnClient(client -> {
      Map<String, List<String>> used = new TreeMap<>();
      Map<String, Set<String>> owners = new TreeMap<>();
      for (KeyMapping key : client.options.keyMappings) {
        if (key.isUnbound() || key.getName().startsWith("key.debug.")) continue;
        String id = key.getTranslatedKeyMessage().getString();
        String owner = key.getCategory().id().getNamespace();
        used.computeIfAbsent(id, k -> new ArrayList<>()).add(key.getName() + " (" + Component.translatable(key.getName()).getString() + ", " + owner + ")");
        owners.computeIfAbsent(id, k -> new LinkedHashSet<>()).add(owner);
      }
      used.forEach((key, names) -> { if (names.size() > 1) say("tecla " + key + (owners.get(key).size() > 1 ? " COMPARTIDA " : " mismo mod ") + names); });
    });
  }

  private static ItemStack first(ServerLevel level, Ingredient ingredient) {
    if (ingredient.getCustomIngredient() != null) {
      return ingredient.display().resolveForFirstStack(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level)).copy();
    }
    return new ItemStack(ingredient.items().findFirst().orElseThrow());
  }

  /** Every recipe has to give its own result even with the ones from the other mods */
  private void recipes() {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      Map<String, Integer> count = new TreeMap<>();
      List<String> problems = new ArrayList<>();
      var recipes = level.getServer().getRecipeManager().getRecipes();
      for (RecipeHolder<?> holder : recipes) {
        String mod = holder.id().identifier().getNamespace();
        if (!(holder.value() instanceof CraftingRecipe recipe)) continue;
        try {
          var info = recipe.placementInfo();
          if (info.isImpossibleToPlace()) continue;
          int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
          List<ItemStack> items = new ArrayList<>();
          for (int index : info.slotsToIngredientIndex()) items.add(index < 0 ? ItemStack.EMPTY : first(level, info.ingredients().get(index)));
          while (items.size() % width != 0) items.add(ItemStack.EMPTY);
          CraftingInput input = CraftingInput.of(width, items.size() / width, items);
          if (!recipe.matches(input, level)) continue;
          count.merge(mod, 1, Integer::sum);
          ItemStack result = recipe.assemble(input);
          for (RecipeHolder<?> other : recipes) {
            if (other == holder || other.id().identifier().getNamespace().equals(mod) || !(other.value() instanceof CraftingRecipe second)) continue;
            if (second.matches(input, level) && !ItemStack.matches(second.assemble(input), result)) {
              problems.add(holder.id().identifier() + " -> " + result + " / " + other.id().identifier() + " -> " + second.assemble(input));
            }
          }
        } catch (RuntimeException e) {
          problems.add(holder.id().identifier() + " " + e);
        }
      }
      say("recetas de mesa revisadas " + count + ", se pisan " + problems.size());
      problems.stream().limit(25).forEach(problem -> say("receta " + problem));
    });
  }

  /** Presses each key added by a mod, with nothing special and with our leggings and helmet, and tells what it opens */
  private void pressKeys() {
    command("gamemode survival @a");
    command("clear @a");
    context.waitTicks(10);
    List<InputConstants.Key> keys = context.computeOnClient(client -> Arrays.stream(client.options.keyMappings)
      .filter(key -> !key.isUnbound() && !key.getCategory().id().getNamespace().equals("minecraft") && !key.getName().startsWith("key.debug."))
      .map(key -> InputConstants.getKey(key.saveString())).filter(key -> key.getType() == InputConstants.Type.KEYBOARD).distinct().toList());
    for (boolean dressed : new boolean[]{false, true}) {
      if (dressed) {
        withPlayer(player -> {
          player.setItemSlot(EquipmentSlot.LEGS, ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.LEGGINGS), -1, null, "iron", "leather"), "tool_belt", new ItemStack(Items.DIAMOND_PICKAXE)));
          player.setItemSlot(EquipmentSlot.HEAD, ClientTests.with(ClientTests.tool(TinkerTools.travelersGear.get(ArmorType.HELMET), -1, null, "iron", "leather"), "zoom"));
        });
        context.waitTicks(10);
      }
      for (InputConstants.Key key : keys) {
        String held = inventory(0).toString();
        context.getInput().pressKey(key);
        context.waitTicks(8);
        String screen = screen(), now = inventory(0).toString();
        if (!screen.equals("none") || !held.equals(now)) {
          say("tocar " + key.getDisplayName().getString() + (dressed ? " con ropa de Tinkers" : "") + ": abre " + screen + (held.equals(now) ? "" : ", mano " + held + " -> " + now));
        }
        context.setScreen(() -> null);
        withPlayer(player -> player.closeContainer());
        context.waitTicks(3);
      }
    }
  }

  /** Keys while riding a siege engine from Ancient Warfare, found by name as it is not in our classpath */
  private void siege() {
    if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("ancientwarfare")) return;
    command("summon ancientwarfare:vehicle %d %d %d".formatted(origin.getX() + 3, origin.getY(), origin.getZ() + 3));
    context.waitTicks(5);
    game.getServer().runOnServer(server -> {
      try {
        var vehicle = siege(server);
        var ammo = (net.minecraft.world.Container) vehicle.getClass().getMethod("ammoItems").invoke(vehicle);
        ammo.setItem(0, new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("ancientwarfare:ammo_stone_shot_10")), 20));
        ammo.setItem(1, new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("ancientwarfare:ammo_explosive_shot_10")), 7));
        server.getPlayerList().getPlayers().getFirst().startRiding(vehicle, true, true);
      } catch (ReflectiveOperationException e) {
        throw new AssertionError(e);
      }
    });
    context.waitTicks(20);
    for (int key : new int[]{InputConstants.KEY_H, InputConstants.KEY_B, InputConstants.KEY_M, InputConstants.KEY_V, InputConstants.KEY_Z, InputConstants.KEY_I}) {
      String before = selected();
      context.getInput().pressKey(key);
      context.waitTicks(10);
      say("montado, tecla " + (char) ('A' + key - InputConstants.KEY_A) + ": abre " + screen() + ", municion " + before + " -> " + selected());
      context.setScreen(() -> null);
      withPlayer(player -> player.closeContainer());
      context.waitTicks(3);
    }
    withPlayer(player -> player.stopRiding());
    command("kill @e[type=!player]");
    context.waitTicks(10);
  }

  private static net.minecraft.world.entity.Entity siege(MinecraftServer server) {
    for (var entity : server.overworld().getAllEntities()) {
      if (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals("ancientwarfare:vehicle")) return entity;
    }
    throw new AssertionError("No vehicle");
  }

  private String selected() {
    return game.getServer().computeOnServer(server -> {
      try {
        var vehicle = siege(server);
        Object ammo = vehicle.getClass().getMethod("selectedAmmo").invoke(vehicle);
        return ammo == null ? "none" : String.valueOf(ammo.getClass().getMethod("name").invoke(ammo));
      } catch (ReflectiveOperationException e) {
        throw new AssertionError(e);
      }
    });
  }

  private static List<Block> blocks() {
    return BuiltInRegistries.BLOCK.stream().filter(block -> !GAME.contains(BuiltInRegistries.BLOCK.getKey(block).getNamespace()) && block instanceof EntityBlock).toList();
  }

  /** Places every block with contents and fills the inventory with things from each mod */
  private void world() {
    command("gamemode creative @a");
    command("clear @a");
    command("forceload add %d %d %d %d".formatted(origin.getX(), origin.getZ(), origin.getX() + 90, origin.getZ() + 90));
    context.waitTicks(20);
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      int i = 0;
      for (Block block : blocks()) {
        try {
          level.setBlock(pos(i), block.defaultBlockState(), 2);
        } catch (RuntimeException e) {
          say("bloque " + BuiltInRegistries.BLOCK.getKey(block) + " " + e);
        }
        i++;
      }
      var inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
      Map<String, List<Item>> items = new LinkedHashMap<>();
      BuiltInRegistries.ITEM.forEach(item -> {
        String mod = BuiltInRegistries.ITEM.getKey(item).getNamespace();
        if (!GAME.contains(mod)) items.computeIfAbsent(mod, k -> new ArrayList<>()).add(item);
      });
      say("objetos " + items.entrySet().stream().map(entry -> entry.getKey() + " " + entry.getValue().size()).toList() + ", bloques con contenido " + i);
      int slot = 0;
      for (List<Item> list : items.values()) {
        for (int j = 0; j < 36 / items.size(); j++) inventory.setItem(slot++, new ItemStack(list.get(list.size() * j / (36 / items.size()))));
      }
    });
    context.waitTicks(100);
    command("tp @a %d %d %d -45 35".formatted(origin.getX(), origin.getY() + 8, origin.getZ()));
    context.waitTicks(60);
    shot("juntos_bloques");
  }

  private BlockPos pos(int i) {
    return origin.offset(4 + (i % 16) * 5, 0, 4 + (i / 16) * 5);
  }

  private String state(MinecraftServer server) {
    ServerLevel level = server.overworld();
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < blocks().size(); i++) {
      BlockState state = level.getBlockState(pos(i));
      var be = level.getBlockEntity(pos(i));
      text.append(i).append(' ').append(state).append(' ').append(be == null ? "none" : BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType())).append('\n');
    }
    var inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
    for (int i = 0; i < 36; i++) text.append("slot ").append(i).append(' ').append(inventory.getItem(i)).append('\n');
    return text.toString();
  }
}
