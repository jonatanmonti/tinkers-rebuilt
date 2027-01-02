package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.recipe.helper.TagPreference;

/** Command showing which value of a tag is used for the recipes that produce a tag */
public class TagPreferenceCommand {
  private static final DynamicCommandExceptionType NOT_FOUND = new DynamicCommandExceptionType(name -> Component.translatable("command.mantle.registry.not_found", String.valueOf(name)));

  private TagPreferenceCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_EDIT_SPAWN).then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("name").executes(TagPreferenceCommand::run)));
  }

  private static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    TagSource<?> source = TagSourceArgument.get(context);
    // needs a registry for the names
    if (source instanceof RegistryTagSource<?> registry) {
      return run(context, registry.registry());
    }
    throw NOT_FOUND.create(source.key().identifier());
  }

  private static <T> int run(CommandContext<CommandSourceStack> context, Registry<T> registry) {
    Identifier name = IdentifierArgument.getId(context, "name");
    String type = registry.key().identifier().toString();
    T preference = TagPreference.getPreference(TagKey.create(registry.key(), name)).orElse(null);
    if (preference == null) {
      context.getSource().sendSuccess(() -> Component.translatable("command.mantle.tag_preference.empty_tag", type, name.toString()), true);
      return 0;
    }
    context.getSource().sendSuccess(() -> Component.translatable("command.mantle.tag_preference.preference", type, name.toString(), String.valueOf(registry.getKey(preference))), true);
    return 1;
  }
}
