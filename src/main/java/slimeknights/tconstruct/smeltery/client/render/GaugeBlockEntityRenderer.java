package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import slimeknights.mantle.platform.client.render.RenderRecorder;
import slimeknights.mantle.platform.client.render.RecordingBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.IFluidHandler;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.tconstruct.smeltery.block.entity.GaugeBlockEntity;

import java.util.List;

/** Renderer for the obisidian gauge block */
public class GaugeBlockEntityRenderer implements RecordingBlockEntityRenderer<GaugeBlockEntity> {
  public GaugeBlockEntityRenderer(Context context) {}

  @Override
  public void render(GaugeBlockEntity tile, float pPartialTick, PoseStack matrices, RenderRecorder buffer, int light, int pPackedOverlay) {
    List<FluidCuboid> fluids = FluidCuboid.REGISTRY.get(tile.getBlockState(), List.of());
    if (!fluids.isEmpty()) {
      IFluidHandler tank = tile.getTank();
      if (tank.getTanks() > 0) {
        FluidStack fluid = tank.getFluidInTank(0);
        if (!fluids.isEmpty()) {
          FluidRenderer.renderCuboids(matrices, buffer.getBuffer(FluidRenderer.TRANSLUCENT), fluids, fluid, light);
        }
      }
    }
  }
}
