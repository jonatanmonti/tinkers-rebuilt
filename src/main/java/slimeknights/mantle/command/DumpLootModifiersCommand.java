package slimeknights.mantle.command;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.loot.LootDataManager;
import slimeknights.mantle.util.JsonHelper;

import java.nio.file.Path;
import java.util.List;

/** Command listing the loot modifiers in the datapacks. All the files in the folder are used, so there is no list to merge */
public class DumpLootModifiersCommand {
  private DumpLootModifiersCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_EDIT_SPAWN)
      .then(Commands.literal("save").executes(context -> run(context, true)))
      .then(Commands.literal("log").executes(context -> run(context, false)));
  }

  private static int run(CommandContext<CommandSourceStack> context, boolean saveFile) throws CommandSyntaxException {
    CommandSourceStack source = context.getSource();
    FileToIdConverter folder = FileToIdConverter.json(LootDataManager.MODIFIER_FOLDER);
    List<String> modifiers = folder.listMatchingResources(source.getServer().getResourceManager()).keySet().stream().map(folder::fileToId).map(Identifier::toString).sorted().toList();
    JsonArray entries = new JsonArray();
    modifiers.forEach(entries::add);
    JsonObject json = new JsonObject();
    json.add("entries", entries);
    if (saveFile) {
      Path output = GeneratePackHelper.getDumpPath(source.getServer()).resolve("mantle/global_loot_modifiers.json");
      if (!GeneratePackHelper.saveJson(json, output)) {
        throw GeneratePackHelper.FAILED_SAVE.create(output);
      }
      source.sendSuccess(() -> Component.translatable("command.mantle.dump_loot_modifiers.success_save", GeneratePackHelper.getOutputComponent(output)), true);
    } else {
      Mantle.logger.info("Dump of global loot modifiers:\n{}", JsonHelper.DEFAULT_GSON.toJson(json));
      source.sendSuccess(() -> Component.translatable("command.mantle.dump_loot_modifiers.success_log"), true);
    }
    return modifiers.size();
  }
}
