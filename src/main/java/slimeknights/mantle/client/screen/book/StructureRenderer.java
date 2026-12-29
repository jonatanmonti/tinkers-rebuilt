package slimeknights.mantle.client.screen.book;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import org.joml.Matrix3x2fc;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.List;

/** Draws the blocks of a structure inside a book */
public class StructureRenderer extends PictureInPictureRenderer<StructureRenderer.State> {
  private static final int FULL_BRIGHT = 0xF000F0;

  @Override
  public Class<State> getRenderStateClass() {
    return State.class;
  }

  @Override
  protected String getTextureLabel() {
    return "book structure";
  }

  @Override
  protected float getTranslateY(int height, int guiScale) {
    return height / 2f;
  }

  @Override
  protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
    Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
    // the vertical axis goes down in screens
    pose.rotateDegrees(Axis.XP, 180);
    pose.rotate(state.rotation);
    pose.translate(state.sizeX / -2f, state.sizeY / -2f, state.sizeZ / -2f);
    for (Block block : state.blocks) {
      pose.pushPose();
      pose.translate(block.pos.getX(), block.pos.getY(), block.pos.getZ());
      block.model.submit(pose, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
      pose.popPose();
    }
  }

  /** Block to draw */
  public record Block(BlockPos pos, BlockModelRenderState model) {}

  /** Everything needed to draw the structure */
  public record State(
    List<Block> blocks, int sizeX, int sizeY, int sizeZ, Quaternionf rotation, Matrix3x2fc pose,
    int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds
  ) implements PictureInPictureRenderState {}
}
