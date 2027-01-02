package slimeknights.mantle.command.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.IdentifierArgument;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.book.data.BookData;

import java.util.List;

/** Commands to open a book, and to save its pages as images or as a website */
public class BookCommand {
  private static final DynamicCommandExceptionType BOOK_NOT_FOUND = new DynamicCommandExceptionType(id -> Component.translatable("command.mantle.book_test.not_found", String.valueOf(id)));
  private static final int DEFAULT_SCALE = 2;

  private BookCommand() {}

  /** Registers this sub command with the root command */
  static void register(LiteralArgumentBuilder<FabricClientCommandSource> subCommand) {
    subCommand.requires(MantleClientCommand::isGameMaster)
      .then(ClientCommands.literal("open").then(id().executes(BookCommand::open)))
      .then(ClientCommands.literal("export_images")
        .then(domain()
          .then(ClientCommands.argument("scale", IntegerArgumentType.integer(1, 16)).executes(context -> export(context, getDomain(context), IntegerArgumentType.getInteger(context, "scale"), null)))
          .executes(context -> export(context, getDomain(context), DEFAULT_SCALE, null)))
        .then(id()
          .then(ClientCommands.argument("scale", IntegerArgumentType.integer(1, 16)).executes(context -> export(context, getId(context), IntegerArgumentType.getInteger(context, "scale"), null)))
          .executes(context -> export(context, getId(context), DEFAULT_SCALE, null))))
      .then(ClientCommands.literal("export_html")
        .then(domain()
          .then(ClientCommands.argument("version", StringArgumentType.word()).executes(context -> {
            String version = StringArgumentType.getString(context, "version");
            return export(context, getDomain(context), DEFAULT_SCALE, book -> book.getPath() + '_' + version);
          }))
          .executes(context -> export(context, getDomain(context), DEFAULT_SCALE, BookExportScreen::defaultKey)))
        .then(id()
          .then(ClientCommands.argument("book_key", StringArgumentType.word()).executes(context -> {
            String key = StringArgumentType.getString(context, "book_key");
            return export(context, getId(context), DEFAULT_SCALE, book -> key);
          }))
          .executes(context -> export(context, getId(context), DEFAULT_SCALE, BookExportScreen::defaultKey))));
  }


  /* Arguments */

  private static RequiredArgumentBuilder<FabricClientCommandSource,Identifier> id() {
    return ClientCommands.argument("id", IdentifierArgument.id()).suggests(MantleClientCommand.REGISTERED_BOOKS);
  }

  private static RequiredArgumentBuilder<FabricClientCommandSource,String> domain() {
    return ClientCommands.argument("domain", StringArgumentType.word()).suggests(MantleClientCommand.REGISTERED_BOOK_DOMAINS);
  }

  /** Gets the book in the arguments */
  static BookData getBook(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
    Identifier id = context.getArgument("id", Identifier.class);
    BookData book = BookLoader.getBook(id);
    if (book == null) {
      throw BOOK_NOT_FOUND.create(id);
    }
    return book;
  }

  private static List<Identifier> getId(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
    getBook(context);
    return List.of(context.getArgument("id", Identifier.class));
  }

  private static List<Identifier> getDomain(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
    String domain = StringArgumentType.getString(context, "domain");
    List<Identifier> books = BookLoader.getAllBooks().stream().filter(book -> domain.equals(book.getNamespace())).sorted().toList();
    if (books.isEmpty()) {
      throw BOOK_NOT_FOUND.create(domain);
    }
    return books;
  }


  /* Commands */

  private static int open(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
    BookData book = getBook(context);
    // the chat closes after the command
    Minecraft minecraft = context.getSource().getClient();
    minecraft.schedule(() -> book.openGui(Component.literal("Book"), "", null, null));
    return 1;
  }

  private static int export(CommandContext<FabricClientCommandSource> context, List<Identifier> books, int scale, BookExportScreen.KeyProvider key) {
    Minecraft minecraft = context.getSource().getClient();
    minecraft.schedule(() -> minecraft.gui.setScreen(new BookExportScreen(books, scale, key)));
    return books.size();
  }
}
