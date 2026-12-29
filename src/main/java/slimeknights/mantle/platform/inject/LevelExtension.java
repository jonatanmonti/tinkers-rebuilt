package slimeknights.mantle.platform.inject;

import net.minecraft.world.level.Level;
import slimeknights.mantle.platform.legacy.RecipeLookup;

/** Recipe access on both sides, plus renamed height methods */
public interface LevelExtension {
  default RecipeLookup getRecipeManager() {
    return RecipeLookup.of((Level) (Object) this);
  }

  default int getMinBuildHeight() {
    return ((Level) (Object) this).getMinY();
  }

  default int getMaxBuildHeight() {
    return ((Level) (Object) this).getMaxY() + 1;
  }
}
