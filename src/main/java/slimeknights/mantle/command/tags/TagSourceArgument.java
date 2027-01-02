package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.command.MantleCommand.Suggested;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/** Arguments for the commands that work with tags. The first is the registry, which decides what is valid for the rest */
public class TagSourceArgument {
  private static final DynamicCommandExceptionType NOT_FOUND = new DynamicCommandExceptionType(name -> Component.translatable("command.mantle.tag_source.not_found", String.valueOf(name)));
  private static final SimpleCommandExceptionType ERROR_INVALID = new SimpleCommandExceptionType(Component.translatable("argument.id.invalid"));
  private static final String TYPE = "type";
  private static final Map<Identifier,TagSource<?>> CUSTOM = new HashMap<>();

  private TagSourceArgument() {}

  /** Adds a source which is not a registry */
  public static void registerCustom(TagSource<?> source) {
    if (CUSTOM.putIfAbsent(source.key().identifier(), source) != null) {
      throw new IllegalArgumentException("Duplicate custom tag source: " + source.key());
    }
  }

  /** Gets all sources */
  public static Stream<TagSource<?>> allSources(RegistryAccess access) {
    return Stream.concat(access.registries().map(entry -> new RegistryTagSource<>(entry.value())), CUSTOM.values().stream());
  }


  /* Argument creation */

  /** Argument for the source */
  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> argument() {
    return Commands.argument(TYPE, IdentifierArgument.id())
      .suggests(MantleCommand.suggestions((server, context) -> allSources(server.registryAccess()).map(source -> new Suggested(source.key().identifier()))));
  }

  /** Argument for a tag in the source */
  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> tagArgument(String name) {
    return Commands.argument(name, IdentifierArgument.id()).suggests(MantleCommand.suggestions((server, context) -> tags(get(server.registryAccess(), context), "")));
  }

  /** Argument for a value in the source */
  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> valueArgument(String name) {
    return Commands.argument(name, IdentifierArgument.id()).suggests(MantleCommand.suggestions((server, context) -> get(server.registryAccess(), context).valueKeys().map(Suggested::new)));
  }

  /** Argument for either a value or a tag starting with #. Must be the last one */
  public static RequiredArgumentBuilder<CommandSourceStack,String> entryArgument(String name) {
    return Commands.argument(name, StringArgumentType.greedyString()).suggests(MantleCommand.suggestions((server, context) -> {
      TagSource<?> source = get(server.registryAccess(), context);
      return Stream.concat(source.valueKeys().map(Suggested::new), tags(source, "#"));
    }));
  }

  private static <T> Stream<Suggested> tags(TagSource<T> source, String prefix) {
    return source.tagKeys().map(tag -> new Suggested(prefix, tag.location()));
  }


  /* Argument fetching */

  /** Gets the source from the arguments */
  public static TagSource<?> get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    return get(context.getSource().getServer().registryAccess(), context);
  }

  private static TagSource<?> get(RegistryAccess access, CommandContext<?> context) throws CommandSyntaxException {
    Identifier id = context.getArgument(TYPE, Identifier.class);
    TagSource<?> custom = CUSTOM.get(id);
    if (custom != null) {
      return custom;
    }
    ResourceKey<Registry<Object>> key = ResourceKey.createRegistryKey(id);
    return new RegistryTagSource<>(access.lookup(key).orElseThrow(() -> NOT_FOUND.create(id)));
  }

  /** Gets a value or tag as an entry for a tag */
  public static TagEntry getEntry(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    String text = StringArgumentType.getString(context, name);
    boolean isTag = text.startsWith("#");
    Identifier id = Identifier.tryParse(isTag ? text.substring(1) : text);
    if (id == null) {
      throw ERROR_INVALID.create();
    }
    return isTag ? TagEntry.tag(id) : TagEntry.element(id);
  }
}
