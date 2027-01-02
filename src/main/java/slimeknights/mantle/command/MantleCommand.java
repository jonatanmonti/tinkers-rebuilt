package slimeknights.mantle.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRules;
import slimeknights.mantle.command.tags.DumpAllTagsCommand;
import slimeknights.mantle.command.tags.ModifyTagCommand;
import slimeknights.mantle.command.tags.TagEntriesCommand;
import slimeknights.mantle.command.tags.TagPreferenceCommand;
import slimeknights.mantle.command.tags.TagsForCommand;
import slimeknights.mantle.command.tags.ViewTagCommand;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Root command for all commands in mantle */
public class MantleCommand {
  /** Permission level that allows a user to build in spawn protected areas */
  public static final PermissionProviderCheck<CommandSourceStack> PERMISSION_EDIT_SPAWN = Commands.hasPermission(CommandPermissionLevels.LEVEL_MODERATORS);
  /** Permission level that can run standard game commands, used by command blocks and functions */
  public static final PermissionProviderCheck<CommandSourceStack> PERMISSION_GAME_COMMANDS = Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);

  /** Same text as the vanilla help */
  private static final SimpleCommandExceptionType NO_PERMISSION = new SimpleCommandExceptionType(Component.translatable("commands.help.failed"));

  private MantleCommand() {}

  /** Registers all Mantle command related content */
  public static void init() {
    SourcesCommand.init();
    CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
      LiteralArgumentBuilder<CommandSourceStack> builder = Commands.literal("mantle");
      register(builder, "tags", b -> {
        register(b, "view", ViewTagCommand::register);
        register(b, "entries", TagEntriesCommand::register);
        register(b, "dump", DumpAllTagsCommand::register);
        register(b, "for", TagsForCommand::register);
        register(b, "preference", TagPreferenceCommand::register);
        ModifyTagCommand.register(b);
      });
      register(builder, "dump_loot_modifiers", DumpLootModifiersCommand::register);
      register(builder, "harvest_tiers", HarvestTiersCommand::register);
      register(builder, "remove", b -> {
        b.requires(PERMISSION_GAME_COMMANDS);
        register(b, "recipes", RemoveRecipesCommand::register);
        RemoveDataCommand.register(b);
      });
      // the sources of assets are a client command
      register(builder, "sources", b -> register(b, "data", SourcesCommand::register));
      register(builder, "hunger", HungerCommand::register);
      dispatcher.register(builder);
    });
  }

  /** Registers a sub command */
  private static void register(LiteralArgumentBuilder<CommandSourceStack> root, String name, Consumer<LiteralArgumentBuilder<CommandSourceStack>> consumer) {
    LiteralArgumentBuilder<CommandSourceStack> subCommand = Commands.literal(name);
    consumer.accept(subCommand);
    root.then(subCommand);
  }


  /* Helpers */

  /**
   * Makes a command work only if the source may see debug info: either its not reduced or they are an operator.
   * Checked when it runs, as the requirement of a command may only be a permission.
   */
  public static Command<CommandSourceStack> requiresDebugInfoOrOp(Command<CommandSourceStack> command) {
    return context -> {
      CommandSourceStack source = context.getSource();
      if (source.getLevel().getGameRules().get(GameRules.REDUCED_DEBUG_INFO) && !PERMISSION_GAME_COMMANDS.test(source)) {
        throw NO_PERMISSION.create();
      }
      return command.run(context);
    };
  }

  /** Suggestions computed by the server */
  public interface ServerSuggestions {
    Stream<Suggested> get(MinecraftServer server, CommandContext<?> context) throws CommandSyntaxException;
  }

  /** ID with a prefix used for tags */
  public record Suggested(String prefix, Identifier id) {
    public Suggested(Identifier id) {
      this("", id);
    }
  }

  /** Creates suggestions which are asked to the server, as only it knows the datapacks */
  public static SuggestionProvider<CommandSourceStack> suggestions(ServerSuggestions provider) {
    return SuggestionProviders.serverOnly((server, context, builder) -> suggest(provider.get(server, context), builder));
  }

  /** Adds all the matching IDs, following the rules of vanilla: without namespace both parts are searched */
  public static CompletableFuture<Suggestions> suggest(Stream<Suggested> ids, SuggestionsBuilder builder) {
    String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
    ids.forEach(suggested -> {
      if (remaining.startsWith(suggested.prefix) || suggested.prefix.startsWith(remaining)) {
        String text = remaining.length() <= suggested.prefix.length() ? "" : remaining.substring(suggested.prefix.length());
        Identifier id = suggested.id;
        if (text.indexOf(':') >= 0 ? matches(text, id.toString()) : matches(text, id.getNamespace()) || matches(text, id.getPath())) {
          builder.suggest(suggested.prefix + id);
        }
      }
    });
    return builder.buildFuture();
  }

  /** Checks if any word in the text starts with the input */
  private static boolean matches(String input, String text) {
    for (int i = 0; i <= text.length(); i++) {
      if ((i == 0 || "._/".indexOf(text.charAt(i - 1)) >= 0) && text.startsWith(input, i)) {
        return true;
      }
    }
    return false;
  }
}
