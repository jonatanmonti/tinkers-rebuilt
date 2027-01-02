package slimeknights.mantle.command;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.command.MantleCommand.Suggested;
import slimeknights.mantle.util.JsonHelper;

import java.nio.file.Path;

/** Command removing world generation from the current world. Forge's biome modifiers do not exist here, so only the structures are left */
public class RemoveDataCommand {
  private static final Dynamic2CommandExceptionType NOT_FOUND = new Dynamic2CommandExceptionType((type, name) -> Component.translatable("command.mantle.tags_for.not_found", String.valueOf(type), String.valueOf(name)));

  private RemoveDataCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.then(Commands.literal("structure_set")
      .then(Commands.argument("id", IdentifierArgument.id())
        .suggests(MantleCommand.suggestions((server, context) -> server.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).keySet().stream().map(Suggested::new)))
        .executes(RemoveDataCommand::removeStructureSet)));
  }

  private static int removeStructureSet(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    long startTime = System.nanoTime();
    CommandSourceStack source = context.getSource();
    Identifier id = IdentifierArgument.getId(context, "id");
    // it may be used by name in other places such as superflat worlds, so it stays but with nothing inside
    String folder = Registries.elementsDirPath(Registries.STRUCTURE_SET);
    Identifier location = FileToIdConverter.json(folder).idToFile(id);
    JsonObject json = source.getServer().getResourceManager().getResource(location).map(resource -> JsonHelper.getJson(resource, location)).orElseThrow(() -> NOT_FOUND.create(Registries.STRUCTURE_SET.identifier(), id));
    json.add("structures", new JsonArray());
    Path pack = GeneratePackHelper.getDatapackPath(source.getServer());
    GeneratePackHelper.saveMcmeta(pack);
    if (!GeneratePackHelper.saveJson(json, GeneratePackHelper.getDataPath(pack, folder, id))) {
      throw GeneratePackHelper.FAILED_SAVE.create(id);
    }
    float time = (System.nanoTime() - startTime) / 1000000000f;
    source.sendSuccess(() -> Component.translatable("command.mantle.remove_data.structure.success", id.toString(), time, GeneratePackHelper.getOutputComponent(pack)), true);
    return 1;
  }
}
