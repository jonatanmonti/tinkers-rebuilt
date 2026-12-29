package slimeknights.tconstruct.smeltery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import slimeknights.mantle.platform.client.render.RenderRecorder;
import slimeknights.mantle.platform.client.render.RecordingBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.world.level.block.entity.BlockEntity;
import slimeknights.mantle.client.render.FluidModel;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.library.client.RenderUtils;
import slimeknights.tconstruct.smeltery.block.entity.ITankBlockEntity;

public class TankBlockEntityRenderer<T extends BlockEntity & ITankBlockEntity> implements RecordingBlockEntityRenderer<T> {
  public TankBlockEntityRenderer(Context context) {}

  @Override
  public void render(T tile, float partialTicks, PoseStack matrixStack, RenderRecorder buffer, int combinedLightIn, int combinedOverlayIn) {
    // render the fluid
    FluidModel fluids = FluidModel.getModel(tile.getBlockState());
    if (!fluids.isEmpty()) {
      RenderUtils.renderFluidTank(matrixStack, buffer, fluids, tile.getTank(), combinedLightIn, partialTicks, true);
    }
  }
}
