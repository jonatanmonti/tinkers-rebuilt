package slimeknights.mantle.platform.legacy;

import slimeknights.mantle.platform.Platform;

/** Mods in the game */
public class ModList {
  private static final ModList INSTANCE = new ModList();

  private ModList() {}

  public static ModList get() {
    return INSTANCE;
  }

  public boolean isLoaded(String id) {
    return Platform.isLoaded(id);
  }
}
