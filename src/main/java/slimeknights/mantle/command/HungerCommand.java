package slimeknights.mantle.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import lombok.RequiredArgsConstructor;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

import java.util.Collection;
import java.util.Locale;

/** Command to change the hunger of a player, useful for testing modifiers that depend on it */
public class HungerCommand {
  private HungerCommand() {}

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(MantleCommand.PERMISSION_GAME_COMMANDS);
    for (Operation operation : Operation.values()) {
      operation.register(subCommand);
    }
  }

  @RequiredArgsConstructor
  private enum Operation {
    SET(20) {
      @Override
      public void apply(FoodData food, int hunger, float saturation) {
        food.setFoodLevel(hunger);
        food.setSaturation(Math.min(hunger, saturation));
      }
    },
    ADD(1) {
      @Override
      public void apply(FoodData food, int hunger, float saturation) {
        food.eat(hunger, saturation);
      }
    },
    SUBTRACT(0) {
      @Override
      public void apply(FoodData food, int hunger, float saturation) {
        int foodLevel = Math.max(0, food.getFoodLevel() - hunger);
        food.setFoodLevel(foodLevel);
        food.setSaturation(Math.clamp(food.getSaturationLevel() - hunger * saturation * 2, 0f, foodLevel));
      }
    };

    private final String name = this.name().toLowerCase(Locale.ROOT);
    private final float defaultSaturation;

    /** Registers the operation with the command */
    public void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
      subCommand.then(Commands.literal(name)
        .then(Commands.argument("targets", EntityArgument.players())
          .then(Commands.argument("hunger", IntegerArgumentType.integer(0, 20))
            .executes(context -> run(context, defaultSaturation))
            .then(Commands.argument("saturation", FloatArgumentType.floatArg(0))
              .executes(context -> run(context, FloatArgumentType.getFloat(context, "saturation")))))));
    }

    /** Applies this operation to the food data */
    public abstract void apply(FoodData food, int hunger, float saturation);

    /** Runs the command */
    public int run(CommandContext<CommandSourceStack> context, float saturation) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
      int hunger = IntegerArgumentType.getInteger(context, "hunger");
      for (ServerPlayer player : players) {
        apply(player.getFoodData(), hunger, saturation);
      }
      if (players.size() == 1) {
        ServerPlayer player = players.iterator().next();
        context.getSource().sendSuccess(() -> Component.translatable("command.mantle.hunger." + name + ".single", player.getName(), hunger), true);
      } else {
        context.getSource().sendSuccess(() -> Component.translatable("command.mantle.hunger." + name + ".multiple", players.size(), hunger), true);
      }
      return players.size();
    }
  }
}
