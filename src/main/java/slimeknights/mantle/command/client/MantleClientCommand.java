package slimeknights.mantle.command.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.permissions.Permissions;
import slimeknights.mantle.mixin.CommandBoxAccessor;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.command.MantleCommand.Suggested;

/** Root command for all commands in mantle that run in the client */
public class MantleClientCommand {
  /** Suggestion provider that lists registered book ids */
  static final SuggestionProvider<FabricClientCommandSource> REGISTERED_BOOKS = (context, builder) -> MantleCommand.suggest(BookLoader.getAllBooks().stream().map(Suggested::new), builder);
  /** Suggestion provider that lists registered book domains */
  static final SuggestionProvider<FabricClientCommandSource> REGISTERED_BOOK_DOMAINS = (context, builder) -> {
    BookLoader.getAllBooks().stream().map(book -> book.getNamespace()).distinct().filter(domain -> domain.startsWith(builder.getRemaining())).forEach(builder::suggest);
    return builder.buildFuture();
  };

  private MantleClientCommand() {}

  /** Registers all Mantle client command related content */
  public static void init() {
    ClientSourcesCommand.register("atlases", FileToIdConverter.json("atlases"));
    ClientSourcesCommand.register("blockstates", FileToIdConverter.json("blockstates"));
    ClientSourcesCommand.register("item_models", FileToIdConverter.json("models/item"));
    ClientSourcesCommand.register("items", FileToIdConverter.json("items"));
    ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(create(true)));
    ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> addSuggestions(listener));
  }

  /** Creates the client side of the command */
  private static LiteralArgumentBuilder<FabricClientCommandSource> create(boolean server) {
    LiteralArgumentBuilder<FabricClientCommandSource> book = ClientCommands.literal("book");
    BookCommand.register(book);
    LiteralArgumentBuilder<FabricClientCommandSource> clear = ClientCommands.literal("clear_book_cache");
    ClearBookCacheCommand.register(clear);
    LiteralArgumentBuilder<FabricClientCommandSource> assets = ClientCommands.literal("assets");
    ClientSourcesCommand.register(assets);
    LiteralArgumentBuilder<FabricClientCommandSource> sources = ClientCommands.literal("sources").then(assets);
    LiteralArgumentBuilder<FabricClientCommandSource> mantle = ClientCommands.literal("mantle").then(book).then(clear);
    if (server) {
      sources.then(ClientCommands.argument("server", ServerCommand.INSTANCE));
      mantle.then(ClientCommands.argument("server", ServerCommand.INSTANCE));
    }
    return mantle.then(sources);
  }

  /** Offers our commands while writing. Fabric only does it for those whose first word is not in the server */
  @SuppressWarnings("unchecked")
  public static void addSuggestions(ClientPacketListener listener) {
    CommandDispatcher<FabricClientCommandSource> dispatcher = (CommandDispatcher<FabricClientCommandSource>)(CommandDispatcher<?>)((CommandBoxAccessor)listener.commandSuggestions()).mantle$getDispatcher();
    dispatcher.getRoot().addChild(create(false).build());
  }

  /** Checks for the same level as the server commands, as it was in the original */
  static boolean isGameMaster(FabricClientCommandSource source) {
    return source.getPlayer().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
  }

  /**
   * Argument that is never valid, for the commands which are in the server.
   * An unknown argument is shown to the player as an error without asking the server, but this type of error is not.
   */
  private enum ServerCommand implements ArgumentType<String> {
    INSTANCE;

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
      throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().createWithContext(reader, "server command");
    }
  }
}
