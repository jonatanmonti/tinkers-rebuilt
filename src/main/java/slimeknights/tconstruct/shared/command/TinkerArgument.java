package slimeknights.tconstruct.shared.command;

import com.mojang.brigadier.Message;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.materials.MaterialTooltipCache;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.materials.stats.MaterialStatType;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ToolStatId;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.utils.Util;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Arguments for our commands. All of them are sent to the client as an ID or a text with suggestions from the server,
 * as only the server knows the contents of the datapacks.
 */
public class TinkerArgument {
  private TinkerArgument() {}

  private static final DynamicCommandExceptionType MODIFIER_NOT_FOUND = notFound("modifier");
  private static final DynamicCommandExceptionType HOOK_NOT_FOUND = notFound("modifier_hook");
  private static final DynamicCommandExceptionType MATERIAL_NOT_FOUND = notFound("material");
  private static final DynamicCommandExceptionType MATERIAL_STAT_NOT_FOUND = notFound("material_stat");
  private static final DynamicCommandExceptionType TOOL_STAT_NOT_FOUND = notFound("stat_type");
  private static final DynamicCommandExceptionType SLOT_TYPE_NOT_FOUND = notFound("slot_type");
  private static final Dynamic2CommandExceptionType WRONG_TYPE = new Dynamic2CommandExceptionType((name, clazz) -> TConstruct.makeTranslation("command", "stat_type.wrong_type", name, clazz));
  private static final SimpleCommandExceptionType ERROR_INVALID = new SimpleCommandExceptionType(Component.translatable("argument.id.invalid"));
  /** Name used for no slots in the slot type argument */
  private static final String SLOTLESS = "slotless";

  private static DynamicCommandExceptionType notFound(String name) {
    return new DynamicCommandExceptionType(value -> TConstruct.makeTranslation("command", name + ".not_found", String.valueOf(value)));
  }


  /* Helpers */

  /** Suggests the given resources, matching their path if no namespace is set and its ours */
  private static <T> CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, Stream<T> resources, Function<T,? extends Identifier> idGetter, Function<T,Component> tooltip) {
    String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
    boolean hasNamespace = remaining.indexOf(':') >= 0;
    resources.forEach(resource -> {
      Identifier id = idGetter.apply(resource);
      if (hasNamespace ? matches(remaining, id.toString())
          : matches(remaining, id.getNamespace()) || TConstruct.MOD_ID.equals(id.getNamespace()) && matches(remaining, id.getPath())) {
        builder.suggest(id.toString(), (Message)tooltip.apply(resource));
      }
    });
    return builder.buildFuture();
  }

  /** Creates suggestions which are asked to the server */
  public static SuggestionProvider<CommandSourceStack> suggestions(Function<SuggestionsBuilder,CompletableFuture<Suggestions>> provider) {
    return SuggestionProviders.serverOnly((server, context, builder) -> provider.apply(builder));
  }

  /** Checks if any word in the text starts with the input */
  private static boolean matches(String input, String text) {
    for (int i = 0; !text.startsWith(input, i); i++) {
      i = text.indexOf('_', i);
      if (i < 0) {
        return false;
      }
    }
    return true;
  }

  /** Gets an ID, which uses our namespace if none is set */
  private static Identifier getId(CommandContext<CommandSourceStack> context, String name) {
    Identifier id = IdentifierArgument.getId(context, name);
    // the game replaces no namespace with its own, where we have nothing
    return id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? TConstruct.getResource(id.getPath()) : id;
  }


  /* Modifiers */

  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> modifier(String name) {
    return Commands.argument(name, IdentifierArgument.id())
      .suggests(suggestions(builder -> suggest(builder, ModifierManager.INSTANCE.getAllValues(), Modifier::getId, Modifier::getDisplayName)));
  }

  public static Modifier getModifier(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    ModifierId id = new ModifierId(getId(context, name));
    if (!ModifierManager.INSTANCE.contains(id)) {
      throw MODIFIER_NOT_FOUND.create(id);
    }
    return ModifierManager.getValue(id);
  }

  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> modifierHook(String name) {
    return Commands.argument(name, IdentifierArgument.id())
      .suggests(suggestions(builder -> suggest(builder, ModifierHooks.LOADER.getKeys().stream(), id -> id, id -> Component.literal(id.toString()))));
  }

  public static ModuleHook<?> getModifierHook(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    Identifier id = getId(context, name);
    ModuleHook<?> hook = ModifierHooks.LOADER.getValue(id);
    if (hook == null) {
      throw HOOK_NOT_FOUND.create(id);
    }
    return hook;
  }


  /* Materials */

  /** Adds all the materials */
  public static CompletableFuture<Suggestions> suggestMaterials(SuggestionsBuilder builder) {
    return suggest(builder, MaterialRegistry.getInstance().getAllMaterials().stream().map(IMaterial::getIdentifier), id -> id, MaterialTooltipCache::getDisplayName);
  }

  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> material(String name) {
    return Commands.argument(name, IdentifierArgument.id()).suggests(suggestions(builder -> suggestMaterials(builder)));
  }

  public static IMaterial getMaterial(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    MaterialId id = new MaterialId(getId(context, name));
    IMaterial material = MaterialRegistry.getMaterial(id);
    if (material == IMaterial.UNKNOWN) {
      throw MATERIAL_NOT_FOUND.create(id);
    }
    return material;
  }

  /** Material with a variant. Uses characters not allowed in an ID, so it must be the last argument. */
  public static RequiredArgumentBuilder<CommandSourceStack,String> materialVariant(String name) {
    return Commands.argument(name, StringArgument.greedyString()).suggests(suggestions(builder -> suggestMaterials(builder)));
  }

  public static MaterialVariantId getMaterialVariant(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    String text = StringArgument.getString(context, name);
    MaterialVariantId material = MaterialVariantId.tryParse(text.indexOf(':') >= 0 ? text : TConstruct.MOD_ID + ':' + text);
    if (material == null) {
      throw ERROR_INVALID.create();
    }
    return material;
  }

  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> materialStats(String name) {
    return Commands.argument(name, IdentifierArgument.id())
      .suggests(suggestions(builder -> suggest(builder, MaterialRegistry.getInstance().getAllStatTypeIds().stream(), id -> id, id -> Component.translatable(Util.makeTranslationKey("stat", id)))));
  }

  public static MaterialStatType<?> getMaterialStats(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    MaterialStatsId id = new MaterialStatsId(getId(context, name));
    MaterialStatType<?> type = MaterialRegistry.getInstance().getStatType(id);
    if (type == null) {
      throw MATERIAL_STAT_NOT_FOUND.create(id);
    }
    return type;
  }


  /* Tool stats */

  /** Creates an argument for the stats of the given type */
  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> toolStat(String name, Class<?> filter) {
    return Commands.argument(name, IdentifierArgument.id())
      .suggests(suggestions(builder -> suggest(builder, ToolStats.getAllStats().stream().filter(filter::isInstance), IToolStat::getName, IToolStat::getPrefix)));
  }

  public static <T> T getToolStat(CommandContext<CommandSourceStack> context, String name, Class<T> filter) throws CommandSyntaxException {
    ToolStatId id = new ToolStatId(getId(context, name));
    IToolStat<?> stat = ToolStats.getToolStat(id);
    if (stat == null) {
      throw TOOL_STAT_NOT_FOUND.create(id);
    }
    if (!filter.isInstance(stat)) {
      throw WRONG_TYPE.create(id.toString(), filter.getSimpleName());
    }
    return filter.cast(stat);
  }


  /* Slots */

  /** Argument for a slot type. If slotless is allowed, it may be no slot. */
  public static RequiredArgumentBuilder<CommandSourceStack,String> slotType(String name, boolean allowSlotless) {
    return Commands.argument(name, StringArgument.word()).suggests(suggestions(builder -> {
      String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
      Stream<String> names = SlotType.getAllSlotTypes().stream().map(SlotType::getName);
      if (allowSlotless) {
        names = Stream.concat(names, Stream.of(SLOTLESS));
      }
      names.filter(slot -> matches(remaining, slot)).forEach(builder::suggest);
      return builder.buildFuture();
    }));
  }

  /** Gets a slot type, null for slotless */
  @Nullable
  public static SlotType getOptionalSlotType(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    return StringArgument.getString(context, name).equals(SLOTLESS) ? null : getSlotType(context, name);
  }

  public static SlotType getSlotType(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
    String text = StringArgument.getString(context, name);
    SlotType type = SlotType.getIfPresent(text);
    if (type == null) {
      throw SLOT_TYPE_NOT_FOUND.create(text);
    }
    return type;
  }
}
