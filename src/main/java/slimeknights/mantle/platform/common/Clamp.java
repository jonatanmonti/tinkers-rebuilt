package slimeknights.mantle.platform.common;

/** Limits numbers to a range. Unlike the methods from java, does not fail if the range is backwards */
public class Clamp {
  private Clamp() {}

  public static int clamp(int value, int min, int max) {
    return value < min ? min : Math.min(value, max);
  }

  public static float clamp(float value, float min, float max) {
    return value < min ? min : Math.min(value, max);
  }

  public static double clamp(double value, double min, double max) {
    return value < min ? min : Math.min(value, max);
  }
}
