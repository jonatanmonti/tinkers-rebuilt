package slimeknights.mantle.platform.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;

import java.util.Arrays;

/** Keeps vertices to draw them later */
public class QuadRecorder implements VertexConsumer, CustomGeometryRenderer {
  private static final int FLOATS = 8;
  private static final int INTS = 3;
  private float[] floats = new float[FLOATS * 4 * 6];
  private int[] ints = new int[INTS * 4 * 6];
  private int size = 0;

  @Override
  public VertexConsumer addVertex(float x, float y, float z) {
    size++;
    if (size * FLOATS > floats.length) {
      floats = Arrays.copyOf(floats, floats.length * 2);
      ints = Arrays.copyOf(ints, ints.length * 2);
    }
    setFloats(0, x, y, z);
    return this;
  }

  private void setFloats(int offset, float... values) {
    System.arraycopy(values, 0, floats, (size - 1) * FLOATS + offset, values.length);
  }

  private void setInt(int offset, int value) {
    ints[(size - 1) * INTS + offset] = value;
  }

  @Override
  public VertexConsumer setColor(int r, int g, int b, int a) {
    return setColor(a << 24 | r << 16 | g << 8 | b);
  }

  @Override
  public VertexConsumer setColor(int color) {
    setInt(0, color);
    return this;
  }

  @Override
  public VertexConsumer setUv(float u, float v) {
    setFloats(3, u, v);
    return this;
  }

  @Override
  public VertexConsumer setUv1(int u, int v) {
    setInt(1, u & 0xFFFF | v << 16);
    return this;
  }

  @Override
  public VertexConsumer setUv2(int u, int v) {
    setInt(2, u & 0xFFFF | v << 16);
    return this;
  }

  @Override
  public VertexConsumer setUv3(float u, float v) {
    return this;
  }

  @Override
  public VertexConsumer setNormal(float x, float y, float z) {
    setFloats(5, x, y, z);
    return this;
  }

  @Override
  public VertexConsumer setLineWidth(float width) {
    return this;
  }

  /** Checks if there is nothing to draw */
  public boolean isEmpty() {
    return size == 0;
  }

  @Override
  public void render(PoseStack.Pose pose, VertexConsumer buffer) {
    for (int i = 0; i < size; i++) {
      int f = i * FLOATS;
      int n = i * INTS;
      buffer.addVertex(pose, floats[f], floats[f + 1], floats[f + 2])
            .setColor(ints[n])
            .setUv(floats[f + 3], floats[f + 4])
            .setOverlay(ints[n + 1])
            .setLight(ints[n + 2])
            .setNormal(pose, floats[f + 5], floats[f + 6], floats[f + 7]);
    }
  }
}
