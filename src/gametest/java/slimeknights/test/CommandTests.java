package slimeknights.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.tconstruct.library.recipe.melting.MeltingRecipeLookup;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/** Types every developer command as the player does, checking the message and what it did */
class CommandTests {
  private final ClientGameTestContext context;
  private TestSingleplayerContext game;

  CommandTests(ClientGameTestContext context, TestSingleplayerContext game) {
    this.context = context;
    this.game = game;
  }

  private static final java.util.function.Supplier<net.minecraft.world.item.Item> SEARED = () -> BuiltInRegistries.ITEM.getValue(Identifier.parse("tconstruct:seared_brick"));

  /* Helpers */

  @SuppressWarnings("unchecked")
  private static List<GuiMessage> messages(Minecraft client) {
    try {
      Field field = ChatComponent.class.getDeclaredField("allMessages");
      field.setAccessible(true);
      return (List<GuiMessage>)field.get(client.gui.hud.getChat());
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Types the command and returns the first messages that appear */
  private String type(String command, int ticks) {
    context.runOnClient(client -> {
      client.gui.hud.getChat().clearMessages(false);
      client.player.connection.sendCommand(command);
    });
    for (int i = 0; i < ticks; i++) {
      context.waitTicks(1);
      if (context.computeOnClient(client -> !messages(client).isEmpty())) break;
    }
    context.waitTicks(2);
    return context.computeOnClient(client -> {
      List<String> text = new ArrayList<>();
      messages(client).reversed().forEach(message -> {
        text.add(message.content().getString());
        // the error is in the tooltip
        if (message.content().getString().contains("unexpected error")) EverythingTests.say("detalle " + message.content());
      });
      return String.join(" / ", text);
    });
  }

  /** Runs a command, checking that it has a text with all the parts */
  String check(String command, String... expected) {
    String text = type(command, 200);
    String error = text.isEmpty() ? "sin mensaje" : text.contains("command.mantle") || text.contains("command.tconstruct") ? "sin traducir: " + text : null;
    for (String part : expected) {
      if (error == null && !text.contains(part)) error = "falta '" + part + "' en: " + text;
    }
    EverythingTests.say("escrito /" + command + " -> " + (text.length() > 260 ? text.substring(0, 260) + "..." : text).replace('\n', ' '));
    EverythingTests.result("comando", command, error);
    return text;
  }

  private void effect(String name, String error) {
    EverythingTests.result("efecto de comando", name, error);
  }

  private void server(String name, Function<MinecraftServer,String> test) {
    effect(name, game.getServer().computeOnServer(server -> {
      try {
        return test.apply(server);
      } catch (Exception e) {
        return e.toString();
      }
    }));
  }

  private Path world() {
    return game.getServer().computeOnServer(server -> server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("SlimeKnightsGenerated").toAbsolutePath().normalize());
  }

  private static JsonObject json(Path path) {
    try {
      return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private void file(String name, Path path, Function<JsonObject,String> test) {
    String error;
    try {
      error = Files.exists(path) ? test.apply(json(path)) : "no existe " + path;
    } catch (Exception e) {
      error = e.toString();
    }
    effect(name, error);
  }

  private void hold(ItemStack stack) {
    game.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, stack));
    context.waitTicks(3);
  }

  private static boolean inTag(net.minecraft.world.item.Item item, String tag) {
    return item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, Identifier.parse(tag)));
  }

  private void reload() {
    context.runOnClient(client -> client.player.connection.sendCommand("reload"));
    context.waitTicks(40);
    game.getServer().runOnServer(server -> {});
    context.waitTicks(100);
  }

  static void delete(Path folder) {
    if (!Files.exists(folder)) return;
    try (Stream<Path> files = Files.walk(folder)) {
      files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static long count(Path folder, String extension) {
    if (!Files.exists(folder)) return 0;
    try (Stream<Path> files = Files.walk(folder)) {
      return files.filter(path -> path.toString().endsWith(extension)).count();
    } catch (IOException e) {
      return -1;
    }
  }


  /* Tests */

  static void run(ClientGameTestContext context) {
    TestSingleplayerContext game = context.worldBuilder().create();
    game.getServer().runCommand("gamemode creative @a");
    new CommandTests(context, game).run();
  }

  /** The world has to open again with everything that was made */
  private void reopen() {
    check("mantle tags add minecraft:item c:ingots minecraft:dirt", "minecraft:dirt");
    check("mantle remove recipes id minecraft:stick", "1 ");
    // used by the advancement for trimming armor
    String kept = check("mantle remove recipes id minecraft:bolt_armor_trim_smithing_template_smithing_trim", "Kept 1", "bolt_armor_trim");
    effect("receta que usa un logro", Files.exists(world().resolve("data/minecraft/recipe/bolt_armor_trim_smithing_template_smithing_trim.json")) ? "se quito igual: " + kept : null);
    check("mantle remove structure_set minecraft:villages", "minecraft:villages");
    check("tconstruct generate melting_recipes minecraft:crafting", "SlimeKnightsGenerated");
    check("tconstruct generate hidden_fluids_tag", "hidden_from_recipe_viewers");
    var save = game.getWorldSave();
    game.close();
    game = save.open();
    context.waitTicks(20);
    server("aldeas al volver a entrar", server -> {
      int size = server.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(Identifier.parse("minecraft:villages")).structures().size();
      return size == 0 ? null : "tiene " + size;
    });
    server("todo lo demas al volver a entrar", server -> hasRecipe(server, "minecraft:stick") ? "sigue el palo" : !inTag(Items.DIRT, "c:ingots") ? "falta la tierra" : !MeltingRecipeLookup.canMelt(Items.HOPPER_MINECART) ? "no se funde la vagoneta" : null);
  }

  void run() {
    Path gameFolder = context.computeOnClient(client -> client.gameDirectory.toPath().toAbsolutePath().normalize());
    Path dump = gameFolder.resolve("mantle_data_dump");
    delete(dump);
    delete(gameFolder.resolve("mantle_book"));
    delete(gameFolder.resolve("screenshots/mantle_book"));
    delete(gameFolder.resolve("resourcepacks/TinkersConstructGeneratedPartTextures"));

    // without permission
    game.getServer().runOnServer(server -> server.getPlayerList().deop(server.getPlayerList().getPlayers().getFirst().nameAndId()));
    context.waitTicks(10);
    boolean cheats = context.computeOnClient(client -> client.player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
    EverythingTests.say("sin op, el jugador igual puede usar comandos: " + cheats);
    game.getServer().runOnServer(server -> server.getPlayerList().op(server.getPlayerList().getPlayers().getFirst().nameAndId()));
    context.waitTicks(10);

    suggestions();
    tags(dump);
    held();
    targeted();
    lists(dump);
    hunger();
    sources();
    books(gameFolder);
    remove();
    generate(gameFolder);
    reopen();
    game.close();
    EverythingTests.finish();
  }

  /** Writes a command in the chat and checks what it offers */
  private void suggests(String text, String... expected) {
    context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.ChatScreen("/" + text.substring(0, text.length() - 1), false)));
    context.waitTicks(2);
    context.getInput().typeChars(text.substring(text.length() - 1));
    context.waitTicks(10);
    List<String> found = context.computeOnClient(client -> {
      try {
        Field box = net.minecraft.client.gui.screens.ChatScreen.class.getDeclaredField("commandSuggestions");
        box.setAccessible(true);
        Object suggestions = box.get(client.gui.screen());
        Field pending = suggestions.getClass().getDeclaredField("pendingSuggestions");
        pending.setAccessible(true);
        var future = (java.util.concurrent.CompletableFuture<?>)pending.get(suggestions);
        if (future == null || !future.isDone()) return List.of("sin respuesta");
        return ((com.mojang.brigadier.suggestion.Suggestions)future.join()).getList().stream().map(com.mojang.brigadier.suggestion.Suggestion::getText).toList();
      } catch (ReflectiveOperationException e) {
        return List.of(e.toString());
      }
    });
    String missing = null;
    for (String part : expected) if (!found.contains(part)) missing = "falta " + part + " en " + found.subList(0, Math.min(12, found.size()));
    EverythingTests.say("sugiere /" + text + " -> " + found.size() + " " + found.subList(0, Math.min(5, found.size())));
    EverythingTests.result("sugerencia", text, missing);
    context.takeScreenshot("sugerencia_" + text.replaceAll("[^a-z_]+", "_"));
    context.runOnClient(client -> client.gui.setScreen(null));
    context.waitTicks(1);
  }

  private void suggestions() {
    suggests("mantle ", "tags", "sources", "remove", "hunger", "harvest_tiers", "dump_loot_modifiers", "book", "clear_book_cache");
    suggests("mantle tags ", "view", "entries", "dump", "for", "preference", "add", "remove", "clear");
    suggests("mantle tags view tc", "tconstruct:materials", "tconstruct:modifiers");
    suggests("mantle tags view minecraft:item c:ing", "c:ingots", "c:ingots/iron");
    suggests("mantle tags add minecraft:item c:ingots #c:ing", "#c:ingots/iron");
    suggests("mantle tags add minecraft:item c:ingots iron_i", "minecraft:iron_ingot");
    suggests("mantle tags for id tconstruct:materials cob", "tconstruct:cobalt");
    suggests("mantle sources ", "data", "assets");
    suggests("mantle sources data recipe tconstruct:tables/pat", "tconstruct:tables/pattern");
    suggests("mantle sources assets items tconstruct:pick", "tconstruct:pickaxe");
    suggests("mantle remove recipes preset ", "tconstruct:vanilla_tools", "tconstruct:ingot_smelting");
    suggests("mantle remove recipes id sti", "minecraft:stick");
    suggests("mantle remove recipes result mel", "tconstruct:melting");
    suggests("mantle remove structure_set vil", "minecraft:villages");
    suggests("mantle book open ", "tconstruct:puny_smelting", "tconstruct:materials_and_you");
    suggests("mantle book export_images t", "tconstruct");
    suggests("tconstruct generate ", "part_textures", "melting_recipes", "hidden_fluids_tag");
    suggests("tconstruct generate part_textures all tcon", "tconstruct");
    suggests("tconstruct generate melting_recipes cra", "minecraft:crafting");
  }

  private void tags(Path dump) {
    check("mantle tags view minecraft:item c:ingots", "minecraft:item", "c:ingots", "tconstruct:cobalt_ingot", "minecraft:iron_ingot");
    check("mantle tags view item c:armors", "minecraft:iron_helmet");
    check("mantle tags view tconstruct:materials tconstruct:nether", "tconstruct:");
    check("mantle tags view tconstruct:modifiers tconstruct:gems", "tconstruct:diamond");
    check("mantle tags view minecraft:nada c:ingots", "minecraft:nada");
    check("mantle tags view minecraft:item c:nada", "c:nada");
    check("mantle tags nada", "nada");
    check("mantle tags entries log minecraft:item c:ingots", "c:ingots");
    check("mantle tags entries sources minecraft:item c:ingots", "c:ingots");
    check("mantle tags entries save minecraft:item c:ingots", "c:ingots");
    file("etiqueta guardada", dump.resolve("c/tags/item/ingots.json"), json -> json.getAsJsonArray("values").toString().contains("#c:ingots/cobalt") ? null : "tiene " + json);
    check("mantle tags entries save minecraft:item c:nada", "c:nada");
    check("mantle tags dump minecraft:block", "minecraft:block");
    long blocks = count(dump.resolve("minecraft/tags/block"), ".json");
    effect("etiquetas de bloques guardadas", blocks > 100 ? null : "solo " + blocks);
    check("mantle tags dump", "mantle_data_dump");
    long all = count(dump, ".json"), modifiers = count(dump.resolve("tconstruct/tinkering/tags/modifiers"), ".json");
    EverythingTests.say("etiquetas guardadas " + all + ", de mejoras " + modifiers);
    effect("todas las etiquetas guardadas", all > blocks + 200 && modifiers > 10 ? null : all + " y " + modifiers + " de mejoras");
    check("mantle tags for id minecraft:item minecraft:iron_ingot", "c:ingots/iron");
    check("mantle tags for id tconstruct:modifiers tconstruct:diamond", "tconstruct:gems");
    check("mantle tags for id tconstruct:materials tconstruct:iron", "tconstruct:");
    check("mantle tags for id minecraft:item minecraft:nada", "minecraft:nada");
    check("mantle tags preference minecraft:item c:ingots/iron", "minecraft:iron_ingot");
    check("mantle tags preference minecraft:item c:nada", "c:nada");
    check("mantle tags preference tconstruct:materials c:nada", "tconstruct:materials");

    // changes
    check("mantle tags add minecraft:item c:ingots minecraft:dirt", "minecraft:dirt", "c:ingots", "SlimeKnightsGenerated");
    check("mantle tags add minecraft:item c:ingots #minecraft:logs", "#minecraft:logs");
    check("mantle tags remove minecraft:item c:ingots tconstruct:seared_brick", "tconstruct:seared_brick");
    check("mantle tags add minecraft:item c:ingots Mal!", "");
    check("mantle tags clear minecraft:item minecraft:arrows", "minecraft:arrows");
    file("etiqueta cambiada", world().resolve("data/c/tags/item/ingots.json"), json -> json.getAsJsonArray("values").size() == 2 && json.has("fabric:remove") && !json.get("replace").getAsBoolean() ? null : "tiene " + json);
    boolean brick = inTag(SEARED.get(), "c:ingots");
    reload();
    server("etiqueta despues de recargar", server -> !brick ? "el ladrillo no estaba" : !inTag(Items.DIRT, "c:ingots") ? "falta la tierra" : !inTag(Items.OAK_LOG, "c:ingots") ? "faltan los troncos" : inTag(SEARED.get(), "c:ingots") ? "sigue el ladrillo" : !inTag(Items.IRON_INGOT, "c:ingots") ? "falta el hierro" : null);
    server("etiqueta vaciada", server -> inTag(Items.ARROW, "minecraft:arrows") ? "sigue la flecha" : null);
    // the opposite undoes it
    check("mantle tags remove minecraft:item c:ingots minecraft:dirt", "minecraft:dirt");
    check("mantle tags add minecraft:item c:ingots tconstruct:seared_brick", "tconstruct:seared_brick");
    reload();
    server("etiqueta deshecha", server -> inTag(Items.DIRT, "c:ingots") ? "sigue la tierra" : inTag(SEARED.get(), "c:ingots") ? null : "falta el ladrillo");
    delete(world().resolve("data"));
    reload();
  }

  private void held() {
    hold(ItemStack.EMPTY);
    check("mantle tags for held item", "minecraft:air");
    for (String type : List.of("block", "enchantment", "fluid", "entity", "potion")) check("mantle tags for held " + type, "");
    hold(new ItemStack(Items.IRON_INGOT));
    check("mantle tags for held item", "c:ingots/iron");
    hold(new ItemStack(Items.OAK_LOG));
    check("mantle tags for held block", "minecraft:oak_log", "minecraft:logs");
    hold(game.getServer().computeOnServer(server -> {
      ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
      sword.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS), 2);
      return sword;
    }));
    check("mantle tags for held enchantment", "minecraft:sharpness", "minecraft:exclusive_set/damage");
    hold(new ItemStack(Items.WATER_BUCKET));
    check("mantle tags for held fluid", "minecraft:water");
    hold(new ItemStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.asItem()));
    check("mantle tags for held fluid", "tconstruct:molten_iron", "c:molten_iron");
    hold(new ItemStack(Items.SKELETON_SPAWN_EGG));
    check("mantle tags for held entity", "minecraft:skeleton", "minecraft:skeletons");
    hold(net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.SWIFTNESS));
    check("mantle tags for held potion", "minecraft:swiftness");
    hold(ItemStack.EMPTY);
  }

  /** Puts something in front of the player */
  private void front(java.util.function.BiConsumer<ServerPlayer,BlockPos> action) {
    game.getServer().runOnServer(server -> {
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      BlockPos pos = player.blockPosition().offset(0, 1, 2);
      for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, 0), pos.offset(1, 1, 1))) server.overworld().setBlockAndUpdate(near, Blocks.AIR.defaultBlockState());
      server.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(4), entity -> !(entity instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);
      action.accept(player, pos);
    });
    context.runOnClient(client -> {
      client.player.setYRot(0);
      client.player.setXRot(0);
    });
    context.waitTicks(6);
  }

  private void targeted() {
    front((player, pos) -> {});
    for (String type : List.of("block", "block_entity", "fluid", "entity")) check("mantle tags for targeted " + type, "");
    front((player, pos) -> player.level().setBlockAndUpdate(pos, Blocks.OAK_LOG.defaultBlockState()));
    check("mantle tags for targeted block", "minecraft:oak_log");
    front((player, pos) -> player.level().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState()));
    check("mantle tags for targeted block_entity", "minecraft:chest");
    front((player, pos) -> {
      player.level().setBlockAndUpdate(pos, slimeknights.tconstruct.smeltery.TinkerSmeltery.searedTank.get(slimeknights.tconstruct.smeltery.block.component.SearedTankBlock.TankType.FUEL_TANK).defaultBlockState());
      ((slimeknights.tconstruct.smeltery.block.entity.component.TankBlockEntity)player.level().getBlockEntity(pos)).getTank().fill(new slimeknights.mantle.platform.fluids.FluidStack(slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get(), 500), slimeknights.mantle.platform.fluids.IFluidHandler.FluidAction.EXECUTE);
    });
    check("mantle tags for targeted fluid", "tconstruct:molten_iron");
    front((player, pos) -> {
      var cow = EntityTypes.SKELETON.create(player.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
      cow.setNoAi(true);
      cow.setNoGravity(true);
      cow.setPos(pos.getX() + 0.5, pos.getY() - 1, pos.getZ() + 0.5);
      player.level().addFreshEntity(cow);
    });
    check("mantle tags for targeted entity", "minecraft:skeleton", "minecraft:skeletons");
    front((player, pos) -> {});
  }

  private void lists(Path dump) {
    check("mantle dump_loot_modifiers log", "");
    check("mantle dump_loot_modifiers save", "global_loot_modifiers.json");
    file("botines guardados", dump.resolve("mantle/global_loot_modifiers.json"), json -> json.getAsJsonArray("entries").size() > 5 ? null : "tiene " + json);
    check("mantle harvest_tiers list", "minecraft:netherite", "minecraft:copper", "minecraft:incorrect_for_iron_tool");
    check("mantle harvest_tiers log", "");
    check("mantle harvest_tiers save", "item_tier_ordering.json");
    file("niveles guardados", dump.resolve("mantle/item_tier_ordering.json"), json -> {
      String order = json.getAsJsonArray("order").toString();
      return order.indexOf("minecraft:wood") < order.indexOf("minecraft:iron") && order.indexOf("minecraft:iron") < order.indexOf("minecraft:diamond") ? null : order;
    });
  }

  private void food(String name, int food, float saturation) {
    server(name, server -> {
      var data = server.getPlayerList().getPlayers().getFirst().getFoodData();
      return data.getFoodLevel() == food && Math.abs(data.getSaturationLevel() - saturation) < 0.01 ? null : "quedo " + data.getFoodLevel() + " y " + data.getSaturationLevel();
    });
  }

  private void hunger() {
    check("mantle hunger set @s 10 4", "10");
    food("hambre puesta", 10, 4);
    check("mantle hunger add @s 4 0.5", "4");
    food("hambre sumada", 14, 8);
    check("mantle hunger subtract @s 3 0.5", "3");
    food("hambre restada", 11, 5);
    check("mantle hunger set @a 20", "20");
    food("hambre llena", 20, 20);
    check("mantle hunger set @s 21", "21");
    check("mantle hunger set @s", "");
  }

  private void sources() {
    check("mantle sources data recipe tconstruct:tables/pattern", "tconstruct:recipe/tables/pattern.json", "* tconstruct");
    check("mantle sources data loot_table minecraft:chests/simple_dungeon", "* vanilla");
    check("mantle sources data advancement minecraft:story/root", "* vanilla");
    check("mantle sources data path minecraft:tags/item/logs.json", "* vanilla");
    check("mantle sources data path minecraft:nada.json", "minecraft:nada.json");
    check("mantle sources assets blockstates minecraft:stone", "* vanilla");
    check("mantle sources assets items tconstruct:pickaxe", "* tconstruct");
    check("mantle sources assets item_models minecraft:stick", "* vanilla");
    check("mantle sources assets atlases minecraft:blocks", "* vanilla");
    check("mantle sources assets path tconstruct:lang/es_es.json", "* tconstruct");
    check("mantle sources assets path minecraft:nada.json", "minecraft:nada.json");
  }

  private void books(Path gameFolder) {
    for (Identifier book : BookLoader.getAllBooks().stream().sorted().toList()) {
      context.runOnClient(client -> client.player.connection.sendCommand("mantle book open " + book));
      context.waitTicks(10);
      EverythingTests.result("comando", "mantle book open " + book, context.computeOnClient(client -> client.gui.screen() instanceof BookScreen ? null : "pantalla " + client.gui.screen()));
      context.runOnClient(client -> client.gui.setScreen(null));
      context.waitTicks(2);
    }
    check("mantle book open tconstruct:nada", "tconstruct:nada");
    check("mantle book export_images nada", "nada");
    check("mantle clear_book_cache tconstruct:nada", "tconstruct:nada");
    int scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
    Path images = gameFolder.resolve("screenshots/mantle_book/tconstruct");
    // larger than the window, so it is made of pieces
    export("mantle book export_images tconstruct:materials_and_you 5", 4000);
    images("libro en partes", images.resolve("materials_and_you"), 5);
    try {
      Files.copy(images.resolve("materials_and_you/cover.png"), gameFolder.resolve("screenshots/tapa_en_partes.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      Files.copy(images.resolve("materials_and_you/page_3.png"), gameFolder.resolve("screenshots/pagina_en_partes.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      EverythingTests.say(e.toString());
    }
    delete(images);
    export("mantle book export_images tconstruct", 24000);
    for (Identifier book : BookLoader.getAllBooks()) {
      if (book.getNamespace().equals("tconstruct")) images("libro " + book.getPath(), images.resolve(book.getPath()), 2);
    }
    export("mantle book export_html tconstruct:puny_smelting", 8000);
    Path html = gameFolder.resolve("mantle_book/tconstruct/puny-smelting");
    long pages = count(html, ".html"), clean = count(images.resolve("puny_smelting"), ".png");
    EverythingTests.say("paginas web " + pages + ", imagenes " + clean);
    effect("libro en paginas web", pages > 10 && Files.exists(html.resolve("index.html")) && Files.exists(html.resolve("gallery.html")) && Files.exists(html.resolve("page-1.html")) ? null : "hay " + pages);
    effect("tamaño de la interfaz despues de exportar", context.computeOnClient(client -> client.getWindow().getGuiScale() == scale && client.gui.screen() == null ? null : client.getWindow().getGuiScale() + " en vez de " + scale));
    context.runOnClient(client -> client.player.connection.sendCommand("mantle clear_book_cache"));
    context.runOnClient(client -> client.player.connection.sendCommand("mantle clear_book_cache tconstruct:materials_and_you"));
    context.waitTicks(5);
    context.takeScreenshot("comandos_despues_de_exportar");
  }

  /** Runs a command which takes many frames, the message comes at the end */
  void export(String command, int ticks) {
    long start = System.currentTimeMillis();
    context.runOnClient(client -> {
      client.gui.hud.getChat().clearMessages(false);
      client.player.connection.sendCommand(command);
    });
    context.waitTicks(3);
    context.waitFor(client -> !messages(client).isEmpty(), ticks);
    context.waitTicks(3);
    String text = context.computeOnClient(client -> messages(client).getFirst().content().getString());
    EverythingTests.say("escrito /" + command + " (" + (System.currentTimeMillis() - start) + " ms) -> " + text);
    EverythingTests.result("comando", command, text.contains("mantle_book") ? null : text);
  }

  /** Checks the images of a book */
  private void images(String name, Path folder, int scale) {
    int pages = 0;
    String error = null;
    try (Stream<Path> files = Files.list(folder)) {
      for (Path path : files.toList()) {
        pages++;
        try (InputStream stream = Files.newInputStream(path); NativeImage image = NativeImage.read(stream)) {
          boolean cover = path.getFileName().toString().equals("cover.png");
          int width = BookScreen.PAGE_WIDTH_UNSCALED * scale * (cover ? 1 : 2);
          if (image.getWidth() != width || image.getHeight() != BookScreen.PAGE_HEIGHT_UNSCALED * scale) error = path.getFileName() + " mide " + image.getWidth() + "x" + image.getHeight();
          int clear = 0, solid = 0, half = 0;
          for (int x = 0; x < image.getWidth(); x++) for (int y = 0; y < image.getHeight(); y++) {
            int alpha = image.getPixel(x, y) >>> 24;
            if (alpha == 0) clear++; else if (alpha == 255) solid++; else half++;
          }
          int total = image.getWidth() * image.getHeight();
          // the borders are transparent and the paper is not
          if (solid < total * 0.6 || clear == 0 || half > total * 0.05) error = path.getFileName() + " tiene " + solid * 100 / total + "% solido, " + clear * 100 / total + "% transparente y " + half * 100 / total + "% a medias";
        }
      }
    } catch (IOException e) {
      error = e.toString();
    }
    EverythingTests.say("imagenes de " + name + ": " + pages);
    effect("imagenes de " + name, error != null ? error : pages > 2 ? null : "solo " + pages);
  }

  private static boolean hasRecipe(MinecraftServer server, String id) {
    return server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).isPresent();
  }

  private void remove() {
    check("mantle remove recipes id minecraft:stick", "1 ");
    check("mantle remove recipes id minecraft:nada", "minecraft:nada");
    check("mantle remove recipes result minecraft:crafting minecraft:chest", "SlimeKnightsGenerated");
    check("mantle remove recipes result minecraft:crafting #minecraft:beds minecraft:red_wool", "SlimeKnightsGenerated");
    check("mantle remove recipes input minecraft:smelting minecraft:sand", "SlimeKnightsGenerated");
    check("mantle remove recipes result tconstruct:melting minecraft:nada", "minecraft:nada");
    check("mantle remove recipes input tconstruct:melting minecraft:gold_block", "SlimeKnightsGenerated");
    check("mantle remove recipes input minecraft:nada minecraft:sand", "minecraft:nada");
    check("mantle remove recipes preset tconstruct:nada", "tconstruct:nada");
    for (String preset : List.of("ingot_smelting", "netherite_smithing", "nugget_smelting", "vanilla_tools")) {
      String text = check("mantle remove recipes preset tconstruct:" + preset, "SlimeKnightsGenerated");
      effect("receta por ajuste " + preset, text.matches(".*[ :][1-9][0-9]* .*") && !text.contains(" 0 recipes") ? null : text);
    }
    check("mantle remove structure_set minecraft:villages", "minecraft:villages");
    check("mantle remove structure_set minecraft:nada", "minecraft:nada");
    file("aldeas vaciadas", world().resolve("data/minecraft/worldgen/structure_set/villages.json"), json -> json.getAsJsonArray("structures").isEmpty() && json.has("placement") ? null : "tiene " + json);
    String[] gone = {"minecraft:stick", "minecraft:chest", "minecraft:red_bed", "minecraft:glass", "minecraft:iron_ingot_from_smelting_raw_iron", "minecraft:netherite_pickaxe_smithing", "minecraft:iron_nugget_from_smelting", "minecraft:iron_pickaxe", "minecraft:iron_chestplate", "minecraft:shield", "minecraft:fishing_rod", "minecraft:bow"};
    String[] stay = {"minecraft:white_bed", "minecraft:crafting_table", "minecraft:brick", "tconstruct:tables/pattern", "minecraft:oak_planks", "minecraft:smooth_stone"};
    server("recetas antes de quitarlas", server -> {
      for (String id : gone) if (!hasRecipe(server, id)) return "no existe " + id;
      for (String id : stay) if (!hasRecipe(server, id)) return "no existe " + id;
      return null;
    });
    server("oro antes", server -> MeltingRecipeLookup.canMelt(Items.GOLD_BLOCK) ? null : "no se funde");
    reload();
    server("recetas quitadas", server -> {
      List<String> wrong = new ArrayList<>();
      for (String id : gone) if (hasRecipe(server, id)) wrong.add("sigue " + id);
      for (String id : stay) if (!hasRecipe(server, id)) wrong.add("falta " + id);
      return wrong.isEmpty() ? null : wrong.toString();
    });
    server("logro de la receta quitada", server -> server.getAdvancements().get(Identifier.parse("minecraft:recipes/decorations/chest")) == null ? null : "sigue");
    server("oro despues", server -> MeltingRecipeLookup.canMelt(Items.GOLD_BLOCK) ? "todavia se funde" : null);
    delete(world().resolve("data"));
    reload();
    server("recetas de vuelta", server -> hasRecipe(server, "minecraft:stick") && hasRecipe(server, "minecraft:shield") && MeltingRecipeLookup.canMelt(Items.GOLD_BLOCK) ? null : "no volvieron");
  }

  private void generate(Path gameFolder) {
    // recipes
    server("vagoneta antes", server -> MeltingRecipeLookup.canMelt(Items.HOPPER_MINECART) ? "ya se fundia" : null);
    check("tconstruct generate melting_recipes minecraft:crafting", "SlimeKnightsGenerated");
    check("tconstruct generate melting_recipes minecraft:nada", "minecraft:nada");
    Path recipes = world().resolve("data/tinkers_generated/recipe/melting");
    long made = count(recipes, ".json");
    EverythingTests.say("recetas de fundicion generadas " + made);
    effect("recetas de fundicion generadas", made > 10 ? null : "solo " + made);
    reload();
    server("recetas generadas cargadas", server -> {
      long loaded = server.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.id().identifier().getNamespace().equals("tinkers_generated")).count();
      return loaded == made ? null : loaded + " de " + made;
    });
    server("lo que da cada receta", server -> {
      server.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.id().identifier().getNamespace().equals("tinkers_generated")).limit(400).forEach(recipe -> {
        var melting = (slimeknights.tconstruct.library.recipe.melting.MeltingRecipe)recipe.value();
        EverythingTests.say("genera " + recipe.id().identifier().getPath() + " = " + melting.getOutputWithByproducts().stream().map(list -> list.getFirst().getAmount() + " " + BuiltInRegistries.FLUID.getKey(list.getFirst().getFluid())).toList() + " a " + melting.getTemperature());
      });
      return null;
    });
    delete(world().resolve("data"));

    // fluids
    String hidden = check("tconstruct generate hidden_fluids_tag", "hidden_from_recipe_viewers");
    EverythingTests.say("liquidos " + hidden);
    reload();
    server("liquidos ocultos", server -> {
      TagKey<net.minecraft.world.level.material.Fluid> tag = slimeknights.tconstruct.common.TinkerTags.Fluids.HIDDEN_IN_RECIPE_VIEWERS;
      boolean tin = slimeknights.tconstruct.fluids.TinkerFluids.moltenTin.get().builtInRegistryHolder().is(tag), iron = slimeknights.tconstruct.fluids.TinkerFluids.moltenIron.get().builtInRegistryHolder().is(tag);
      return tin && !iron ? null : "estaño " + tin + ", hierro " + iron;
    });
    delete(world().resolve("data"));
    reload();

    // textures
    Path pack = gameFolder.resolve("resourcepacks/TinkersConstructGeneratedPartTextures");
    check("tconstruct generate part_textures nada", "nada");
    textures("tconstruct generate part_textures missing");
    delete(pack);
    textures("tconstruct generate part_textures all tconstruct:cobalt");
    long cobalt = count(pack, ".png");
    effect("texturas de un material", cobalt > 10 ? null : "solo " + cobalt);
    delete(pack);
    textures("tconstruct generate part_textures all minecraft");
    textures("tconstruct generate part_textures all tconstruct");
    long all = count(pack, ".png");
    EverythingTests.say("texturas generadas " + all + ", animadas " + count(pack, ".mcmeta"));
    effect("texturas de todos", all > cobalt * 5 ? null : all + " y " + cobalt);
    effect("texturas iguales a las del mod", context.computeOnClient(client -> compare(client, pack.resolve("assets"))));
  }

  private void textures(String command) {
    context.runOnClient(client -> {
      client.gui.hud.getChat().clearMessages(false);
      client.player.connection.sendCommand(command);
    });
    context.waitFor(client -> messages(client).size() >= 2, 2400);
    String text = context.computeOnClient(client -> String.join(" / ", messages(client).reversed().stream().map(message -> message.content().getString()).toList()));
    EverythingTests.say("escrito /" + command + " -> " + text);
    EverythingTests.result("comando", command, text.contains("command.tconstruct") || text.contains("Failed") ? text : null);
  }

  /** Compares the generated textures with those in the mod, which the original authors made with the same generator */
  private static String compare(Minecraft client, Path assets) {
    Map<String,Integer> different = new TreeMap<>();
    int same = 0, missing = 0;
    try (Stream<Path> files = Files.walk(assets)) {
      for (Path path : files.filter(file -> file.toString().endsWith(".png")).toList()) {
        Path relative = assets.relativize(path);
        Identifier id = Identifier.fromNamespaceAndPath(relative.getName(0).toString(), relative.subpath(1, relative.getNameCount()).toString().replace('\\', '/'));
        var resource = client.getResourceManager().getResource(id);
        if (resource.isEmpty()) {
          missing++;
          continue;
        }
        try (InputStream first = Files.newInputStream(path); InputStream second = resource.get().open(); NativeImage a = NativeImage.read(first); NativeImage b = NativeImage.read(second)) {
          int max = a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight() ? 999 : 0;
          if (max == 0) for (int x = 0; x < a.getWidth(); x++) for (int y = 0; y < a.getHeight(); y++) {
            int p = a.getPixel(x, y), q = b.getPixel(x, y);
            if (p >>> 24 == 0 && q >>> 24 == 0) continue;
            for (int shift = 0; shift < 32; shift += 8) max = Math.max(max, Math.abs((p >> shift & 255) - (q >> shift & 255)));
          }
          if (max == 0) same++; else different.put(id.toString(), max);
        }
      }
    } catch (IOException e) {
      return e.toString();
    }
    EverythingTests.say("texturas iguales " + same + ", distintas " + different.size() + ", que el mod no trae " + missing);
    different.entrySet().stream().limit(60).forEach(entry -> EverythingTests.say("distinta " + entry));
    return same > 100 && different.size() * 20 < same ? null : same + " iguales y " + different.size() + " distintas";
  }
}
