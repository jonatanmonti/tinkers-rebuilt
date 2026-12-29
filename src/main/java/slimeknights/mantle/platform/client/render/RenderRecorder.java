package slimeknights.mantle.platform.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps everything a renderer wants to draw, so it can be drawn later without using the block entity.
 * Positions are relative to the first matrix of the pose given to the renderer.
 */
public class RenderRecorder {
  private final Map<RenderType,QuadRecorder> quads = new LinkedHashMap<>();
  private final List<Item> items = new ArrayList<>();
  private final List<Shape> shapes = new ArrayList<>();

  /** Item to draw in the given position */
  private record Item(PoseStack.Pose pose, ItemStackRenderState state, int light) {}

  /** Lines to draw around the shape */
  private record Shape(PoseStack.Pose pose, VoxelShape shape, RenderType type, int color) {}

  public void clear() {
    quads.clear();
    items.clear();
    shapes.clear();
  }

  /** Gets the place to add vertices */
  public VertexConsumer getBuffer(RenderType type) {
    return quads.computeIfAbsent(type, t -> new QuadRecorder());
  }

  /** Creates the state for an item */
  private static ItemStackRenderState createState(ItemStack stack, ItemDisplayContext display) {
    ItemStackRenderState state = new ItemStackRenderState();
    Minecraft minecraft = Minecraft.getInstance();
    minecraft.getItemModelResolver().updateForTopItem(state, stack, display, minecraft.level, null, 0);
    return state;
  }

  /** Adds an item */
  public void renderItem(ItemStack stack, ItemDisplayContext display, PoseStack matrices, int light) {
    ItemStackRenderState state = createState(stack, display);
    if (!state.isEmpty()) {
      items.add(new Item(matrices.last().copy(), state, light));
    }
  }

  /** Adds an item mixing its colors with the given one, which may be transparent */
  public void renderTintedItem(ItemStack stack, ItemDisplayContext display, PoseStack matrices, int light, int color) {
    ItemStackRenderState state = createState(stack, display);
    QuadInstance instance = new QuadInstance();
    instance.setLightCoords(light);
    instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
    for (int i = 0; i < state.activeLayerCount; i++) {
      LayerRenderState layer = state.layers[i];
      matrices.pushPose();
      layer.applyTransform(matrices.last());
      for (BakedQuad quad : layer.quads.all()) {
        BakedQuad.MaterialInfo material = quad.materialInfo();
        int tint = material.isTinted() && layer.tintLayers != null && material.tintIndex() < layer.tintLayers.size() ? layer.tintLayers.getInt(material.tintIndex()) : -1;
        instance.setColor(ARGB.multiply(tint, color));
        getBuffer(RenderTypes.itemTranslucent(material.sprite().atlasLocation())).putBakedQuad(matrices.last(), quad, instance);
      }
      matrices.popPose();
    }
  }

  /** Adds lines around the shape */
  public void renderShape(PoseStack matrices, VoxelShape shape, RenderType type, int color) {
    shapes.add(new Shape(matrices.last().copy(), shape, type, color));
  }

  /** Draws everything */
  public void submit(PoseStack matrices, SubmitNodeCollector collector) {
    for (Item item : items) {
      matrices.pushPose();
      matrices.last().mulPose(item.pose.pose());
      item.state.submit(matrices, collector, item.light, OverlayTexture.NO_OVERLAY, 0);
      matrices.popPose();
    }
    quads.forEach((type, recorder) -> {
      if (!recorder.isEmpty()) {
        collector.submitCustomGeometry(matrices, type, recorder);
      }
    });
    for (Shape shape : shapes) {
      matrices.pushPose();
      matrices.last().mulPose(shape.pose.pose());
      collector.submitShapeOutline(matrices, shape.shape, shape.type, shape.color, 2, true);
      matrices.popPose();
    }
  }
}
