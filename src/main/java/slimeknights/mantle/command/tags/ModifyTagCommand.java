package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagEntry;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.command.GeneratePackHelper;
import slimeknights.mantle.command.MantleCommand;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Commands changing a tag through the generated datapack */
public class ModifyTagCommand {
  private static final Dynamic2CommandExceptionType ERROR_READING_TAG = new Dynamic2CommandExceptionType((type, name) -> Component.translatable("command.mantle.modify_tag.read_error", String.valueOf(type), String.valueOf(name)));
  private static final Dynamic2CommandExceptionType ERROR_WRITING_TAG = new Dynamic2CommandExceptionType((type, name) -> Component.translatable("command.mantle.modify_tag.write_error", String.valueOf(type), String.valueOf(name)));

  private ModifyTagCommand() {}

  /** Registers the sub commands with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
    for (boolean remove : new boolean[] {false, true}) {
      root.then(Commands.literal(remove ? "remove" : "add").requires(MantleCommand.PERMISSION_GAME_COMMANDS)
        .then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("tag").then(TagSourceArgument.entryArgument("entry").executes(context -> modify(context, remove))))));
    }
    root.then(Commands.literal("clear").requires(MantleCommand.PERMISSION_GAME_COMMANDS)
      .then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("tag").executes(ModifyTagCommand::clear))));
  }

  /** Saves the tag to the generated pack */
  private static void save(TagSource<?> source, Identifier tag, Path pack, TagData data) throws CommandSyntaxException {
    GeneratePackHelper.saveMcmeta(pack);
    if (!GeneratePackHelper.saveJson(data.toJson(), GeneratePackHelper.getDataPath(pack, source.folder(), tag))) {
      throw ERROR_WRITING_TAG.create(source.key().identifier(), tag);
    }
  }

  /** Makes the tag name copy the path of its file */
  private static Component tagComponent(TagSource<?> source, Identifier tag, Path pack) {
    return GeneratePackHelper.getPathComponent(Component.literal(tag.toString()), GeneratePackHelper.getDataPath(pack, source.folder(), tag));
  }

  private static int modify(CommandContext<CommandSourceStack> context, boolean remove) throws CommandSyntaxException {
    TagSource<?> source = TagSourceArgument.get(context);
    Identifier tag = IdentifierArgument.getId(context, "tag");
    TagEntry entry = TagSourceArgument.getEntry(context, "entry");
    Path pack = GeneratePackHelper.getDatapackPath(context.getSource().getServer());

    // only what this pack changes is read, the rest of the packs will be merged by the game
    TagData data = new TagData();
    Path path = GeneratePackHelper.getDataPath(pack, source.folder(), tag);
    if (Files.exists(path)) {
      try (Reader reader = Files.newBufferedReader(path)) {
        data.add(reader, "");
      } catch (Exception e) {
        Mantle.logger.error("Failed to load {} tag {} from {}", source.key().identifier(), tag, path, e);
        throw ERROR_READING_TAG.create(source.key().identifier(), tag);
      }
    }
    int changed = data.modify(entry, remove);
    if (changed > 0) {
      save(source, tag, pack, data);
    }
    context.getSource().sendSuccess(() -> Component.translatable("command.mantle.modify_tag.success." + (remove ? "remove" : "add"),
      entry.toString(), source.key().identifier().toString(), tagComponent(source, tag, pack), GeneratePackHelper.getOutputComponent(pack)), true);
    return changed;
  }

  private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    TagSource<?> source = TagSourceArgument.get(context);
    Identifier tag = IdentifierArgument.getId(context, "tag");
    Path pack = GeneratePackHelper.getDatapackPath(context.getSource().getServer());
    save(source, tag, pack, new TagData().clear());
    context.getSource().sendSuccess(() -> Component.translatable("command.mantle.modify_tag.success.clear", source.key().identifier().toString(), tagComponent(source, tag, pack), GeneratePackHelper.getOutputComponent(pack)), true);
    return 1;
  }
}
