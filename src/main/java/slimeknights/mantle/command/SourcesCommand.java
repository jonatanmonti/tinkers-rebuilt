package slimeknights.mantle.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import slimeknights.mantle.command.MantleCommand.Suggested;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** Command listing the packs that contain a resource, from the lowest to the highest priority */
public class SourcesCommand {
  private static final DynamicCommandExceptionType NOT_FOUND = new DynamicCommandExceptionType(id -> Component.translatable("command.mantle.sources.not_found", String.valueOf(id)));
  /** Datapack folders with their own argument */
  private static final Map<String,FileToIdConverter> FOLDERS = new TreeMap<>();

  private SourcesCommand() {}

  /** Adds the folders of the game */
  static void init() {
    for (var registry : List.of(Registries.LOOT_TABLE, Registries.RECIPE, Registries.ADVANCEMENT)) {
      String folder = Registries.elementsDirPath(registry);
      register(folder, FileToIdConverter.json(folder));
    }
  }

  /** Adds an argument for the given datapack folder */
  public static void register(String argument, FileToIdConverter folder) {
    FOLDERS.put(argument, folder);
  }

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_EDIT_SPAWN);
    subCommand.then(Commands.literal("path").then(Commands.argument("path", IdentifierArgument.id())
      .executes(context -> run(context.getSource().getServer().getResourceManager(), IdentifierArgument.getId(context, "path"), text -> context.getSource().sendSuccess(() -> text, true)))));
    FOLDERS.forEach((argument, folder) -> subCommand.then(Commands.literal(argument).then(Commands.argument("id", IdentifierArgument.id())
      .suggests(MantleCommand.suggestions((server, context) -> folder.listMatchingResources(server.getResourceManager()).keySet().stream().map(folder::fileToId).map(Suggested::new)))
      .executes(context -> run(context.getSource().getServer().getResourceManager(), folder.idToFile(IdentifierArgument.getId(context, "id")), text -> context.getSource().sendSuccess(() -> text, true))))));
  }

  /** Lists the packs with the given file. Used for both sides */
  public static int run(ResourceManager manager, Identifier path, Consumer<Component> output) throws CommandSyntaxException {
    List<String> packs = manager.getResourceStack(path).stream().map(Resource::sourcePackId).toList();
    if (packs.isEmpty()) {
      throw NOT_FOUND.create(path);
    }
    MutableComponent text = Component.translatable("command.mantle.sources.success", path.toString());
    for (String pack : packs) {
      text.append("\n* " + (pack.isEmpty() ? "<unnamed>" : pack));
    }
    output.accept(text);
    return packs.size();
  }
}
