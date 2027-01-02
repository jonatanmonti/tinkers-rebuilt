package slimeknights.tconstruct.tools.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.BlockBreakingRenderState;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.aoe.AreaOfEffectIterator.AOEMatchType;
import slimeknights.tconstruct.library.tools.definition.module.mining.IsEffectiveToolHook;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.ArrayList;
import java.util.List;

/** Shows the blocks affected by large tools */
public class ToolRenderEvents {
  private ToolRenderEvents() {}

  /** Maximum number of blocks from the iterator to render */
  private static final int MAX_BLOCKS = 60;

  /** Outlines for the current frame */
  private static List<BlockOutlineRenderState> outlines = List.of();

  /** Gets the outlines for the current frame */
  public static List<BlockOutlineRenderState> getOutlines() {
    return outlines;
  }

  /** Gets the extra blocks for the held tool, empty if it has none. If breaking is false, includes blocks changed with right click. */
  private static List<BlockPos> getExtraBlocks(TagKey<Item> tag, boolean breaking) {
    Minecraft minecraft = Minecraft.getInstance();
    Level world = minecraft.level;
    Player player = minecraft.player;
    if (world == null || player == null) {
      return List.of();
    }
    // must have the right tags
    ItemStack stack = player.getMainHandItem();
    if (stack.isEmpty() || !stack.is(tag)) {
      return List.of();
    }
    // must be targeting a block
    if (!(minecraft.hitResult instanceof BlockHitResult trace) || trace.getType() != HitResult.Type.BLOCK) {
      return List.of();
    }
    // must not be broken
    ToolStack tool = ToolStack.from(stack);
    if (tool.isBroken()) {
      return List.of();
    }
    BlockState state = world.getBlockState(trace.getBlockPos());
    AOEMatchType matchType = AOEMatchType.BREAKING;
    // if we have any modifier that has an AOE interaction, make our match type more liberal
    if (!breaking && tool.getModifiers().has(TinkerTags.Modifiers.AOE_INTERACTION)) {
      matchType = AOEMatchType.DISPLAY;
    } else if (!IsEffectiveToolHook.isEffective(tool, state)) {
      return List.of();
    }
    UseOnContext context = new UseOnContext(world, player, InteractionHand.MAIN_HAND, stack, trace);
    List<BlockPos> list = new ArrayList<>();
    for (BlockPos pos : tool.getHook(ToolHooks.AOE_ITERATOR).getBlocks(tool, context, state, matchType)) {
      if (world.getWorldBorder().isWithinBounds(pos)) {
        list.add(pos.immutable());
        if (list.size() >= MAX_BLOCKS) {
          break;
        }
      }
    }
    return list;
  }

  /** Finds the outline of the extra blocks */
  public static void extractOutlines(LevelRenderState renderState) {
    outlines = List.of();
    BlockOutlineRenderState target = renderState.blockOutlineRenderState;
    if (target != null) {
      List<BlockPos> blocks = getExtraBlocks(TinkerTags.Items.MODIFIABLE, false);
      if (!blocks.isEmpty()) {
        Level world = Minecraft.getInstance().level;
        outlines = blocks.stream().map(pos -> new BlockOutlineRenderState(pos, target.isTranslucent(), target.highContrast(), world.getBlockState(pos).getShape(world, pos))).toList();
      }
    }
  }

  /** Adds the damage of the target to the extra blocks */
  public static void extractDamage(LevelRenderState renderState) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.gameMode == null || !minecraft.gameMode.isDestroying() || !(minecraft.hitResult instanceof BlockHitResult trace)) {
      return;
    }
    for (BlockBreakingRenderState breaking : renderState.blockBreakingRenderStates) {
      if (breaking.blockPos().equals(trace.getBlockPos())) {
        List<BlockBreakingRenderState> extra = getExtraBlocks(TinkerTags.Items.HARVEST, true).stream()
          .map(pos -> new BlockBreakingRenderState(pos, minecraft.level.getBlockState(pos), breaking.progress())).toList();
        renderState.blockBreakingRenderStates.addAll(extra);
        return;
      }
    }
  }
}
