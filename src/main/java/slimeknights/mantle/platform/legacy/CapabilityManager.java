package slimeknights.mantle.platform.legacy;


/** Creates capabilities */
public class CapabilityManager {
  private CapabilityManager() {}

  public static <T> Capability<T> get(CapabilityToken<T> token) {
    return Capability.create(token.getClass().getName());
  }
}
