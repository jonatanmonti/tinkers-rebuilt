package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.MinecraftServer;
import slimeknights.mantle.command.GeneratePackHelper;
import slimeknights.mantle.command.MantleCommand;

import java.nio.file.Path;

/** Command writing all the merged tags to a folder */
public class DumpAllTagsCommand {
  private DumpAllTagsCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_EDIT_SPAWN)
      .executes(DumpAllTagsCommand::runAll)
      .then(TagSourceArgument.argument().executes(DumpAllTagsCommand::runType));
  }

  private static int runAll(CommandContext<CommandSourceStack> context) {
    MinecraftServer server = context.getSource().getServer();
    int tags = TagSourceArgument.allSources(server.registryAccess()).mapToInt(source -> dump(server, source)).sum();
    context.getSource().sendSuccess(() -> Component.translatable("command.mantle.dump_all_tags.success", GeneratePackHelper.getOutputComponent(GeneratePackHelper.getDumpPath(server))), true);
    return tags;
  }

  private static int runType(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    MinecraftServer server = context.getSource().getServer();
    TagSource<?> source = TagSourceArgument.get(context);
    int tags = dump(server, source);
    context.getSource().sendSuccess(() -> Component.translatable("command.mantle.dump_all_tags.type_success", source.key().identifier().toString(), GeneratePackHelper.getOutputComponent(GeneratePackHelper.getDumpPath(server))), true);
    return tags;
  }

  /** Writes all the tags of a source, returning how many could be saved */
  private static int dump(MinecraftServer server, TagSource<?> source) {
    Path output = GeneratePackHelper.getDumpPath(server);
    return FileToIdConverter.json(source.folder()).listMatchingResourceStacks(server.getResourceManager()).entrySet().stream()
      .mapToInt(entry -> GeneratePackHelper.saveJson(TagData.merge(entry.getValue(), entry.getKey()).toJson(), output.resolve(entry.getKey().getNamespace()).resolve(entry.getKey().getPath())) ? 1 : 0).sum();
  }
}
