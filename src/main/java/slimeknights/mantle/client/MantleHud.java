package slimeknights.mantle.client;

import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.block.GaugeBlock;
import slimeknights.mantle.fluid.tooltip.FluidTooltipHandler;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.platform.legacy.ForgeCapabilities;
import slimeknights.mantle.platform.legacy.MantleTags;
import slimeknights.mantle.util.OffhandCooldownTracker;
import slimeknights.mantle.util.RegistryHelper;

import java.util.ArrayList;
import java.util.List;

/** Everything drawn over the world */
public class MantleHud {
  private static final Identifier CROSSHAIR_BACKGROUND = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_background");
  private static final Identifier CROSSHAIR_PROGRESS = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_progress");
  private static final Identifier HOTBAR_BACKGROUND = Identifier.withDefaultNamespace("hud/hotbar_attack_indicator_background");
  private static final Identifier HOTBAR_PROGRESS = Identifier.withDefaultNamespace("hud/hotbar_attack_indicator_progress");

  private MantleHud() {}

  public static void init() {
    HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Mantle.getResource("offhand_crosshair"), MantleHud::offhandCrosshair);
    HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Mantle.getResource("offhand_hotbar"), MantleHud::offhandHotbar);
    HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Mantle.getResource("gauge_tooltip"), MantleHud::gaugeTooltip);
    ExtraHeartRenderHandler hearts = new ExtraHeartRenderHandler();
    HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, original -> (graphics, delta) -> (ExtraHeartRenderHandler.isEnabled() ? hearts : original).extractRenderState(graphics, delta));
    HudStatusBarHeightRegistry.replaceLeft(VanillaHudElements.HEALTH_BAR, original -> player -> ExtraHeartRenderHandler.isEnabled() ? ExtraHeartRenderHandler.getHeight(player) : original.getStatusBarHeight(player));
  }

  /** Gets the cooldown of the offhand, or 1 if it should not be shown */
  private static float getCooldown(Minecraft minecraft, AttackIndicatorStatus status) {
    if (minecraft.player == null || minecraft.gameMode == null || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR || minecraft.options.attackIndicator().get() != status) {
      return 1;
    }
    return OffhandCooldownTracker.getCooldown(minecraft.player);
  }

  /** Renders the offhand attack indicator above the crosshair */
  private static void offhandCrosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    Minecraft minecraft = Minecraft.getInstance();
    float cooldown = getCooldown(minecraft, AttackIndicatorStatus.CROSSHAIR);
    if (cooldown < 1 && minecraft.options.getCameraType().isFirstPerson()) {
      int y = graphics.guiHeight() / 2 - 14 + 2 * (graphics.guiHeight() % 2);
      int x = graphics.guiWidth() / 2 - 8;
      graphics.blitSprite(RenderPipelines.CROSSHAIR, CROSSHAIR_BACKGROUND, x, y, 16, 4);
      graphics.blitSprite(RenderPipelines.CROSSHAIR, CROSSHAIR_PROGRESS, 16, 4, 0, 0, x, y, Math.min((int)(cooldown * 17), 16), 4);
    }
  }

  /** Renders the offhand attack indicator next to the hotbar */
  private static void offhandHotbar(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    Minecraft minecraft = Minecraft.getInstance();
    float cooldown = getCooldown(minecraft, AttackIndicatorStatus.HOTBAR);
    if (cooldown < 1 && minecraft.getCameraEntity() == minecraft.player) {
      int center = graphics.guiWidth() / 2;
      int y = graphics.guiHeight() - 20;
      // opposite of the vanilla hand location, extra bit to offset past the offhand slot
      int x = minecraft.player.getMainArm() == HumanoidArm.RIGHT ? center - 91 - 22 - 32 : center + 91 + 6 + 32;
      int height = Math.min((int)(cooldown * 19), 18);
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_BACKGROUND, x, y, 18, 18);
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_PROGRESS, 18, 18, 0, 18 - height, x, y + 18 - height, 18, height);
    }
  }

  /** Renders the tooltip when targeting the gauge block */
  private static void gaugeTooltip(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    Minecraft minecraft = Minecraft.getInstance();
    // must not be in a screen, though chat is fine
    if (minecraft.gui.screen() != null && !(minecraft.gui.screen() instanceof ChatScreen)) {
      return;
    }
    if (minecraft.level == null || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
      return;
    }
    // must be targeting a gauge
    BlockPos pos = hit.getBlockPos();
    BlockState targeted = minecraft.level.getBlockState(pos);
    if (!targeted.is(MantleTags.Blocks.GAUGES)) {
      return;
    }
    Direction side = hit.getDirection();
    if (targeted.is(MantleTags.Blocks.ATTACHED_GAUGES)) {
      side = targeted.getValueOrElse(BlockStateProperties.FACING, side);
      pos = pos.relative(side.getOpposite());
    }
    // must have a tank behind the gauge
    BlockEntity container = minecraft.level.getBlockEntity(pos);
    if (container == null || RegistryHelper.contains(BuiltInRegistries.BLOCK_ENTITY_TYPE, MantleTags.BlockEntities.GAUGE_BLACKLIST, container.getType())) {
      return;
    }
    IFluidHandler handler = container.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
    if (handler == null || handler.getTanks() <= 0) {
      return;
    }
    // if the fluid is empty, just render the capacity
    FluidStack fluid = handler.getFluidInTank(0);
    List<Component> tooltip;
    if (fluid.isEmpty()) {
      tooltip = List.of(GaugeBlock.formatCapacity(handler.getTankCapacity(0)));
    } else if (RegistryHelper.contains(BuiltInRegistries.BLOCK_ENTITY_TYPE, MantleTags.BlockEntities.HIDES_GAUGE_AMOUNT, container.getType())) {
      Identifier id = BuiltInRegistries.FLUID.getKey(fluid.getFluid());
      tooltip = new ArrayList<>(3);
      tooltip.add(fluid.getHoverName());
      FluidTooltipHandler.appendAdvanced(id, tooltip);
      tooltip.add(GaugeBlock.formatCapacity(handler.getTankCapacity(0)).withStyle(ChatFormatting.GRAY));
      tooltip.add(FluidTooltipHandler.formatModName(id));
    } else {
      tooltip = FluidTooltipHandler.getFluidTooltip(fluid);
    }
    List<ClientTooltipComponent> lines = tooltip.stream().map(line -> ClientTooltipComponent.create(line.getVisualOrderText())).toList();
    // no screen is open, so nothing would draw the delayed tooltips
    graphics.nextStratum();
    graphics.tooltip(minecraft.font, lines, graphics.guiWidth() / 2, graphics.guiHeight() / 2, DefaultTooltipPositioner.INSTANCE, null, false);
  }
}
