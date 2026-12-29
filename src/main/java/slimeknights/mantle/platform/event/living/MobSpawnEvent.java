package slimeknights.mantle.platform.event.living;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import slimeknights.mantle.platform.event.Event;
import slimeknights.mantle.platform.event.ICancellableEvent;
import javax.annotation.Nullable;

/** Events for mobs spawning */
@Getter
@RequiredArgsConstructor
public class MobSpawnEvent extends Event {
  private final Mob entity;
  private final ServerLevelAccessor level;

  /** Fired before the mob gets its initial equipment, cancel to skip the vanilla logic */
  @Getter
  public static class FinalizeSpawn extends MobSpawnEvent implements ICancellableEvent {
    private final DifficultyInstance difficulty;
    private final EntitySpawnReason spawnType;
    @Nullable
    private final SpawnGroupData spawnData;
    private boolean canceled = false;

    @Override
    public boolean isCanceled() { return canceled; }

    @Override
    public void setCanceled(boolean canceled) { this.canceled = canceled; }

    public FinalizeSpawn(Mob entity, ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnType, @Nullable SpawnGroupData spawnData) {
      super(entity, level);
      this.difficulty = difficulty;
      this.spawnType = spawnType;
      this.spawnData = spawnData;
    }
  }
}
