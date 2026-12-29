package slimeknights.mantle.platform.client.gui;

import org.joml.Matrix3x2fStack;

/** Pose for screens with the methods of the old three dimensional one */
public record GuiPose(Matrix3x2fStack matrix) {
  public void pushPose() {
    matrix.pushMatrix();
  }

  public void popPose() {
    matrix.popMatrix();
  }

  public void translate(double x, double y, double z) {
    matrix.translate((float)x, (float)y);
  }

  public void scale(float x, float y, float z) {
    matrix.scale(x, y);
  }
}
