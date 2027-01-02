package slimeknights.tconstruct.shared.command.subcommand;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.shared.command.TinkerArgument;
import slimeknights.tconstruct.shared.network.GeneratePartTexturesPacket;
import slimeknights.tconstruct.shared.network.GeneratePartTexturesPacket.Operation;

import java.util.Locale;

/** Command to generate tool textures using the palette logic. The textures are only in the client, so it does the work */
public class GeneratePartTexturesCommand {
  private static final Component SUCCESS = TConstruct.makeTranslation("command", "generate_part_textures.start");

  private GeneratePartTexturesCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    // needs a player, checked when it runs as the requirement may only be a permission
    // generate_part_textures all|missing [<mod_id>|<material>]
    for (Operation operation : Operation.values()) {
      subCommand.then(Commands.literal(operation.name().toLowerCase(Locale.ROOT))
        .executes(context -> run(context, operation, "", ""))
        .then(Commands.argument("mod_id", StringArgumentType.word())
          // also suggests the materials: with two requests at once to the server only the last is answered
          .suggests(TinkerArgument.suggestions(builder -> {
            FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata().getId()).filter(id -> id.startsWith(builder.getRemaining())).forEach(builder::suggest);
            return TinkerArgument.suggestMaterials(builder);
          }))
          .executes(context -> run(context, operation, StringArgumentType.getString(context, "mod_id"), "")))
        .then(Commands.argument("material", IdentifierArgument.id()).executes(context -> {
          MaterialId material = TinkerArgument.getMaterial(context, "material").getIdentifier();
          return run(context, operation, material.getNamespace(), material.getPath());
        })));
    }
  }

  /** Runs the command */
  private static int run(CommandContext<CommandSourceStack> context, Operation filter, String modId, String materialName) throws CommandSyntaxException {
    CommandSourceStack source = context.getSource();
    ServerPlayer player = source.getPlayerOrException();
    source.sendSuccess(() -> SUCCESS, true);
    TinkerNetwork.getInstance().sendTo(new GeneratePartTexturesPacket(filter, modId, materialName), player);
    return 1;
  }
}
