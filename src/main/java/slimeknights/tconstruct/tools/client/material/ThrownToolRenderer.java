package slimeknights.tconstruct.tools.client.material;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import slimeknights.mantle.platform.client.render.RecordingEntityRenderer;
import slimeknights.mantle.platform.client.render.RenderRecorder;
import slimeknights.tconstruct.library.TinkerItemDisplays;
import slimeknights.tconstruct.tools.entity.ToolProjectile;

/** Renderer for a tool flying like an arrow */
public class ThrownToolRenderer<T extends AbstractArrow & ToolProjectile> extends RecordingEntityRenderer<T> {
  public ThrownToolRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  protected void render(T entity, float partialTicks, PoseStack matrices, RenderRecorder buffer, int light) {
    matrices.rotateDegrees(Axis.YP, entity.getYRot(partialTicks) - 90);
    matrices.rotateDegrees(Axis.ZP, entity.getXRot(partialTicks) + 225);
    matrices.translate(0.2, -0.2, 0);
    buffer.renderItem(entity.getDisplayTool(), TinkerItemDisplays.THROWN, matrices, light);
  }
}
