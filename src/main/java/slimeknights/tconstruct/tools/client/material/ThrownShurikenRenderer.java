package slimeknights.tconstruct.tools.client.material;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemDisplayContext;
import slimeknights.mantle.platform.client.render.RecordingEntityRenderer;
import slimeknights.mantle.platform.client.render.RenderRecorder;
import slimeknights.tconstruct.tools.entity.ToolProjectile;

/** Renderer for a projectile that spins in the air */
public class ThrownShurikenRenderer<T extends Projectile & ToolProjectile> extends RecordingEntityRenderer<T> {
  public ThrownShurikenRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  protected void render(T entity, float partialTicks, PoseStack matrices, RenderRecorder buffer, int light) {
    Entity camera = Minecraft.getInstance().getCameraEntity();
    if (entity.tickCount >= 2 || camera == null || camera.distanceToSqr(entity) >= 12.25D) {
      matrices.pushPose();
      matrices.rotateDegrees(Axis.YP, entity.getYRot(partialTicks) + 90);
      matrices.rotateDegrees(Axis.ZP, (entity.tickCount + partialTicks) * 30 % 360);
      matrices.translate(-0.03125, -0.09375, 0);
      buffer.renderItem(entity.getDisplayTool(), ItemDisplayContext.GROUND, matrices, light);
      matrices.popPose();
    }
  }
}
