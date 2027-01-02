package slimeknights.mantle.command.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.arguments.IdentifierArgument;
import slimeknights.mantle.client.book.BookLoader;

/** Command making the books load again, to see the changes in the pages without reloading all the resources */
public class ClearBookCacheCommand {
  private ClearBookCacheCommand() {}

  /** Registers this sub command with the root command */
  static void register(LiteralArgumentBuilder<FabricClientCommandSource> subCommand) {
    subCommand
      .then(ClientCommands.argument("id", IdentifierArgument.id()).suggests(MantleClientCommand.REGISTERED_BOOKS).executes(context -> {
        BookCommand.getBook(context).reset();
        return 1;
      }))
      .executes(context -> {
        BookLoader.resetAllBooks();
        return BookLoader.getAllBooks().size();
      });
  }
}
