package slimeknights.mantle.command.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.command.MantleCommand.Suggested;
import slimeknights.mantle.command.SourcesCommand;

import java.util.Map;
import java.util.TreeMap;

/** Command listing the resource packs that contain an asset */
public class ClientSourcesCommand {
  private static final Map<String,FileToIdConverter> FOLDERS = new TreeMap<>();

  private ClientSourcesCommand() {}

  /** Adds an argument for the given resource pack folder */
  public static void register(String argument, FileToIdConverter folder) {
    FOLDERS.put(argument, folder);
  }

  /** Registers this sub command with the root command */
  static void register(LiteralArgumentBuilder<FabricClientCommandSource> subCommand) {
    subCommand.then(ClientCommands.literal("path").then(ClientCommands.argument("path", IdentifierArgument.id())
      .executes(context -> SourcesCommand.run(context.getSource().getClient().getResourceManager(), context.getArgument("path", Identifier.class), context.getSource()::sendFeedback))));
    FOLDERS.forEach((argument, folder) -> subCommand.then(ClientCommands.literal(argument).then(ClientCommands.argument("id", IdentifierArgument.id())
      .suggests((context, builder) -> MantleCommand.suggest(folder.listMatchingResources(context.getSource().getClient().getResourceManager()).keySet().stream().map(folder::fileToId).map(Suggested::new), builder))
      .executes(context -> SourcesCommand.run(context.getSource().getClient().getResourceManager(), folder.idToFile(context.getArgument("id", Identifier.class)), context.getSource()::sendFeedback)))));
  }
}
