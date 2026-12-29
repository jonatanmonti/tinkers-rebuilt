package slimeknights.tconstruct.tools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import slimeknights.mantle.client.render.FluidCuboid;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.platform.client.render.RecordingEntityRenderer;
import slimeknights.mantle.platform.client.render.RenderRecorder;
import slimeknights.tconstruct.tools.entity.FluidEffectProjectile;

import java.util.List;

/** Renderer for a spit of any fluid */
public class FluidEffectProjectileRenderer extends RecordingEntityRenderer<FluidEffectProjectile> {
  private final List<FluidCuboid> fluids = List.of(
    FluidCuboid.builder().from(-4,  0,  0).to(-2,  2,  2).build(),
    FluidCuboid.builder().from( 0, -4,  0).to( 2, -2,  2).build(),
    FluidCuboid.builder().from( 0,  0, -4).to( 2,  2, -2).build(),
    FluidCuboid.builder().from( 2,  0,  0).to( 4,  2,  2).build(),
    FluidCuboid.builder().from( 0,  0,  0).to( 2,  4,  2).build(),
    FluidCuboid.builder().from( 0,  0,  2).to( 2,  2,  4).build());

  public FluidEffectProjectileRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  protected void render(FluidEffectProjectile entity, float partialTicks, PoseStack matrices, RenderRecorder buffer, int light) {
    if (!entity.getFluid().isEmpty()) {
      matrices.translate(0.0D, 0.15F, 0.0D);
      matrices.rotateDegrees(Axis.YP, entity.getYRot(partialTicks) - 90.0F);
      matrices.rotateDegrees(Axis.ZP, entity.getXRot(partialTicks));
      FluidRenderer.renderCuboids(matrices, buffer.getBuffer(FluidRenderer.TRANSLUCENT), fluids, entity.getFluid(), light);
    }
  }
}
