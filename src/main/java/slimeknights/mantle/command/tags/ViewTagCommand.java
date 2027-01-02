package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.command.MantleCommand;

import java.util.List;

/** Command listing the values in a tag */
public class ViewTagCommand {
  static final Dynamic2CommandExceptionType TAG_NOT_FOUND = new Dynamic2CommandExceptionType((type, name) -> Component.translatable("command.mantle.tag.not_found", String.valueOf(type), String.valueOf(name)));

  private ViewTagCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.then(TagSourceArgument.argument().then(TagSourceArgument.tagArgument("name").executes(MantleCommand.requiresDebugInfoOrOp(ViewTagCommand::run))));
  }

  private static int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    TagSource<?> source = TagSourceArgument.get(context);
    Identifier name = IdentifierArgument.getId(context, "name");
    List<Identifier> values = source.keysInTag(name);
    if (values == null) {
      throw TAG_NOT_FOUND.create(source.key().identifier(), name);
    }
    MutableComponent output = Component.translatable("command.mantle.view_tag.success", source.key().identifier().toString(), name.toString());
    if (values.isEmpty()) {
      output.append("\n* ").append(Component.translatable("command.mantle.tag.empty"));
    } else {
      values.forEach(value -> output.append("\n* " + value));
    }
    context.getSource().sendSuccess(() -> output, true);
    return values.size();
  }
}
