package slimeknights.mantle.command;

import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.core.Holder;
import net.minecraft.advancements.triggers.RecipeUnlockedTrigger;
import net.minecraft.advancements.triggers.RecipeCraftedTrigger;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.item.ItemPredicateArgument;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.command.MantleCommand.Suggested;
import slimeknights.mantle.data.loadable.Loadable;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.array.ArrayLoadable;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.data.predicate.item.ItemPredicate;
import slimeknights.mantle.recipe.ICommonRecipe;
import slimeknights.mantle.util.JsonHelper;

import javax.annotation.Nullable;
import java.util.stream.Collectors;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Command removing recipes from the current world, by ID, by the items or with a preset */
public class RemoveRecipesCommand {
  private static final DynamicCommandExceptionType PRESET_NOT_FOUND = new DynamicCommandExceptionType(id -> Component.translatable("command.mantle.remove_recipes.preset_not_found", String.valueOf(id)));
  private static final Dynamic2CommandExceptionType NOT_FOUND = new Dynamic2CommandExceptionType((type, name) -> Component.translatable("command.mantle.tags_for.not_found", String.valueOf(type), String.valueOf(name)));

  /** Loadable for the list of recipe types in the presets */
  public static final Loadable<List<RecipeType<?>>> RECIPE_TYPES = Loadables.RECIPE_TYPE.list(ArrayLoadable.COMPACT);
  /** Folder containing all preset JSONs */
  public static final FileToIdConverter PRESETS = FileToIdConverter.json("mantle/remove_recipes");

  private RemoveRecipesCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand, CommandBuildContext buildContext) {
    subCommand
      .then(Commands.literal("preset").then(Commands.argument("preset", IdentifierArgument.id())
        .suggests(MantleCommand.suggestions((server, context) -> PRESETS.listMatchingResources(server.getResourceManager()).keySet().stream().map(PRESETS::fileToId).map(Suggested::new)))
        .executes(RemoveRecipesCommand::runPreset)))
      .then(Commands.literal("result").then(recipeType()
        .then(Commands.argument("result", ItemPredicateArgument.itemPredicate(buildContext)).executes(context -> run(context, true, false))
          .then(Commands.argument("input", ItemPredicateArgument.itemPredicate(buildContext)).executes(context -> run(context, true, true))))))
      .then(Commands.literal("input").then(recipeType()
        .then(Commands.argument("input", ItemPredicateArgument.itemPredicate(buildContext)).executes(context -> run(context, false, true)))))
      .then(Commands.literal("id").then(Commands.argument("recipe", IdentifierArgument.id())
        .suggests(MantleCommand.suggestions((server, context) -> server.getRecipeManager().getRecipes().stream().map(recipe -> new Suggested(recipe.id().identifier()))))
        .executes(RemoveRecipesCommand::byId)));
  }


  /* Arguments */

  public static RequiredArgumentBuilder<CommandSourceStack,Identifier> recipeType() {
    return Commands.argument("recipe_type", IdentifierArgument.id()).suggests(MantleCommand.suggestions((server, context) -> BuiltInRegistries.RECIPE_TYPE.keySet().stream().map(Suggested::new)));
  }

  public static RecipeType<?> getRecipeType(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    Identifier id = IdentifierArgument.getId(context, "recipe_type");
    return BuiltInRegistries.RECIPE_TYPE.getOptional(id).orElseThrow(() -> NOT_FOUND.create(Registries.RECIPE_TYPE.identifier(), id));
  }

  /** Gets the items for an argument. It is the same argument as in /clear, so it allows tags and components */
  private static Predicate<ItemStack> getPredicate(CommandContext<CommandSourceStack> context, String name) {
    return ItemPredicateArgument.getItemPredicate(context, name);
  }


  /* Commands */

  /** Removes by the items in the arguments */
  private static int run(CommandContext<CommandSourceStack> context, boolean byResult, boolean byInput) throws CommandSyntaxException {
    long startTime = System.nanoTime();
    return remove(context, List.of(getRecipeType(context)), byResult ? getPredicate(context, "result") : null, byInput ? getPredicate(context, "input") : null, startTime);
  }

  /** Removes using a JSON from the datapacks */
  private static int runPreset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    long startTime = System.nanoTime();
    Identifier preset = IdentifierArgument.getId(context, "preset");
    Identifier location = PRESETS.idToFile(preset);
    Optional<Resource> resource = context.getSource().getServer().getResourceManager().getResource(location);
    if (resource.isPresent()) {
      JsonObject json = JsonHelper.getJson(resource.get(), location);
      if (json != null) {
        try {
          return remove(context, RECIPE_TYPES.getIfPresent(json, "recipe_type"), getPredicate(json, "result"), getPredicate(json, "input"), startTime);
        } catch (RuntimeException e) {
          Mantle.logger.error("Failed to parse preset {} from {} in pack '{}'", preset, location, resource.get().sourcePackId(), e);
        }
      }
    }
    throw PRESET_NOT_FOUND.create(preset);
  }

  /** Reads a predicate from the preset, null means it can be anything */
  @Nullable
  private static Predicate<ItemStack> getPredicate(JsonObject json, String key) {
    IJsonPredicate<Item> predicate = ItemPredicate.LOADER.getOrDefault(json, key);
    return predicate == ItemPredicate.ANY ? null : stack -> predicate.matches(stack.getItem());
  }

  /** Removes a single recipe */
  private static int byId(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    long startTime = System.nanoTime();
    ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, IdentifierArgument.getId(context, "recipe"));
    if (context.getSource().getServer().getRecipeManager().byKey(key).isEmpty()) {
      throw NOT_FOUND.create(Registries.RECIPE.identifier(), key.identifier());
    }
    return save(context, List.of(key), startTime);
  }


  /* Logic */

  /** Finds the recipes which match both predicates and removes them */
  private static int remove(CommandContext<CommandSourceStack> context, List<RecipeType<?>> types, @Nullable Predicate<ItemStack> result, @Nullable Predicate<ItemStack> input, long startTime) {
    CommandSourceStack source = context.getSource();
    ContextMap display = SlotDisplayContext.fromLevel(source.getLevel());
    List<ResourceKey<Recipe<?>>> recipes = new ArrayList<>();
    for (RecipeHolder<?> holder : source.getServer().getRecipeManager().getRecipes()) {
      Recipe<?> recipe = holder.value();
      if (types.contains(recipe.getType())
          && (result == null || results(recipe, source.getServer().registryAccess(), display).anyMatch(result))
          && (input == null || ingredients(recipe).stream().flatMap(Ingredient::items).map(ItemStack::new).anyMatch(input))) {
        recipes.add(holder.id());
      }
    }
    return save(context, recipes, startTime);
  }

  /** Gets the possible results of a recipe */
  public static Stream<ItemStack> results(Recipe<?> recipe, RegistryAccess access, ContextMap display) {
    if (recipe instanceof ICommonRecipe<?> common) {
      return Stream.of(common.getResultItem(access));
    }
    // the result depends on the ingredients, and what they show is any item that may be used
    if (recipe.isSpecial() || recipe instanceof SmithingTrimRecipe) {
      return Stream.empty();
    }
    return recipe.display().stream().flatMap(d -> d.result().resolveForStacks(display).stream());
  }

  /** Gets the ingredients of a recipe */
  public static List<Ingredient> ingredients(Recipe<?> recipe) {
    return recipe instanceof ICommonRecipe<?> common ? common.getIngredients() : recipe.placementInfo().ingredients();
  }

  /** Writes the files removing the recipes and the advancements that unlock them */
  private static int save(CommandContext<CommandSourceStack> context, List<ResourceKey<Recipe<?>>> found, long startTime) {
    MinecraftServer server = context.getSource().getServer();
    // the game fails to load if an advancement asks for a recipe that does not exist, those giving it are removed with it
    Set<ResourceKey<Recipe<?>>> removed = new HashSet<>(found);
    Set<ResourceKey<Recipe<?>>> used = server.getAdvancements().getAllAdvancements().stream()
      .filter(advancement -> advancement.value().rewards().recipes().stream().noneMatch(removed::contains))
      .flatMap(advancement -> advancement.value().criteria().values().stream()).flatMap(criterion -> switch (criterion.triggerInstance()) {
        case RecipeCraftedTrigger.TriggerInstance crafted -> crafted.recipes().stream();
        case RecipeUnlockedTrigger.TriggerInstance unlocked -> unlocked.recipes().stream();
        default -> Stream.<Holder<Recipe<?>>>empty();
      }).flatMap(holder -> holder.unwrapKey().stream()).filter(removed::contains).collect(Collectors.toSet());
    removed.removeAll(used);
    List<ResourceKey<Recipe<?>>> recipes = found.stream().filter(removed::contains).toList();
    if (!used.isEmpty()) {
      String names = used.stream().map(key -> key.identifier().toString()).sorted().collect(Collectors.joining(", "));
      context.getSource().sendSystemMessage(Component.translatable("command.mantle.remove_recipes.in_use", used.size(), names));
    }
    List<Identifier> advancements = server.getAdvancements().getAllAdvancements().stream()
      .filter(advancement -> advancement.value().rewards().recipes().stream().anyMatch(removed::contains))
      .map(AdvancementHolder::id).toList();

    Path pack = GeneratePackHelper.getDatapackPath(server);
    GeneratePackHelper.saveMcmeta(pack);
    int recipeSuccesses = save(pack, Registries.elementsDirPath(Registries.RECIPE), recipes.stream().map(ResourceKey::identifier).toList());
    int advancementSuccesses = save(pack, Registries.elementsDirPath(Registries.ADVANCEMENT), advancements);

    float time = (System.nanoTime() - startTime) / 1000000000f;
    context.getSource().sendSuccess(() -> Component.translatable("command.mantle.remove_recipes", recipeSuccesses, time, GeneratePackHelper.getOutputComponent(pack)), true);
    return recipeSuccesses + advancementSuccesses;
  }

  private static int save(Path pack, String folder, Collection<Identifier> ids) {
    return (int)ids.stream().filter(id -> GeneratePackHelper.saveConditionRemove(GeneratePackHelper.getDataPath(pack, folder, id))).count();
  }
}
