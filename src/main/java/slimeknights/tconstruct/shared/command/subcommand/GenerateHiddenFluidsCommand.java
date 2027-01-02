package slimeknights.tconstruct.shared.command.subcommand;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagEntry;
import slimeknights.mantle.command.GeneratePackHelper;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.command.tags.TagData;
import slimeknights.mantle.registration.object.FlowingFluidObject;
import slimeknights.tconstruct.common.TinkerTags.Fluids;
import slimeknights.tconstruct.smeltery.data.SmelteryCompat;

import java.nio.file.Path;

/** Command generating the relevant tag to hide fluids related to unused materials. */
public class GenerateHiddenFluidsCommand {
  private static final DynamicCommandExceptionType ERROR_WRITING_TAG = new DynamicCommandExceptionType(tag -> Component.translatable("command.mantle.modify_tag.write_error", "fluid", String.valueOf(tag)));

  private GenerateHiddenFluidsCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_GAME_COMMANDS).executes(GenerateHiddenFluidsCommand::run);
  }

  /** Runs the command */
  private static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    CommandSourceStack source = context.getSource();
    Path pack = GeneratePackHelper.getDatapackPath(source.getServer());
    GeneratePackHelper.saveMcmeta(pack);

    // hide the fluid of each metal that is not in the game
    TagData data = new TagData();
    for (SmelteryCompat compat : SmelteryCompat.values()) {
      if (!compat.isPresent()) {
        data.modify(compat.getFluid() instanceof FlowingFluidObject<?> flowing ? TagEntry.tag(flowing.getLocalTag().location()) : TagEntry.element(compat.getFluid().getId()), false);
      }
    }
    Identifier tag = Fluids.HIDDEN_IN_RECIPE_VIEWERS.location();
    Path path = GeneratePackHelper.getDataPath(pack, Registries.tagsDirPath(Registries.FLUID), tag);
    if (!GeneratePackHelper.saveJson(data.toJson(), path)) {
      throw ERROR_WRITING_TAG.create(tag);
    }

    int count = data.entries().size();
    source.sendSuccess(() -> Component.translatable("command.tconstruct.generate_hidden_fluids", count,
      GeneratePackHelper.getPathComponent(Component.literal(tag.toString()), path), GeneratePackHelper.getOutputComponent(pack)), true);
    return count;
  }
}
