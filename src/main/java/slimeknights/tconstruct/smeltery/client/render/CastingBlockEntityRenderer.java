package slimeknights.tconstruct.smeltery.client.render;

import slimeknights.mantle.platform.common.Clamp;
import net.minecraft.util.ARGB;
import com.mojang.blaze3d.vertex.PoseStack;
import slimeknights.mantle.platform.client.render.RenderRecorder;
import slimeknights.mantle.platform.client.render.RecordingBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.client.render.RenderingHelper;
import slimeknights.tconstruct.library.client.RenderUtils;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.tank.CastingFluidHandler;

import java.util.List;

public class CastingBlockEntityRenderer implements RecordingBlockEntityRenderer<CastingBlockEntity> {
  public CastingBlockEntityRenderer(Context context) {}

  @Override
  public void render(CastingBlockEntity casting, float partialTicks, PoseStack matrices, RenderRecorder buffer, int light, int combinedOverlayIn) {
    BlockState state = casting.getBlockState();
    List<FluidCuboid> fluids = FluidCuboid.REGISTRY.get(state, List.of());
    List<RenderItem> renderItems = RenderItem.STATE_REGISTRY.get(state, List.of());

    // rotate the matrix
    if (!fluids.isEmpty() || !renderItems.isEmpty()) {
      boolean isRotated = RenderingHelper.applyRotation(matrices, state);

      // if the recipe is in progress, start fading the item away
      int timer = casting.getTimer();
      int totalTime = casting.getCoolingTime();
      int itemOpacity = 0;
      int fluidOpacity = 0xFF;
      if (timer > 0 && totalTime > 0) {
        int opacity = (4 * 0xFF) * timer / totalTime;
        // fade item in
        itemOpacity = opacity / 4;

        // fade fluid and temperature out during last 10%
        if (opacity > 3 * 0xFF) {
          fluidOpacity = (4 * 0xFF) - opacity;
        }
      }

      // render fluids
      if (!fluids.isEmpty()) {
        CastingFluidHandler tank = casting.getTank();
        FluidStack fluidStack = tank.getFluid();
        int capacity = tank.getCapacity();
        // if full, start rendering with opacity for progress
        if (fluidStack.getAmount() == capacity) {
          for (FluidCuboid fluid : fluids) {
            RenderUtils.renderTransparentCuboid(matrices, buffer, fluid, fluidStack, fluidOpacity, light);
          }
        } else {
          // not strictly useful to scale the fluids down, but who knows what the modeler does
          for (FluidCuboid fluid : fluids) {
            FluidRenderer.renderScaledCuboid(matrices, buffer, fluid, fluidStack, 0, capacity, light, false);
          }
        }
      }

      // render renderItems
      if (!renderItems.isEmpty()) {
        // render renderItems
        // input is normal
        RenderingHelper.renderItem(matrices, buffer, casting.getItem(0), renderItems.get(0), light);

        // output may be the recipe output instead of the current item
        if (renderItems.size() >= 2) {
          RenderItem outputModel = renderItems.get(1);
          if (!outputModel.isHidden()) {
            // get output stack
            ItemStack output = casting.getItem(1);
            int color = -1;
            if (itemOpacity > 0 && output.isEmpty()) {
              output = casting.getRecipeOutput();
              // fade the item in, while the color goes from hot to normal
              int heat = Clamp.clamp(fluidOpacity, 0, 0xFF);
              color = ARGB.color(Clamp.clamp(itemOpacity, 0, 0xFF), 0xFF - (heat * (0xFF - 0xB0) / 0xFF), 0xFF - (heat * (0xFF - 0x60) / 0xFF), 0xFF - (heat * (0xFF - 0x20) / 0xFF));
            }
            RenderingHelper.renderItem(matrices, buffer, output, outputModel, light, color);
          }
        }
      }

      // pop back rotation
      if (isRotated) {
        matrices.popPose();
      }
    }
  }
}
