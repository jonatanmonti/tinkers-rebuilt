package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.command.GeneratePackHelper;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.util.JsonHelper;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Command writing the merged contents of a tag as they are in the datapacks, without expanding the nested tags */
public class TagEntriesCommand {
  private TagEntriesCommand() {}

  private enum Action { LOG, SAVE, SOURCES }

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_EDIT_SPAWN);
    for (Action action : Action.values()) {
      subCommand.then(Commands.literal(action.name().toLowerCase(Locale.ROOT))
        .then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("name").executes(context -> run(context, action)))));
    }
  }

  private static int run(CommandContext<CommandSourceStack> context, Action action) throws CommandSyntaxException {
    CommandSourceStack command = context.getSource();
    TagSource<?> source = TagSourceArgument.get(context);
    Identifier type = source.key().identifier();
    Identifier name = IdentifierArgument.getId(context, "name");
    Identifier path = name.withPath(source.folder() + '/' + name.getPath() + ".json");
    List<Resource> resources = command.getServer().getResourceManager().getResourceStack(path);
    // no files is only an error if the tag is unknown, as some mods add tags in other ways
    if (resources.isEmpty() && source.keysInTag(name) == null) {
      throw ViewTagCommand.TAG_NOT_FOUND.create(type, name);
    }
    TagData data = TagData.merge(resources, path);
    if (action == Action.SAVE) {
      Path output = GeneratePackHelper.getDumpPath(command.getServer()).resolve(path.getNamespace()).resolve(path.getPath());
      if (!GeneratePackHelper.saveJson(data.toJson(), output)) {
        throw GeneratePackHelper.FAILED_SAVE.create(output);
      }
      command.sendSuccess(() -> Component.translatable("command.mantle.dump_tag.success_log", type.toString(), name.toString(), GeneratePackHelper.getOutputComponent(output)), true);
    } else {
      if (action == Action.LOG) {
        Mantle.logger.info("Tag dump of {} tag '{}':\n{}", type, name, JsonHelper.DEFAULT_GSON.toJson(data.toJson()));
      } else {
        StringBuilder builder = new StringBuilder("Tag list dump of " + type + " tag " + name + " with sources:");
        for (TagData.Entry entry : data.entries()) {
          builder.append(entry.remove() ? "\n- '" : "\n+ '").append(entry.entry()).append("' from '").append(entry.source()).append('\'');
        }
        Mantle.logger.info(builder.toString());
      }
      command.sendSuccess(() -> Component.translatable("command.mantle.dump_tag.success", type.toString(), name.toString()), true);
    }
    return resources.size();
  }
}
