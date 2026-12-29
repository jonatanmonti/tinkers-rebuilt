package slimeknights.mantle.client.model.util;

/** Utilities for models */
public class ModelHelper {
  private ModelHelper() {}

  /** Checks if the rotation is one that models support */
  public static boolean checkRotation(int rotation) {
    return rotation >= 0 && rotation < 360 && rotation % 90 == 0;
  }
}
