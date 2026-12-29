package slimeknights.mantle.platform.event.living;

import net.minecraft.world.entity.EntitySpawnReason;
import org.jspecify.annotations.Nullable;

/** Implemented by mobs to know whether they just spawned, so their equipment can be replaced when they join the world */
public interface PendingSpawn {
  /** Gets the reason of the spawn and clears it, null if the mob did not just spawn */
  @Nullable
  EntitySpawnReason mantle$takeSpawnReason();
}
