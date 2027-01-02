package slimeknights.mantle.command.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.command.MantleCommand;
import slimeknights.mantle.platform.fluids.EmptyFluidHandler;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Command listing the tags of a value: by its ID, in the main hand or the one targeted */
public class TagsForCommand {
  private static final Dynamic2CommandExceptionType VALUE_NOT_FOUND = new Dynamic2CommandExceptionType((type, name) -> Component.translatable("command.mantle.tags_for.not_found", String.valueOf(type), String.valueOf(name)));

  private TagsForCommand() {}

  /** Logic for a target of the player */
  private interface Target {
    int run(CommandSourceStack source, ServerPlayer player);
  }

  /** Registers this sub command with the root command */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand
      .then(Commands.literal("id").then(TagSourceArgument.argument().then(TagSourceArgument.valueArgument("name").executes(MantleCommand.requiresDebugInfoOrOp(TagsForCommand::runForId)))))
      .then(Commands.literal("held")
        .then(target("item", (source, player) -> print(source, BuiltInRegistries.ITEM, player.getMainHandItem().getItem())))
        .then(target("block", TagsForCommand::heldBlock))
        .then(target("enchantment", TagsForCommand::heldEnchantments))
        .then(target("fluid", TagsForCommand::heldFluid))
        .then(target("entity", TagsForCommand::heldEntity))
        .then(target("potion", TagsForCommand::heldPotion)))
      .then(Commands.literal("targeted")
        .then(target("block", TagsForCommand::targetedBlock))
        .then(target("block_entity", TagsForCommand::targetedBlockEntity))
        .then(target("fluid", TagsForCommand::targetedFluid))
        .then(target("entity", TagsForCommand::targetedEntity)));
  }

  private static LiteralArgumentBuilder<CommandSourceStack> target(String name, Target target) {
    return Commands.literal(name).executes(MantleCommand.requiresDebugInfoOrOp(context -> target.run(context.getSource(), context.getSource().getPlayerOrException())));
  }


  /* Output */

  private static <T> int print(CommandSourceStack source, Registry<T> registry, T value) {
    Identifier key = registry.getKey(value);
    return print(source, registry.key().identifier(), key, registry.get(key).stream().flatMap(Holder::tags));
  }

  private static <T> int print(CommandSourceStack source, Identifier type, Identifier key, Stream<TagKey<T>> tagKeys) {
    MutableComponent output = Component.translatable("command.mantle.tags_for.success", type.toString(), key.toString());
    List<String> tags = tagKeys.map(tag -> tag.location().toString()).sorted().toList();
    if (tags.isEmpty()) {
      output.append("\n* ").append(Component.translatable("command.mantle.tags_for.no_tags"));
    } else {
      tags.forEach(tag -> output.append("\n* " + tag));
    }
    source.sendSuccess(() -> output, true);
    return tags.size();
  }

  /** Tells there is nothing to list */
  private static int nothing(CommandSourceStack source, String name) {
    source.sendSuccess(() -> Component.translatable("command.mantle.tags_for.no_" + name), true);
    return 0;
  }


  /* By ID */

  private static int runForId(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    return runForId(context, TagSourceArgument.get(context));
  }

  private static <T> int runForId(CommandContext<CommandSourceStack> context, TagSource<T> source) throws CommandSyntaxException {
    Identifier name = IdentifierArgument.getId(context, "name");
    Identifier type = source.key().identifier();
    Stream<TagKey<T>> tags = source.tagsFor(name);
    if (tags == null) {
      throw VALUE_NOT_FOUND.create(type, name);
    }
    return print(context.getSource(), type, name, tags);
  }


  /* Held item */

  private static int heldBlock(CommandSourceStack source, ServerPlayer player) {
    Block block = Block.byItem(player.getMainHandItem().getItem());
    return block == Blocks.AIR ? nothing(source, "held_block") : print(source, BuiltInRegistries.BLOCK, block);
  }

  private static int heldFluid(CommandSourceStack source, ServerPlayer player) {
    // the handler may change the stack
    IFluidHandler handler = player.getMainHandItem().copy().getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).map(h -> (IFluidHandler)h).orElse(EmptyFluidHandler.INSTANCE);
    return printFluid(source, handler, "held_fluid");
  }

  /** Prints the first fluid in the handler */
  private static int printFluid(CommandSourceStack source, IFluidHandler handler, String name) {
    FluidStack fluid = handler.getTanks() > 0 ? handler.getFluidInTank(0) : FluidStack.EMPTY;
    return fluid.isEmpty() ? nothing(source, name) : print(source, BuiltInRegistries.FLUID, fluid.getFluid());
  }

  private static int heldPotion(CommandSourceStack source, ServerPlayer player) {
    return player.getMainHandItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion()
      .map(potion -> print(source, BuiltInRegistries.POTION, potion.value())).orElseGet(() -> nothing(source, "held_potion"));
  }

  private static int heldEnchantments(CommandSourceStack source, ServerPlayer player) {
    // works for books too
    Set<Holder<Enchantment>> enchantments = EnchantmentHelper.getEnchantmentsForCrafting(player.getMainHandItem()).keySet();
    if (enchantments.isEmpty()) {
      return nothing(source, "held_enchantment");
    }
    Registry<Enchantment> registry = source.getServer().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
    return enchantments.stream().mapToInt(enchantment -> print(source, registry, enchantment.value())).sum();
  }

  private static int heldEntity(CommandSourceStack source, ServerPlayer player) {
    ItemStack stack = player.getMainHandItem();
    if (stack.getItem() instanceof SpawnEggItem) {
      for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
        if (SpawnEggItem.spawnsEntity(stack, type)) {
          return print(source, BuiltInRegistries.ENTITY_TYPE, type);
        }
      }
    }
    return nothing(source, "held_entity");
  }


  /* Targeted */

  /** Gets the block the player is looking at */
  private static BlockHitResult trace(ServerPlayer player, ClipContext.Fluid fluid) {
    Vec3 start = player.getEyePosition();
    return player.level().clip(new ClipContext(start, start.add(player.getLookAngle().scale(player.blockInteractionRange())), ClipContext.Block.OUTLINE, fluid, player));
  }

  private static int targetedBlock(CommandSourceStack source, ServerPlayer player) {
    BlockHitResult trace = trace(player, ClipContext.Fluid.NONE);
    return trace.getType() == HitResult.Type.BLOCK ? print(source, BuiltInRegistries.BLOCK, player.level().getBlockState(trace.getBlockPos()).getBlock()) : nothing(source, "targeted_block");
  }

  private static int targetedFluid(CommandSourceStack source, ServerPlayer player) {
    BlockHitResult trace = trace(player, ClipContext.Fluid.ANY);
    if (trace.getType() == HitResult.Type.BLOCK) {
      Level level = player.level();
      BlockPos pos = trace.getBlockPos();
      FluidState fluid = level.getFluidState(pos);
      if (!fluid.isEmpty()) {
        return print(source, BuiltInRegistries.FLUID, fluid.getType());
      }
      // not a fluid block, but it may contain one
      BlockEntity be = level.getBlockEntity(pos);
      if (be != null) {
        return printFluid(source, be.getCapability(ForgeCapabilities.FLUID_HANDLER, trace.getDirection()).orElse(EmptyFluidHandler.INSTANCE), "targeted_fluid");
      }
    }
    return nothing(source, "targeted_fluid");
  }

  private static int targetedBlockEntity(CommandSourceStack source, ServerPlayer player) {
    BlockHitResult trace = trace(player, ClipContext.Fluid.NONE);
    BlockEntity be = trace.getType() == HitResult.Type.BLOCK ? player.level().getBlockEntity(trace.getBlockPos()) : null;
    return be == null ? nothing(source, "targeted_block_entity") : print(source, BuiltInRegistries.BLOCK_ENTITY_TYPE, be.getType());
  }

  private static int targetedEntity(CommandSourceStack source, ServerPlayer player) {
    Vec3 start = player.getEyePosition();
    double range = player.entityInteractionRange();
    Vec3 look = player.getLookAngle().scale(range);
    EntityHitResult trace = ProjectileUtil.getEntityHitResult(player, start, start.add(look), player.getBoundingBox().expandTowards(look).inflate(1), entity -> true, range * range);
    return trace == null ? nothing(source, "targeted_entity") : print(source, BuiltInRegistries.ENTITY_TYPE, trace.getEntity().getType());
  }
}
