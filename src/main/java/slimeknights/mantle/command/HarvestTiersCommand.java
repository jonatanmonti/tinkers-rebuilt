package slimeknights.mantle.command;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.platform.legacy.Tier;
import slimeknights.mantle.platform.legacy.TierSortingRegistry;
import slimeknights.mantle.util.JsonHelper;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Command listing the mining tiers in order, with the tag for the blocks they cannot mine */
public class HarvestTiersCommand {
  private HarvestTiersCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_EDIT_SPAWN)
      .then(Commands.literal("save").executes(context -> run(context, true)))
      .then(Commands.literal("log").executes(context -> run(context, false)))
      .then(Commands.literal("list").executes(HarvestTiersCommand::list));
  }

  /** Lists the tiers in chat */
  private static int list(CommandContext<CommandSourceStack> context) {
    List<Tier> tiers = TierSortingRegistry.getSortedTiers();
    MutableComponent output = Component.translatable("command.mantle.harvest_tiers.success_list");
    for (Tier tier : tiers) {
      Identifier tag = tier.getIncorrectBlocksForDrops().location();
      Component tagText = Component.literal(tag.toString()).withStyle(style -> style.withUnderlined(true)
        .withClickEvent(new ClickEvent.SuggestCommand("/mantle tags view " + Registries.BLOCK.identifier() + " " + tag)));
      output.append("\n* ").append(Component.translatable("command.mantle.harvest_tiers.tag", String.valueOf(TierSortingRegistry.getName(tier)), tagText));
    }
    context.getSource().sendSuccess(() -> output, true);
    return tiers.size();
  }

  /** Writes the tiers */
  private static int run(CommandContext<CommandSourceStack> context, boolean saveFile) throws CommandSyntaxException {
    CommandSourceStack source = context.getSource();
    List<Tier> tiers = TierSortingRegistry.getSortedTiers();
    JsonArray entries = new JsonArray();
    for (Tier tier : tiers) {
      entries.add(Objects.requireNonNull(TierSortingRegistry.getName(tier)).toString());
    }
    JsonObject json = new JsonObject();
    json.add("order", entries);
    if (saveFile) {
      Path output = GeneratePackHelper.getDumpPath(source.getServer()).resolve("mantle/item_tier_ordering.json");
      if (!GeneratePackHelper.saveJson(json, output)) {
        throw GeneratePackHelper.FAILED_SAVE.create(output);
      }
      source.sendSuccess(() -> Component.translatable("command.mantle.harvest_tiers.success_save", GeneratePackHelper.getOutputComponent(output)), true);
    } else {
      Mantle.logger.info("Dump of harvests tiers:\n{}", JsonHelper.DEFAULT_GSON.toJson(json));
      source.sendSuccess(() -> Component.translatable("command.mantle.harvest_tiers.success_log"), true);
    }
    return tiers.size();
  }
}
