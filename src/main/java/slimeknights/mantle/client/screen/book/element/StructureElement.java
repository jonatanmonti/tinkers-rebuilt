package slimeknights.mantle.client.screen.book.element;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import slimeknights.mantle.client.book.structure.StructureInfo;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.client.screen.book.StructureRenderer;
import slimeknights.mantle.platform.client.gui.GuiGraphics;

import java.util.List;

/** Element showing a structure block by block, can be rotated by dragging it */
public class StructureElement extends SizedBookElement {
  private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

  public boolean canTick = false;
  public final StructureInfo renderInfo;
  public long lastStep = -1;

  private final float scale;
  private final Quaternionf rotation = new Quaternionf().rotateX((float)Math.toRadians(25)).rotateY((float)Math.toRadians(-45));
  private final List<StructureRenderer.Block> blocks;

  public StructureElement(int x, int y, int width, int height, StructureTemplate template, List<StructureTemplate.StructureBlockInfo> structure) {
    super(x, y, width, height);
    int size = Math.max(template.getSize().getX(), Math.max(template.getSize().getY(), template.getSize().getZ()));
    this.scale = 100f / size * Math.min((float)width / BookScreen.PAGE_WIDTH, (float)height / BookScreen.PAGE_HEIGHT);
    this.renderInfo = new StructureInfo(structure);
    BlockModelResolver resolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
    this.blocks = structure.stream().map(info -> {
      BlockModelRenderState model = new BlockModelRenderState();
      resolver.update(model, info.state(), DISPLAY_CONTEXT);
      return new StructureRenderer.Block(info.pos(), model);
    }).toList();
  }

  @Override
  public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks, Font fontRenderer) {
    long currentTime = System.currentTimeMillis();
    if (this.lastStep < 0) {
      this.lastStep = currentTime;
    } else if (this.canTick && currentTime - this.lastStep > 200) {
      this.renderInfo.step();
      this.lastStep = currentTime;
    }
    if (!this.canTick) {
      this.renderInfo.reset();
    }

    GuiGraphicsExtractor vanilla = graphics.vanilla();
    Matrix3x2f pose = new Matrix3x2f(vanilla.pose());
    ScreenRectangle scissor = vanilla.scissorStack.peek();
    int x1 = x + width;
    int y1 = y + height;
    vanilla.guiRenderState.addPicturesInPictureState(new StructureRenderer.State(
      blocks.stream().filter(block -> renderInfo.test(block.pos())).toList(),
      renderInfo.structureLength, renderInfo.structureHeight, renderInfo.structureWidth, new Quaternionf(rotation), pose,
      x, y, x1, y1, scale, scissor, PictureInPictureRenderState.getBounds(x, y, x1, y1, pose, scissor)));
  }

  @Override
  public void mouseDragged(double clickX, double clickY, double mouseX, double mouseY, double lastX, double lastY, int button) {
    float turnY = (float)((mouseX - lastX) * 80 / 104);
    float turnX = (float)((mouseY - lastY) * 0.8);
    float angle = (float)Math.sqrt(turnX * turnX + turnY * turnY);
    if (angle > 0) {
      rotation.premul(new Quaternionf().rotateAxis((float)Math.toRadians(angle), turnX / angle, turnY / angle, 0));
    }
  }
}
